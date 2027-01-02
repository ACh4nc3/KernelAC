package me.weishu.kernelsu.ui.util

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.runtime.Immutable
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.security.spec.ECGenParameterSpec

@Immutable
data class KacHardwareTeeStatus(
    val probed: Boolean = false,
    val hardwareBacked: Boolean = false,
    val deviceLocked: Boolean = false,
    val verifiedBootState: Int = -1, // 0=Verified(Green), 1=SelfSigned(Yellow), 2=Unverified(Orange), 3=Failed(Red)
) {
    /**
     * True when hardware-backed KeyStore attestation reports a locked bootloader with
     * Verified (Green, 0) or SelfSigned (Yellow, 1 — pseudo-relock custom AVB key) boot state.
     * Cannot be spoofed by userspace resetprop.
     */
    val isLockedAndTrusted: Boolean
        get() = probed && hardwareBacked && deviceLocked && (verifiedBootState == 0 || verifiedBootState == 1)
}

/**
 * Zero-configuration hardware KeyStore / KeyMint attestation probe.
 *
 * Queries AndroidKeyStore directly (<15ms, cached in memory) and parses the X.509 KeyDescription
 * extension (OID 1.3.6.1.4.1.11129.2.1.17 -> teeEnforced -> RootOfTrust [704]) so KernelAC
 * automatically distinguishes:
 * - Genuine Locked BL / CVE Jailbreak / Pseudo-Relock (hardware TEE intact, no TEE module needed)
 * - Unlocked BL with active KeyMint hook module (TrickyStore / AlwaysStrong / CustomMyKeymint)
 * - Unlocked BL without TEE module (needs TEE module + Keybox)
 */
object KacTeeProbe {
    private const val ATTESTATION_OID = "1.3.6.1.4.1.11129.2.1.17"
    private const val PROBE_ALIAS = "kac_hw_tee_probe"
    private const val TAG_ROOT_OF_TRUST = 704

    @Volatile
    private var cached: KacHardwareTeeStatus? = null

    fun invalidate() {
        cached = null
    }

    fun probe(forceRefresh: Boolean = false): KacHardwareTeeStatus {
        if (!forceRefresh) {
            cached?.let { return it }
        }
        val status = runProbeInternal()
        cached = status
        return status
    }

    private fun runProbeInternal(): KacHardwareTeeStatus = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        try {
            runCatching { ks.deleteEntry(PROBE_ALIAS) }
            val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(PROBE_ALIAS, KeyProperties.PURPOSE_SIGN)
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setAttestationChallenge("kac".toByteArray(Charsets.UTF_8))
                .build()
            kpg.initialize(spec)
            kpg.generateKeyPair()

            val leaf = ks.getCertificateChain(PROBE_ALIAS)?.firstOrNull() as? X509Certificate
                ?: return@runCatching KacHardwareTeeStatus()
            val extBytes = leaf.getExtensionValue(ATTESTATION_OID)
                ?: return@runCatching KacHardwareTeeStatus()

            parseAttestationExtension(extBytes)
        } finally {
            runCatching { ks.deleteEntry(PROBE_ALIAS) }
        }
    }.getOrDefault(KacHardwareTeeStatus())

    private class DerNode(
        val tagClass: Int,
        val tagNumber: Int,
        val data: ByteArray,
        val start: Int,
        val length: Int,
    ) {
        fun intValue(): Int {
            if (length <= 0 || length > 4) return -1
            var v = 0
            for (i in 0 until length) {
                v = (v shl 8) or (data[start + i].toInt() and 0xFF)
            }
            return v
        }

        fun boolValue(): Boolean = length >= 1 && data[start].toInt() != 0
    }

    private fun readDerChildren(buf: ByteArray, offset: Int, end: Int): List<DerNode> {
        val out = ArrayList<DerNode>()
        var pos = offset
        while (pos < end) {
            val first = buf[pos].toInt() and 0xFF
            pos++
            val tagClass = (first ushr 6) and 0x03
            var tagNum = first and 0x1F
            if (tagNum == 0x1F) {
                tagNum = 0
                while (pos < end) {
                    val b = buf[pos].toInt() and 0xFF
                    pos++
                    tagNum = (tagNum shl 7) or (b and 0x7F)
                    if ((b and 0x80) == 0) break
                }
            }
            if (pos >= end) break
            val lenFirst = buf[pos].toInt() and 0xFF
            pos++
            val len: Int
            if ((lenFirst and 0x80) == 0) {
                len = lenFirst
            } else {
                val count = lenFirst and 0x7F
                if (count == 0 || count > 4 || pos + count > end) break
                var acc = 0
                for (i in 0 until count) {
                    acc = (acc shl 8) or (buf[pos + i].toInt() and 0xFF)
                }
                pos += count
                len = acc
            }
            if (len < 0 || pos + len > end) break
            out.add(DerNode(tagClass, tagNum, buf, pos, len))
            pos += len
        }
        return out
    }

    private fun parseAttestationExtension(extValue: ByteArray): KacHardwareTeeStatus {
        // Outer X.509 extension wrapper is an OCTET STRING
        val outer = readDerChildren(extValue, 0, extValue.size).firstOrNull()
            ?: return KacHardwareTeeStatus()
        if (outer.tagClass != 0 || outer.tagNumber != 0x04) return KacHardwareTeeStatus()

        // KeyDescription ::= SEQUENCE
        val keyDesc = readDerChildren(outer.data, outer.start, outer.start + outer.length).firstOrNull()
            ?: return KacHardwareTeeStatus()
        if (keyDesc.tagClass != 0 || keyDesc.tagNumber != 0x10) return KacHardwareTeeStatus()

        val fields = readDerChildren(keyDesc.data, keyDesc.start, keyDesc.start + keyDesc.length)
        if (fields.size < 8) return KacHardwareTeeStatus()

        // fields[1] = attestationSecurityLevel (0=Software, 1=TEE, 2=StrongBox)
        val attestationSecLevel = fields[1].intValue()
        val hwBacked = attestationSecLevel >= 1

        // fields[7] = teeEnforced (AuthorizationList ::= SEQUENCE)
        val teeEnforced = fields[7]
        val authTags = readDerChildren(teeEnforced.data, teeEnforced.start, teeEnforced.start + teeEnforced.length)
        val rotTag = authTags.firstOrNull { it.tagClass == 2 && it.tagNumber == TAG_ROOT_OF_TRUST }
            ?: return KacHardwareTeeStatus(probed = true, hardwareBacked = hwBacked)

        val rotSeq = readDerChildren(rotTag.data, rotTag.start, rotTag.start + rotTag.length).firstOrNull()
            ?: return KacHardwareTeeStatus(probed = true, hardwareBacked = hwBacked)
        val rotFields = readDerChildren(rotSeq.data, rotSeq.start, rotSeq.start + rotSeq.length)
        if (rotFields.size < 3) return KacHardwareTeeStatus(probed = true, hardwareBacked = hwBacked)

        val locked = rotFields[1].boolValue()
        val vbs = rotFields[2].intValue()
        return KacHardwareTeeStatus(
            probed = true,
            hardwareBacked = hwBacked,
            deviceLocked = locked,
            verifiedBootState = vbs,
        )
    }
}
