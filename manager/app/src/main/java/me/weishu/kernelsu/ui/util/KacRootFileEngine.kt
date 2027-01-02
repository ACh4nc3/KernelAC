package me.weishu.kernelsu.ui.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.Settings
import android.system.Os
import android.system.OsConstants
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import me.weishu.kernelsu.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

enum class FileSortField { NAME, TIME, SIZE }

@Immutable
data class RootFileEntry(
    val name: String,
    val fullPath: String,
    val isDirectory: Boolean,
    val isSymlink: Boolean = false,
    val symlinkTarget: String = "",
    val sizeBytes: Long = 0L,
    val mtimeSec: Long = 0L,
    val modeOctal: String = "0644",
    val owner: String = "",
    val group: String = "",
    val isZipEntry: Boolean = false,
    val zipContainerPath: String = "",
    val zipEntryPath: String = "",
) {
    val ext: String
        get() = name.substringAfterLast('.', "").lowercase()

    val isEditableText: Boolean
        get() = !isDirectory && (
            ext in setOf(
                "txt", "sh", "prop", "json", "xml", "conf", "cfg", "ini", "log",
                "yml", "yaml", "md", "rc", "list", "rules", "rule", "hosts", "gradle",
                "kt", "kts", "java", "py", "c", "cpp", "h", "hpp", "rs", "go",
                "js", "mjs", "ts", "tsx", "css", "html", "htm", "csv", "sql",
                "toml", "properties", "env", "bak", "diff", "patch", "mk"
            ) || name.lowercase() in setOf(
                "ksu_config", "disable", "remove", "update", "skip_mount", "auto_mount",
                "hosts", "mounts", "cmdline", "version", "makefile", "dockerfile", ".gitignore", ".nomedia"
            )
            )

    val isCodeOrConfig: Boolean
        get() = !isDirectory && ext in setOf(
            "json", "xml", "prop", "conf", "cfg", "ini", "yml", "yaml", "toml",
            "rule", "rules", "rc", "kt", "kts", "java", "py", "c", "cpp", "h", "rs", "js", "ts", "html", "css", "sql"
        )

    val isArchive: Boolean
        get() = !isDirectory && ext in setOf("zip", "apk", "jar", "apks", "xapk")

    val isApkInstallable: Boolean
        get() = !isDirectory && ext in setOf("apk", "apks", "xapk")

    val isImage: Boolean
        get() = !isDirectory && ext in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")

    val isSqliteDb: Boolean
        get() = !isDirectory && ext in setOf("db", "sqlite", "sqlite3")
}

@Immutable
data class ApkInspectInfo(
    val filePath: String,
    val label: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val sizeBytes: Long,
    val signatureSchemes: String,
    val minSdk: Int,
    val targetSdk: Int,
    val installedVersion: String?,
    val installedDataDir: String?,
    val installedApkPath: String?,
    val installedUid: Int?,
    val certSha256: String,
    val permissionsCount: Int,
    val icon: ImageBitmap? = null,
)

@Immutable
data class KsuModuleZipInfo(
    val filePath: String,
    val id: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val sizeBytes: Long,
)

@Immutable
data class FileHashInfo(
    val md5: String,
    val sha256: String,
    val sizeBytes: Long,
)

@Immutable
data class FilePropertiesInfo(
    val name: String,
    val fullPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val isComputingSize: Boolean = false,
    val itemSummary: String = "",
    val modeSymbolic: String = "",
    val modeOctal: String = "",
    val ownerGroup: String = "",
    val selinuxContext: String = "",
    val symlinkTarget: String = "",
    val modifiedTime: String = "",
)

@Immutable
data class DirectorySizeStats(
    val totalBytes: Long,
    val folderCount: Int,
    val fileCount: Int,
)

@Immutable
data class ImagePreviewInfo(
    val name: String,
    val fullPath: String,
    val bitmap: ImageBitmap,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
)

@Immutable
data class StorageVolumeStat(
    val label: String,
    val path: String,
    val usedBytes: Long,
    val totalBytes: Long,
) {
    val freeBytes: Long get() = (totalBytes - usedBytes).coerceAtLeast(0L)
    val usedFraction: Float
        get() = if (totalBytes <= 0L) 0f else (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
}

@Immutable
data class SqliteTablePreview(
    val tableName: String,
    val columns: List<String>,
    val rows: List<List<String>>,
)

@Immutable
data class TextFileReadResult(
    val text: String,
    val totalBytes: Long,
    val isTruncated: Boolean,
    val isBinary: Boolean,
)

/**
 * High-speed Root filesystem engine:
 * - Zero-shell native File + Os.lstat() fast path (~3-8ms for 500+ files on /sdcard)
 * - Single-shot root `ls -lAn --full-time` for Root-only paths (~15-25ms, zero per-file forks)
 * - Async LRU-cached APK app icon thumbnails, full MT-style APK inspection, KSU module prop peek,
 *   virtual ZIP browsing, Hex viewer, SQLite preview, and silent APK/split-APK install.
 */
object KacRootFileEngine {

    private val apkIconCache = LruCache<String, ImageBitmap>(120)
    private val imageThumbCache = LruCache<String, ImageBitmap>(160)
    private val timeFormatter = ThreadLocal.withInitial {
        SimpleDateFormat("yy-MM-dd HH:mm", Locale.getDefault())
    }
    private val fullTimeParser = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
    }

    private fun q(path: String): String = "'" + path.replace("'", "'\\''") + "'"

    fun normalizePath(path: String): String {
        val trimmed = path.trim()
        if (trimmed.isEmpty() || trimmed == "/") return "/"
        return "/" + trimmed.split('/').filter { it.isNotEmpty() && it != "." }.joinToString("/")
    }

    fun parentPath(path: String): String {
        val norm = normalizePath(path)
        if (norm == "/") return "/"
        val idx = norm.lastIndexOf('/')
        return if (idx <= 0) "/" else norm.substring(0, idx)
    }

    fun formatShortTime(mtimeSec: Long): String {
        if (mtimeSec <= 0L) return ""
        return runCatching { timeFormatter.get()?.format(Date(mtimeSec * 1000L)).orEmpty() }.getOrDefault("")
    }

    fun listDir(
        path: String,
        sortField: FileSortField = FileSortField.NAME,
        ascending: Boolean = true,
    ): List<RootFileEntry> {
        val norm = normalizePath(path)
        // Always use single-shot Root `ls -lAn --full-time` (~15-20ms, zero per-file forks).
        // Avoid Java File.listFiles() on /sdcard because Android 11+ Scoped Storage FUSE
        // silently hides all non-media files (.apk/.zip/.sh/.txt/.json) without returning null!
        val rootEntries = listDirRootSingleShot(norm)
        if (rootEntries.isNotEmpty()) {
            return sortEntries(rootEntries, sortField, ascending)
        }
        val directEntries = tryListDirNative(norm)
        return sortEntries(directEntries.orEmpty(), sortField, ascending)
    }

    private fun tryListDirNative(norm: String): List<RootFileEntry>? {
        val dir = File(norm)
        if (!dir.isDirectory) return null
        val children = dir.listFiles() ?: return null
        val out = ArrayList<RootFileEntry>(children.size)
        for (f in children) {
            val name = f.name
            if (name == "." || name == "..") continue
            val full = if (norm == "/") "/$name" else "$norm/$name"
            val st = runCatching { Os.lstat(full) }.getOrNull()
            if (st != null) {
                val isLink = OsConstants.S_ISLNK(st.st_mode)
                val target = if (isLink) runCatching { Os.readlink(full) }.getOrDefault("") else ""
                val isDir = if (isLink) {
                    runCatching { OsConstants.S_ISDIR(Os.stat(full).st_mode) }.getOrDefault(f.isDirectory)
                } else {
                    OsConstants.S_ISDIR(st.st_mode)
                }
                val mode = "%04o".format(st.st_mode and 0x0FFF)
                out.add(
                    RootFileEntry(
                        name = name,
                        fullPath = full,
                        isDirectory = isDir,
                        isSymlink = isLink,
                        symlinkTarget = target,
                        sizeBytes = if (isDir) 0L else st.st_size.coerceAtLeast(0L),
                        mtimeSec = st.st_mtime,
                        modeOctal = mode,
                        owner = st.st_uid.toString(),
                        group = st.st_gid.toString(),
                    )
                )
            } else {
                out.add(
                    RootFileEntry(
                        name = name,
                        fullPath = full,
                        isDirectory = f.isDirectory,
                        sizeBytes = if (f.isDirectory) 0L else f.length().coerceAtLeast(0L),
                        mtimeSec = f.lastModified() / 1000L,
                        modeOctal = "0644",
                    )
                )
            }
        }
        return out
    }

    private fun listDirRootSingleShot(norm: String): List<RootFileEntry> {
        // Trailing slash ensures symlinks like /sdcard -> /storage/self/primary list their contents!
        val dirArg = if (norm == "/") "/" else "$norm/"
        val cmd = "ls -lAn --full-time ${q(dirArg)} 2>/dev/null || ls -lAn ${q(dirArg)} 2>/dev/null"
        val lines = runCatching {
            KsuCli.SHELL.newJob().add(cmd).to(ArrayList<String>(), null).exec().out
        }.getOrDefault(emptyList())

        val entries = ArrayList<RootFileEntry>(lines.size)
        // Formats supported:
        // 1) toybox/GNU --full-time: drwxr-xr-x 2 0 0 4096 2026-12-31 12:34:56.000000000 +0800 name [-> target]
        // 2) standard toybox ls -lAn: drwxr-xr-x 2 0 0 4096 2026-12-31 12:34 name [-> target]
        val fullTimeRegex = Regex(
            """^([dlbcps\-][rwxstST\-]{9}[.+@]?)\s+\d+\s+(\S+)\s+(\S+)\s+(\d+(?:,\s*\d+)?)\s+(\d{4}-\d{2}-\d{2})\s+(\d{2}:\d{2}(?::\d{2})?)(?:\.\d+)?(?:\s+[+-]\d{4})?\s+(.+)$"""
        )
        for (raw in lines) {
            if (raw.startsWith("total ") || raw.isBlank()) continue
            val m = fullTimeRegex.matchEntire(raw) ?: continue
            val permStr = m.groupValues[1]
            val owner = m.groupValues[2]
            val group = m.groupValues[3]
            val size = m.groupValues[4].toLongOrNull() ?: 0L
            val dateStr = m.groupValues[5]
            val timeStr = m.groupValues[6]
            val namePart = m.groupValues[7]

            val typeChar = permStr[0]
            val isLink = typeChar == 'l'
            var name = namePart
            var target = ""
            if (isLink) {
                val arrowIdx = namePart.indexOf(" -> ")
                if (arrowIdx > 0) {
                    name = namePart.substring(0, arrowIdx)
                    target = namePart.substring(arrowIdx + 4)
                }
            }
            if (name.isEmpty() || name == "." || name == "..") continue
            val isDir = typeChar == 'd' || (isLink && (target.endsWith("/") || target in setOf("/sdcard", "/storage/self/primary", "/system/bin", "/vendor")))
            val full = if (norm == "/") "/$name" else "$norm/$name"
            val mtime = parseDateTimeSec(dateStr, timeStr)
            entries.add(
                RootFileEntry(
                    name = name,
                    fullPath = full,
                    isDirectory = isDir,
                    isSymlink = isLink,
                    symlinkTarget = target,
                    sizeBytes = if (isDir) 0L else size,
                    mtimeSec = mtime,
                    modeOctal = permStringToOctal(permStr),
                    owner = owner,
                    group = group,
                )
            )
        }
        return entries
    }

    private fun parseDateTimeSec(dateStr: String, timeStr: String): Long {
        val fullTime = if (timeStr.length == 5) "$dateStr $timeStr:00" else "$dateStr $timeStr"
        return runCatching { (fullTimeParser.get()?.parse(fullTime)?.time ?: 0L) / 1000L }.getOrDefault(0L)
    }

    private fun permStringToOctal(perm: String): String {
        if (perm.length < 10) return "0644"
        var special = 0
        var u = 0
        var g = 0
        var o = 0
        if (perm[1] == 'r') u += 4
        if (perm[2] == 'w') u += 2
        if (perm[3] == 'x' || perm[3] == 's') u += 1
        if (perm[3] == 's' || perm[3] == 'S') special += 4

        if (perm[4] == 'r') g += 4
        if (perm[5] == 'w') g += 2
        if (perm[6] == 'x' || perm[6] == 's') g += 1
        if (perm[6] == 's' || perm[6] == 'S') special += 2

        if (perm[7] == 'r') o += 4
        if (perm[8] == 'w') o += 2
        if (perm[9] == 'x' || perm[9] == 't') o += 1
        if (perm[9] == 't' || perm[9] == 'T') special += 1
        return "$special$u$g$o"
    }

    fun sortEntries(
        entries: List<RootFileEntry>,
        field: FileSortField,
        ascending: Boolean,
    ): List<RootFileEntry> {
        val cmp = when (field) {
            FileSortField.NAME -> compareBy<RootFileEntry> { it.name.lowercase() }
            FileSortField.TIME -> compareBy<RootFileEntry> { it.mtimeSec }.thenBy { it.name.lowercase() }
            FileSortField.SIZE -> compareBy<RootFileEntry> { it.sizeBytes }.thenBy { it.name.lowercase() }
        }
        val ordered = if (ascending) cmp else cmp.reversed()
        return entries.sortedWith(compareByDescending<RootFileEntry> { it.isDirectory }.then(ordered))
    }

    @Suppress("DEPRECATION")
    fun loadApkIcon(context: Context, apkPath: String): ImageBitmap? {
        apkIconCache.get(apkPath)?.let { return it }
        val local = ensureReadableLocalCopy(context, apkPath) ?: return null
        val isTemp = local.parentFile?.name == "kac_fm_tmp"
        return try {
            val pm = context.packageManager
            val info = pm.getPackageArchiveInfo(local.absolutePath, 0) ?: return null
            val appInfo = info.applicationInfo ?: return null
            appInfo.sourceDir = local.absolutePath
            appInfo.publicSourceDir = local.absolutePath
            val drawable = appInfo.loadIcon(pm) ?: return null
            val bmp = drawableToBitmap(drawable, 72)
            val img = bmp.asImageBitmap()
            apkIconCache.put(apkPath, img)
            img
        } catch (_: Throwable) {
            null
        } finally {
            if (isTemp) local.delete()
        }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            return if (src.width > sizePx * 2) {
                Bitmap.createScaledBitmap(src, sizePx, sizePx, true)
            } else {
                src
            }
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    fun listZipEntries(
        context: Context,
        zipPath: String,
        innerDir: String = "",
    ): List<RootFileEntry> {
        val cleanInner = innerDir.trim('/').let { if (it.isEmpty()) "" else "$it/" }
        val localFile = ensureReadableLocalCopy(context, zipPath) ?: return emptyList()
        val isTemp = localFile.parentFile?.name == "kac_fm_tmp"
        return try {
            ZipFile(localFile).use { zf ->
                val dirs = LinkedHashSet<String>()
                val files = mutableListOf<RootFileEntry>()
                val enumEntries = zf.entries()
                while (enumEntries.hasMoreElements()) {
                    val e = enumEntries.nextElement()
                    val name = e.name.trimStart('/')
                    if (!name.startsWith(cleanInner)) continue
                    val rest = name.removePrefix(cleanInner)
                    if (rest.isEmpty()) continue
                    val slash = rest.indexOf('/')
                    if (slash >= 0) {
                        val subDir = rest.substring(0, slash)
                        if (subDir.isNotEmpty()) dirs.add(subDir)
                    } else if (!e.isDirectory) {
                        files.add(
                            RootFileEntry(
                                name = rest,
                                fullPath = "$zipPath!/$name",
                                isDirectory = false,
                                sizeBytes = e.size.coerceAtLeast(0L),
                                mtimeSec = e.time / 1000L,
                                modeOctal = "zip",
                                isZipEntry = true,
                                zipContainerPath = zipPath,
                                zipEntryPath = name,
                            )
                        )
                    }
                }
                val dirEntries = dirs.sortedBy { it.lowercase() }.map { d ->
                    RootFileEntry(
                        name = d,
                        fullPath = "$zipPath!/$cleanInner$d",
                        isDirectory = true,
                        modeOctal = "zip",
                        isZipEntry = true,
                        zipContainerPath = zipPath,
                        zipEntryPath = "$cleanInner$d",
                    )
                }
                dirEntries + files.sortedBy { it.name.lowercase() }
            }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            if (isTemp) localFile.delete()
        }
    }

    fun readKsuModuleZipInfo(context: Context, zipPath: String): KsuModuleZipInfo? {
        val localFile = ensureReadableLocalCopy(context, zipPath) ?: return null
        val isTemp = localFile.parentFile?.name == "kac_fm_tmp"
        return try {
            ZipFile(localFile).use { zf ->
                val propEntry = zf.getEntry("module.prop") ?: return null
                val props = LinkedHashMap<String, String>()
                zf.getInputStream(propEntry).bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        val idx = line.indexOf('=')
                        if (idx > 0) {
                            props[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                        }
                    }
                }
                KsuModuleZipInfo(
                    filePath = zipPath,
                    id = props["id"].orEmpty(),
                    name = props["name"].orEmpty().ifBlank { File(zipPath).nameWithoutExtension },
                    version = props["version"].orEmpty().ifBlank { "-" },
                    author = props["author"].orEmpty().ifBlank { "-" },
                    description = props["description"].orEmpty(),
                    sizeBytes = localFile.length(),
                )
            }
        } catch (_: Throwable) {
            null
        } finally {
            if (isTemp) localFile.delete()
        }
    }

    fun isKsuModuleZip(context: Context, zipPath: String): Boolean =
        readKsuModuleZipInfo(context, zipPath) != null

    fun isKeyboxXml(path: String): Boolean {
        val f = File(path)
        val head = if (f.isFile && f.canRead()) {
            runCatching { f.inputStream().use { ByteArray(2048).let { buf -> val n = it.read(buf); if (n > 0) String(buf, 0, n) else "" } } }.getOrDefault("")
        } else {
            runCatching {
                KsuCli.SHELL.newJob()
                    .add("head -c 2048 ${q(path)} 2>/dev/null")
                    .to(ArrayList<String>(), null)
                    .exec().out.joinToString("\n")
            }.getOrDefault("")
        }
        return head.contains("AndroidAttestation") || head.contains("BEGIN CERTIFICATE")
    }

    fun readHexPreview(context: Context, path: String, maxBytes: Int = 4096): Result<String> = runCatching {
        val local = ensureReadableLocalCopy(context, path) ?: error("无法读取文件")
        val isTemp = local.parentFile?.name == "kac_fm_tmp"
        try {
            val bytes = local.inputStream().use { input ->
                val buf = ByteArray(maxBytes)
                val n = input.read(buf)
                if (n <= 0) ByteArray(0) else buf.copyOf(n)
            }
            if (bytes.isEmpty()) return@runCatching "(空文件)"
            val sb = StringBuilder()
            var offset = 0
            while (offset < bytes.size) {
                val end = (offset + 16).coerceAtMost(bytes.size)
                sb.append("%06X  ".format(offset))
                for (i in offset until offset + 16) {
                    if (i < end) sb.append("%02X ".format(bytes[i])) else sb.append("   ")
                    if (i == offset + 7) sb.append(' ')
                }
                sb.append(' ')
                for (i in offset until end) {
                    val b = bytes[i].toInt() and 0xFF
                    sb.append(if (b in 32..126) b.toChar() else '.')
                }
                sb.append('\n')
                offset += 16
            }
            sb.toString().trimEnd()
        } finally {
            if (isTemp) local.delete()
        }
    }

    fun ensureReadableLocalCopy(context: Context, rootPath: String): File? {
        val direct = File(rootPath)
        if (direct.exists() && direct.canRead()) return direct
        val tmpDir = File(context.cacheDir, "kac_fm_tmp").apply { mkdirs() }
        val tmp = File(tmpDir, "copy_${System.nanoTime()}_${direct.name.replace('/', '_')}")
        val ok = KsuCli.SHELL.newJob()
            .add("cp -f ${q(rootPath)} ${q(tmp.absolutePath)} && chmod 644 ${q(tmp.absolutePath)}")
            .exec().isSuccess
        return if (ok && tmp.exists()) tmp else null
    }

    fun extractZipToDir(context: Context, zipPath: String, destDir: String, singleEntry: String? = null): Result<Int> = runCatching {
        val localZip = ensureReadableLocalCopy(context, zipPath) ?: error("无法读取压缩包")
        val isTemp = localZip.parentFile?.name == "kac_fm_tmp"
        val stage = File(context.cacheDir, "kac_unzip_${System.nanoTime()}").apply { mkdirs() }
        var count = 0
        try {
            ZipFile(localZip).use { zf ->
                val entries = zf.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    val clean = e.name.trimStart('/')
                    if (clean.contains("..")) continue
                    if (singleEntry != null && clean != singleEntry && !clean.startsWith("$singleEntry/")) continue
                    val rel = if (singleEntry != null && clean == singleEntry) {
                        clean.substringAfterLast('/')
                    } else if (singleEntry != null) {
                        clean.removePrefix("$singleEntry/")
                    } else {
                        clean
                    }
                    if (rel.isEmpty()) continue
                    val out = File(stage, rel)
                    if (!out.canonicalPath.startsWith(stage.canonicalPath)) continue
                    if (e.isDirectory) {
                        out.mkdirs()
                    } else {
                        out.parentFile?.mkdirs()
                        zf.getInputStream(e).use { input ->
                            FileOutputStream(out).use { fos -> input.copyTo(fos) }
                        }
                        count++
                    }
                }
            }
            if (count > 0) {
                val ok = KsuCli.SHELL.newJob()
                    .add("mkdir -p ${q(destDir)} && cp -rf ${q(stage.absolutePath)}/. ${q(destDir)}/")
                    .exec().isSuccess
                if (!ok) error("写入目标目录失败")
            }
            count
        } finally {
            stage.deleteRecursively()
            if (isTemp) localZip.delete()
        }
    }

    fun packToZip(context: Context, sourcePaths: List<String>, destZipPath: String): Result<Int> = runCatching {
        if (sourcePaths.isEmpty()) error("未选择文件")
        val stage = File(context.cacheDir, "kac_pack_${System.nanoTime()}").apply { mkdirs() }
        val tmpZip = File(context.cacheDir, "kac_out_${System.nanoTime()}.zip")
        var count = 0
        try {
            for (src in sourcePaths) {
                val ok = KsuCli.SHELL.newJob()
                    .add("cp -rf ${q(src)} ${q(stage.absolutePath)}/ && chmod -R a+r ${q(stage.absolutePath)}")
                    .exec().isSuccess
                if (!ok) error("读取 $src 失败")
            }
            ZipOutputStream(FileOutputStream(tmpZip)).use { zos ->
                stage.walkTopDown().forEach { f ->
                    if (f == stage) return@forEach
                    val rel = f.relativeTo(stage).path.replace('\\', '/')
                    if (f.isDirectory) {
                        zos.putNextEntry(ZipEntry("$rel/"))
                        zos.closeEntry()
                    } else {
                        zos.putNextEntry(ZipEntry(rel))
                        f.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                        count++
                    }
                }
            }
            val moveOk = KsuCli.SHELL.newJob()
                .add("cp -f ${q(tmpZip.absolutePath)} ${q(destZipPath)} && chmod 644 ${q(destZipPath)}")
                .exec().isSuccess
            if (!moveOk) error("保存压缩包失败")
            count
        } finally {
            stage.deleteRecursively()
            tmpZip.delete()
        }
    }

    fun copyPaths(paths: List<String>, destDir: String): Boolean {
        if (paths.isEmpty()) return false
        val cmds = paths.joinToString(" && ") { "cp -af ${q(it)} ${q(destDir)}/" }
        return KsuCli.SHELL.newJob().add("mkdir -p ${q(destDir)} && $cmds").exec().isSuccess
    }

    fun movePaths(paths: List<String>, destDir: String): Boolean {
        if (paths.isEmpty()) return false
        val cmds = paths.joinToString(" && ") { "mv -f ${q(it)} ${q(destDir)}/" }
        return KsuCli.SHELL.newJob().add("mkdir -p ${q(destDir)} && $cmds").exec().isSuccess
    }

    fun deletePaths(paths: List<String>): Boolean {
        if (paths.isEmpty()) return false
        val safe = paths.filter { normalizePath(it) != "/" && normalizePath(it) != "/data" && normalizePath(it) != "/system" }
        if (safe.isEmpty()) return false
        val cmds = safe.joinToString(" && ") { "rm -rf ${q(it)}" }
        return KsuCli.SHELL.newJob().add(cmds).exec().isSuccess
    }

    fun renamePath(fullPath: String, newName: String): Boolean {
        val clean = newName.trim().replace("/", "")
        if (clean.isEmpty()) return false
        val parent = parentPath(fullPath)
        val dst = if (parent == "/") "/$clean" else "$parent/$clean"
        return KsuCli.SHELL.newJob().add("mv -f ${q(fullPath)} ${q(dst)}").exec().isSuccess
    }

    fun createFile(dir: String, name: String): Boolean {
        val clean = name.trim().replace("/", "")
        if (clean.isEmpty()) return false
        val dst = if (normalizePath(dir) == "/") "/$clean" else "${normalizePath(dir)}/$clean"
        return KsuCli.SHELL.newJob().add("touch ${q(dst)}").exec().isSuccess
    }

    fun createDir(dir: String, name: String): Boolean {
        val clean = name.trim().replace("/", "")
        if (clean.isEmpty()) return false
        val dst = if (normalizePath(dir) == "/") "/$clean" else "${normalizePath(dir)}/$clean"
        return KsuCli.SHELL.newJob().add("mkdir -p ${q(dst)}").exec().isSuccess
    }

    fun createSymlink(target: String, linkDir: String, linkName: String): Boolean {
        val clean = linkName.trim().replace("/", "")
        if (clean.isEmpty() || target.isBlank()) return false
        val dst = if (normalizePath(linkDir) == "/") "/$clean" else "${normalizePath(linkDir)}/$clean"
        return KsuCli.SHELL.newJob().add("ln -s ${q(target.trim())} ${q(dst)}").exec().isSuccess
    }

    fun chmodPath(path: String, octal: String): Boolean {
        val clean = octal.trim()
        if (!Regex("^[0-7]{3,4}$").matches(clean)) return false
        return KsuCli.SHELL.newJob().add("chmod $clean ${q(path)}").exec().isSuccess
    }

    fun chownPath(path: String, ownerGroup: String): Boolean {
        val clean = ownerGroup.trim()
        if (!Regex("^[a-zA-Z0-9_.:-]+$").matches(clean)) return false
        return KsuCli.SHELL.newJob().add("chown $clean ${q(path)}").exec().isSuccess
    }

    fun isElfBinary(path: String): Boolean {
        val f = File(path)
        if (f.isFile && f.canRead()) {
            return runCatching {
                f.inputStream().use { inp ->
                    val b = ByteArray(4)
                    inp.read(b) == 4 && b[0] == 0x7F.toByte() && b[1] == 'E'.code.toByte() && b[2] == 'L'.code.toByte() && b[3] == 'F'.code.toByte()
                }
            }.getOrDefault(false)
        }
        val hex = runCatching {
            KsuCli.SHELL.newJob()
                .add("head -c 4 ${q(path)} 2>/dev/null | od -An -tx1 | tr -d ' \\n'")
                .to(ArrayList<String>(), null)
                .exec().out.joinToString("").lowercase()
        }.getOrDefault("")
        return hex.startsWith("7f454c46")
    }

    /**
     * Builds a smart execution command that handles BOTH:
     * 1) ELF native binaries (including ELF binaries with .sh extension on noexec /sdcard!)
     *    by staging into an executable temp path, chmod 755, executing directly, and cleaning up.
     * 2) Normal text shell scripts via `sh`.
     */
    fun buildExecuteCommand(context: Context, path: String, useRoot: Boolean): String {
        val qPath = q(path)
        if (isElfBinary(path)) {
            val isNoExecStorage = path.startsWith("/sdcard") || path.startsWith("/storage")
            return if (useRoot) {
                if (isNoExecStorage) {
                    "KAC_BIN=\"/data/local/tmp/.kac_elf_$$\" && cp -f $qPath \"\$KAC_BIN\" && chmod 755 \"\$KAC_BIN\" && \"\$KAC_BIN\"; KAC_RC=\$?; rm -f \"\$KAC_BIN\"; [ \$KAC_RC -ne 0 ] && echo \"[exit \$KAC_RC]\""
                } else {
                    "chmod +x $qPath 2>/dev/null; $qPath"
                }
            } else {
                val appTmp = "${context.codeCacheDir.absolutePath}/.kac_elf_$$"
                if (isNoExecStorage) {
                    "cp -f $qPath ${q(appTmp)} && chmod 755 ${q(appTmp)} && ${q(appTmp)}; KAC_RC=\$?; rm -f ${q(appTmp)}; [ \$KAC_RC -ne 0 ] && echo \"[提示] 普通权限无法在 noexec/W^X 限制下直接执行 ELF，请切换 Root 权限执行 (exit \$KAC_RC)\""
                } else {
                    "$qPath"
                }
            }
        }
        return "sh $qPath"
    }

    fun readTextFileSafe(context: Context, path: String, maxBytes: Int = 96 * 1024): Result<TextFileReadResult> = runCatching {
        val local = ensureReadableLocalCopy(context, path) ?: error("读取失败")
        val isTemp = local.parentFile?.name == "kac_fm_tmp"
        try {
            val total = local.length().coerceAtLeast(0L)
            val bytes = local.inputStream().use { inp ->
                val buf = ByteArray(maxBytes)
                val n = inp.read(buf)
                if (n <= 0) ByteArray(0) else buf.copyOf(n)
            }
            val sampleLen = bytes.size.coerceAtMost(4096)
            var nulFound = false
            var ctrlCount = 0
            for (i in 0 until sampleLen) {
                val b = bytes[i].toInt() and 0xFF
                if (b == 0) {
                    nulFound = true
                    break
                }
                if (b < 0x09 || (b in 0x0E..0x1F)) ctrlCount++
            }
            val isBinary = nulFound || (sampleLen > 64 && ctrlCount * 5 > sampleLen)
            val text = if (isBinary) "" else String(bytes, Charsets.UTF_8)
            TextFileReadResult(
                text = text,
                totalBytes = total,
                isTruncated = total > maxBytes.toLong(),
                isBinary = isBinary,
            )
        } finally {
            if (isTemp) local.delete()
        }
    }

    /**
     * Ultra-fast paginated raw-byte reader (NEVER uses libsu readLine() which stalls on binary/long lines!).
     * Reads [maxBytes] starting at [offsetBytes], sanitizing NUL/control bytes off the UI thread so
     * Compose & Skia render even multi-MB binary/log files at 120fps without HarfBuzz font-fallback stalls.
     */
    data class FastTextPage(
        val text: String,
        val totalBytes: Long,
        val nextOffset: Long,
        val hasMore: Boolean,
    )

    fun readTextPageFast(
        context: Context,
        path: String,
        offsetBytes: Long = 0L,
        maxBytes: Int = 128 * 1024,
    ): Result<FastTextPage> = runCatching {
        val f = File(path)
        var rawBytes: ByteArray
        var totalSize: Long
        if (f.isFile && f.canRead()) {
            totalSize = f.length().coerceAtLeast(0L)
            rawBytes = java.io.RandomAccessFile(f, "r").use { raf ->
                if (offsetBytes >= totalSize) {
                    ByteArray(0)
                } else {
                    raf.seek(offsetBytes)
                    val toRead = minOf(maxBytes.toLong(), totalSize - offsetBytes).toInt().coerceAtLeast(0)
                    val buf = ByteArray(toRead)
                    var readTotal = 0
                    while (readTotal < toRead) {
                        val n = raf.read(buf, readTotal, toRead - readTotal)
                        if (n <= 0) break
                        readTotal += n
                    }
                    if (readTotal == toRead) buf else buf.copyOf(readTotal)
                }
            }
        } else {
            val tmp = File(context.cacheDir, "kac_pg_${System.nanoTime()}.bin")
            try {
                val startByte1 = offsetBytes + 1L
                val sizeStr = withNewRootShell {
                    val res = newJob()
                        .add(
                            "SIZE=\$(stat -c '%s' ${q(path)} 2>/dev/null || echo 0); " +
                                "tail -c +$startByte1 ${q(path)} 2>/dev/null | head -c $maxBytes > ${q(tmp.absolutePath)} && chmod 644 ${q(tmp.absolutePath)}; " +
                                "echo \"\$SIZE\""
                        )
                        .to(ArrayList<String>(), ArrayList<String>())
                        .exec()
                    res.out.lastOrNull()?.trim() ?: "0"
                }
                totalSize = sizeStr.toLongOrNull() ?: tmp.length()
                rawBytes = if (tmp.exists()) tmp.readBytes() else ByteArray(0)
            } finally {
                tmp.delete()
            }
        }

        val decoded = sanitizeForFastEditor(rawBytes)
        val nextOffset = offsetBytes + rawBytes.size.toLong()
        FastTextPage(
            text = decoded,
            totalBytes = totalSize.coerceAtLeast(nextOffset),
            nextOffset = nextOffset,
            hasMore = nextOffset < totalSize && rawBytes.isNotEmpty(),
        )
    }

    private fun sanitizeForFastEditor(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        // Fast check: if valid UTF-8 with no NUL/bad control chars, decode directly
        val raw = String(bytes, Charsets.UTF_8)
        val sb = StringBuilder(raw.length)
        var dirty = false
        for (i in raw.indices) {
            val c = raw[i]
            val code = c.code
            if (code == 0 || (code < 0x20 && c != '\n' && c != '\r' && c != '\t') || code == 0x7F || c == '\uFFFD') {
                sb.append('·')
                dirty = true
            } else {
                sb.append(c)
            }
        }
        return if (dirty) sb.toString() else raw
    }

    fun readTextFileFast(path: String, maxBytes: Int = 512 * 1024): Result<String> = runCatching {
        val f = File(path)
        if (f.isFile && f.canRead()) {
            return@runCatching f.inputStream().use { inp ->
                val buf = ByteArray(maxBytes)
                val n = inp.read(buf)
                if (n <= 0) "" else sanitizeForFastEditor(buf.copyOf(n))
            }
        }
        withNewRootShell {
            val res = newJob()
                .add("head -c $maxBytes ${q(path)}")
                .to(ArrayList<String>(), ArrayList<String>())
                .exec()
            if (!res.isSuccess && res.out.isEmpty()) error(res.err.joinToString(" ").ifBlank { "读取失败" })
            res.out.joinToString("\n")
        }
    }

    fun readTextFile(path: String, maxBytes: Int = 512 * 1024): Result<String> = runCatching {
        val f = File(path)
        if (f.isFile && f.canRead()) {
            return@runCatching f.inputStream().use { input ->
                val buf = ByteArray(maxBytes)
                val n = input.read(buf)
                if (n <= 0) "" else String(buf, 0, n, Charsets.UTF_8)
            }
        }
        val res = KsuCli.SHELL.newJob()
            .add("head -c $maxBytes ${q(path)}")
            .to(ArrayList<String>(), ArrayList<String>())
            .exec()
        if (!res.isSuccess) error(res.err.joinToString(" ").ifBlank { "读取失败" })
        res.out.joinToString("\n")
    }

    fun writeTextFilePreservePerms(
        context: Context,
        path: String,
        content: String,
        keepTailFromOffset: Long? = null,
    ): Result<Unit> = runCatching {
        val tmp = File(context.cacheDir, "kac_edit_${System.nanoTime()}.tmp")
        try {
            tmp.writeText(content, Charsets.UTF_8)
            val tailAppendCmd = if (keepTailFromOffset != null && keepTailFromOffset > 0L) {
                "tail -c +${keepTailFromOffset + 1L} \"\$TARGET\" >> \"\$SRC\" 2>/dev/null || true"
            } else {
                "true"
            }
            val cmd = """
                TARGET=${q(path)}
                SRC=${q(tmp.absolutePath)}
                MODE=${'$'}(stat -c '%a' "${'$'}TARGET" 2>/dev/null || echo '644')
                OWNER=${'$'}(stat -c '%u:%g' "${'$'}TARGET" 2>/dev/null || echo '')
                $tailAppendCmd &&
                cat "${'$'}SRC" > "${'$'}TARGET" &&
                chmod "${'$'}MODE" "${'$'}TARGET" 2>/dev/null || true
                [ -n "${'$'}OWNER" ] && chown "${'$'}OWNER" "${'$'}TARGET" 2>/dev/null || true
            """.trimIndent()
            val ok = KsuCli.SHELL.newJob().add(cmd).exec().isSuccess
            if (!ok) error("保存失败")
        } finally {
            tmp.delete()
        }
    }

    fun searchInDir(dir: String, query: String, searchContent: Boolean = false): List<RootFileEntry> {
        val qTrim = query.trim()
        if (qTrim.isEmpty()) return emptyList()
        val norm = normalizePath(dir)
        val cmd = if (searchContent) {
            "grep -rIl -- ${q(qTrim)} ${q(norm)} 2>/dev/null | head -n 80"
        } else {
            "find ${q(norm)} -maxdepth 4 -iname ${q("*$qTrim*")} 2>/dev/null | head -n 80"
        }
        val paths = runCatching {
            KsuCli.SHELL.newJob().add(cmd).to(ArrayList<String>(), null).exec().out
        }.getOrDefault(emptyList())

        return paths.mapNotNull { p ->
            val clean = p.trim()
            if (clean.isEmpty() || clean == norm) return@mapNotNull null
            val st = runCatching { Os.lstat(clean) }.getOrNull()
            if (st != null) {
                val isDir = OsConstants.S_ISDIR(st.st_mode)
                RootFileEntry(
                    name = clean.substringAfterLast('/'),
                    fullPath = clean,
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else st.st_size.coerceAtLeast(0L),
                    mtimeSec = st.st_mtime,
                    modeOctal = "%04o".format(st.st_mode and 0x0FFF),
                )
            } else {
                RootFileEntry(
                    name = clean.substringAfterLast('/'),
                    fullPath = clean,
                    isDirectory = File(clean).isDirectory,
                    sizeBytes = 0L,
                    mtimeSec = 0L,
                    modeOctal = "0644",
                )
            }
        }
    }

    fun computeHashes(path: String): Result<FileHashInfo> = runCatching {
        val cmd = """
            MD5=${'$'}(md5sum ${q(path)} 2>/dev/null | awk '{print ${'$'}1}')
            SHA=${'$'}(sha256sum ${q(path)} 2>/dev/null | awk '{print ${'$'}1}')
            SZ=${'$'}(stat -c '%s' ${q(path)} 2>/dev/null || echo 0)
            echo "${'$'}MD5|${'$'}SHA|${'$'}SZ"
        """.trimIndent()
        val line = KsuCli.SHELL.newJob().add(cmd).to(ArrayList<String>(), null).exec().out.firstOrNull().orEmpty()
        val parts = line.split('|')
        FileHashInfo(
            md5 = parts.getOrElse(0) { "-" },
            sha256 = parts.getOrElse(1) { "-" },
            sizeBytes = parts.getOrElse(2) { "0" }.toLongOrNull() ?: 0L,
        )
    }

    private fun detectApkSignatureSchemes(apkFile: File): String {
        val schemes = mutableListOf<String>()
        runCatching {
            ZipFile(apkFile).use { zf ->
                val en = zf.entries()
                while (en.hasMoreElements()) {
                    val name = en.nextElement().name
                    if (name.startsWith("META-INF/") && name.endsWith(".SF")) {
                        schemes.add("V1")
                        break
                    }
                }
            }
        }
        // Parse APK Signing Block magic ("APK Sig Block 42") right before Central Directory
        runCatching {
            RandomAccessFile(apkFile, "r").use { raf ->
                val fileLen = raf.length()
                if (fileLen < 64) return@use
                val searchSize = minOf(fileLen, 65560L).toInt()
                val tail = ByteArray(searchSize)
                raf.seek(fileLen - searchSize)
                raf.readFully(tail)
                var eocdOffset = -1
                for (i in searchSize - 22 downTo 0) {
                    if (tail[i] == 0x50.toByte() && tail[i + 1] == 0x4B.toByte() &&
                        tail[i + 2] == 0x05.toByte() && tail[i + 3] == 0x06.toByte()
                    ) {
                        eocdOffset = i
                        break
                    }
                }
                if (eocdOffset < 0) return@use
                val cdOffset = ByteBuffer.wrap(tail, eocdOffset + 16, 4).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
                if (cdOffset < 32 || cdOffset > fileLen) return@use
                val footer = ByteArray(24)
                raf.seek(cdOffset - 24)
                raf.readFully(footer)
                val magic = String(footer, 8, 16, Charsets.US_ASCII)
                if (magic != "APK Sig Block 42") return@use
                val blockSize = ByteBuffer.wrap(footer, 0, 8).order(ByteOrder.LITTLE_ENDIAN).long
                val blockStart = cdOffset - blockSize - 8
                if (blockStart < 0 || blockSize > 4 * 1024 * 1024) return@use
                val block = ByteArray((blockSize - 24).toInt().coerceAtLeast(0))
                raf.seek(blockStart + 8)
                raf.readFully(block)
                val bb = ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN)
                while (bb.remaining() >= 12) {
                    val pairLen = bb.long
                    if (pairLen < 4 || pairLen > bb.remaining()) break
                    val id = bb.int
                    if (id == 0x7109871a) schemes.add("V2")
                    if (id == 0xf05368c0.toInt() || id == 0x1b93ad61) schemes.add("V3")
                    bb.position(bb.position() + (pairLen - 4).toInt())
                }
            }
        }
        return if (schemes.isEmpty()) "未签名" else schemes.distinct().joinToString(" + ")
    }

    @Suppress("DEPRECATION")
    fun inspectApk(context: Context, apkPath: String): Result<ApkInspectInfo> = runCatching {
        val local = ensureReadableLocalCopy(context, apkPath) ?: error("无法读取 APK")
        val isTemp = local.parentFile?.name == "kac_fm_tmp"
        try {
            val pm = context.packageManager
            val flags = PackageManager.GET_PERMISSIONS or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES
                else PackageManager.GET_SIGNATURES
            val info = pm.getPackageArchiveInfo(local.absolutePath, flags) ?: error("解析 APK 失败")
            val appInfo = info.applicationInfo?.apply {
                sourceDir = local.absolutePath
                publicSourceDir = local.absolutePath
            }
            val label = appInfo?.let { pm.getApplicationLabel(it).toString() } ?: local.name
            val iconBmp = appInfo?.loadIcon(pm)?.let { drawableToBitmap(it, 96).asImageBitmap() }
            val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
            } else {
                info.signatures?.firstOrNull()?.toByteArray()
            }
            val certSha = if (sigBytes != null) {
                MessageDigest.getInstance("SHA-256").digest(sigBytes)
                    .joinToString(":") { "%02X".format(it) }
            } else {
                "-"
            }
            val installedPkg = runCatching { pm.getPackageInfo(info.packageName, 0) }.getOrNull()
            val installedVer = installedPkg?.let {
                val vc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else it.versionCode.toLong()
                "${it.versionName ?: "-"} ($vc)"
            }
            val installedApp = installedPkg?.applicationInfo
            ApkInspectInfo(
                filePath = apkPath,
                label = label,
                packageName = info.packageName,
                versionName = info.versionName ?: "-",
                versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong(),
                sizeBytes = local.length(),
                signatureSchemes = detectApkSignatureSchemes(local),
                minSdk = appInfo?.minSdkVersion ?: 0,
                targetSdk = appInfo?.targetSdkVersion ?: 0,
                installedVersion = installedVer,
                installedDataDir = installedApp?.dataDir,
                installedApkPath = installedApp?.sourceDir,
                installedUid = installedApp?.uid,
                certSha256 = certSha,
                permissionsCount = info.requestedPermissions?.size ?: 0,
                icon = iconBmp,
            )
        } finally {
            if (isTemp) local.delete()
        }
    }

    fun installApkSilent(context: Context, apkPath: String): Result<String> = runCatching {
        val ext = apkPath.substringAfterLast('.', "").lowercase()
        if (ext == "apks" || ext == "xapk") {
            val local = ensureReadableLocalCopy(context, apkPath) ?: error("无法读取拆分包")
            val isTemp = local.parentFile?.name == "kac_fm_tmp"
            val stage = File(context.cacheDir, "kac_apks_${System.nanoTime()}").apply { mkdirs() }
            try {
                val apkFiles = mutableListOf<File>()
                ZipFile(local).use { zf ->
                    val en = zf.entries()
                    while (en.hasMoreElements()) {
                        val e = en.nextElement()
                        if (!e.isDirectory && e.name.endsWith(".apk", ignoreCase = true) && !e.name.contains("..")) {
                            val out = File(stage, e.name.substringAfterLast('/'))
                            zf.getInputStream(e).use { input ->
                                FileOutputStream(out).use { fos -> input.copyTo(fos) }
                            }
                            apkFiles.add(out)
                        }
                    }
                }
                if (apkFiles.isEmpty()) error("压缩包内无 APK")
                val totalSize = apkFiles.sumOf { it.length() }
                val script = buildString {
                    appendLine("SID=${'$'}(pm install-create -r -S $totalSize 2>&1 | sed -n 's/.*\\[\\([0-9]*\\)\\].*/\\1/p')")
                    appendLine("[ -n \"${'$'}SID\" ] || { echo 'create session failed'; exit 1; }")
                    apkFiles.forEachIndexed { idx, f ->
                        appendLine("pm install-write -S ${f.length()} \"${'$'}SID\" split_$idx.apk ${q(f.absolutePath)} || { pm install-abandon \"${'$'}SID\"; exit 1; }")
                    }
                    appendLine("pm install-commit \"${'$'}SID\"")
                }
                val res = withNewRootShell {
                    newJob().add(script).to(ArrayList<String>(), ArrayList<String>()).exec()
                }
                val out = (res.out + res.err).joinToString(" ").trim()
                if (!res.isSuccess || !out.contains("Success", ignoreCase = true)) {
                    error(out.ifBlank { "拆分包安装失败" })
                }
                "Success"
            } finally {
                stage.deleteRecursively()
                if (isTemp) local.delete()
            }
        } else {
            val localForInfo = ensureReadableLocalCopy(context, apkPath)
            val isTempLocal = localForInfo?.parentFile?.name == "kac_fm_tmp"
            val targetPkg = try {
                localForInfo?.let { context.packageManager.getPackageArchiveInfo(it.absolutePath, 0)?.packageName }
            } finally {
                if (isTempLocal && localForInfo != null) localForInfo.delete()
            }
            if (targetPkg == context.packageName) {
                // Detached self-upgrade so ActivityManager killing io.kac.core mid-install never aborts pm install
                val selfCmd = """
                    TMP=/data/local/tmp/.kac_self_inst.apk
                    cp -f ${q(apkPath)} "${'$'}TMP" &&
                    chmod 644 "${'$'}TMP" &&
                    nohup sh -c 'pm install -r -d /data/local/tmp/.kac_self_inst.apk >/dev/null 2>&1; rm -f /data/local/tmp/.kac_self_inst.apk; sleep 1; am start -n ${context.packageName}/me.weishu.kernelsu.ui.MainActivity >/dev/null 2>&1' >/dev/null 2>&1 </dev/null &
                """.trimIndent()
                val ok = withNewRootShell { newJob().add(selfCmd).exec().isSuccess }
                if (!ok) error("启动自更新失败")
                "Success"
            } else {
                val cmd = """
                    TMP=/data/local/tmp/kac_inst_${System.nanoTime()}.apk
                    cp -f ${q(apkPath)} "${'$'}TMP" &&
                    chmod 644 "${'$'}TMP" &&
                    pm install -r -d "${'$'}TMP"
                    RC=${'$'}?
                    rm -f "${'$'}TMP"
                    exit ${'$'}RC
                """.trimIndent()
                val res = withNewRootShell {
                    newJob().add(cmd).to(ArrayList<String>(), ArrayList<String>()).exec()
                }
                val out = (res.out + res.err).joinToString(" ").trim()
                if (!res.isSuccess || !out.contains("Success", ignoreCase = true)) {
                    error(out.ifBlank { "安装失败" })
                }
                "Success"
            }
        }
    }

    /**
     * Installs an in-app downloaded APK URI without ever exposing a `MediaStore.Downloads` URI
     * to OEM file managers (which on Xiaomi HyperOS triggers "檔案管理沒有權限安裝").
     * - When Root is active (LKM / GKI / Jailbreak): installs silently via detached `pm install -r -d`
     *   and auto-relaunches KernelAC if self-upgrading.
     * - When Root is not active: stages into private `FileProvider` and invokes system `PackageInstaller`
     *   directly (prompting `ACTION_MANAGE_UNKNOWN_APP_SOURCES` if not yet granted).
     */
    fun installDownloadedUpdateApk(context: Context, uri: Uri): Result<String> = runCatching {
        val otaDir = File(context.cacheDir, "kac_ota").apply { mkdirs() }
        otaDir.listFiles()?.forEach { if (it.isFile) it.delete() }
        val staged = File(otaDir, "KernelAC_update.apk")
        context.contentResolver.openInputStream(uri)?.use { inp ->
            FileOutputStream(staged).use { out -> inp.copyTo(out) }
        } ?: error("读取下载安装包失败")
        if (staged.length() < 64 * 1024L) error("安装包不完整")

        val archiveInfo = context.packageManager.getPackageArchiveInfo(staged.absolutePath, 0)
            ?: error("安装包校验失败")
        val isSelfUpgrade = archiveInfo.packageName == context.packageName

        if (rootAvailable()) {
            if (isSelfUpgrade) {
                val cmd = """
                    TMP=/data/local/tmp/.kac_ota_update.apk
                    cp -f ${q(staged.absolutePath)} "${'$'}TMP" &&
                    chmod 644 "${'$'}TMP" &&
                    nohup sh -c 'pm install -r -d /data/local/tmp/.kac_ota_update.apk >/dev/null 2>&1; rm -f /data/local/tmp/.kac_ota_update.apk; sleep 1; am start -n ${context.packageName}/me.weishu.kernelsu.ui.MainActivity >/dev/null 2>&1' >/dev/null 2>&1 </dev/null &
                """.trimIndent()
                val ok = withNewRootShell { newJob().add(cmd).exec().isSuccess }
                if (ok) return@runCatching "root_self"
            } else {
                val cmd = """
                    TMP=/data/local/tmp/.kac_ota_ext.apk
                    cp -f ${q(staged.absolutePath)} "${'$'}TMP" &&
                    chmod 644 "${'$'}TMP" &&
                    pm install -r -d "${'$'}TMP"
                    RC=${'$'}?
                    rm -f "${'$'}TMP"
                    exit ${'$'}RC
                """.trimIndent()
                val res = withNewRootShell { newJob().add(cmd).to(ArrayList<String>(), ArrayList<String>()).exec() }
                if (res.isSuccess && (res.out + res.err).joinToString(" ").contains("Success", ignoreCase = true)) {
                    staged.delete()
                    return@runCatching "root_done"
                }
            }
        }

        // Non-root fallback via app-owned FileProvider + REQUEST_INSTALL_PACKAGES (bypasses Xiaomi File Explorer)
        if (!context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return@runCatching "need_permission"
        }

        val providerUri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            staged,
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(providerUri, "application/vnd.android.package-archive")
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        "package_installer"
    }

    fun extractInstalledAppApk(context: Context, packageName: String, destDir: String): Result<String> = runCatching {
        val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
        val src = appInfo.sourceDir ?: error("未找到安装包路径")
        val label = context.packageManager.getApplicationLabel(appInfo).toString()
            .replace(Regex("[/\\\\:*?\"<>|\\s]+"), "_")
        val outName = "${label}_${packageName}.apk"
        val dst = if (normalizePath(destDir) == "/") "/$outName" else "${normalizePath(destDir)}/$outName"
        val ok = KsuCli.SHELL.newJob()
            .add("cp -f ${q(src)} ${q(dst)} && chmod 644 ${q(dst)}")
            .exec().isSuccess
        if (!ok) error("提取失败")
        dst
    }

    fun readSqlitePreview(context: Context, dbPath: String, maxRowsPerTable: Int = 60): Result<List<SqliteTablePreview>> = runCatching {
        val local = ensureReadableLocalCopy(context, dbPath) ?: error("无法读取数据库")
        val isTemp = local.parentFile?.name == "kac_fm_tmp"
        try {
            val db = SQLiteDatabase.openDatabase(local.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { conn ->
                val tables = mutableListOf<String>()
                conn.rawQuery("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name", null).use { c ->
                    while (c.moveToNext()) {
                        val name = c.getString(0)
                        if (!name.startsWith("android_metadata") && !name.startsWith("sqlite_")) {
                            tables.add(name)
                        }
                    }
                }
                tables.take(25).map { tbl ->
                    val cols = mutableListOf<String>()
                    val rows = mutableListOf<List<String>>()
                    runCatching {
                        conn.rawQuery("SELECT * FROM \"$tbl\" LIMIT $maxRowsPerTable", null).use { c ->
                            cols.addAll(c.columnNames.toList())
                            while (c.moveToNext()) {
                                val r = (0 until c.columnCount).map { idx ->
                                    when (c.getType(idx)) {
                                        android.database.Cursor.FIELD_TYPE_NULL -> "NULL"
                                        android.database.Cursor.FIELD_TYPE_BLOB -> "<BLOB ${c.getBlob(idx).size}B>"
                                        else -> c.getString(idx).orEmpty().take(120)
                                    }
                                }
                                rows.add(r)
                            }
                        }
                    }
                    SqliteTablePreview(tbl, cols, rows)
                }
            }
        } finally {
            if (isTemp) local.delete()
        }
    }

    fun formatSize(bytes: Long): String = when {
        bytes < 1024L -> "${bytes}B"
        bytes < 1024L * 1024L -> String.format("%.2fK", bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> String.format("%.2fM", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2fG", bytes / (1024.0 * 1024.0 * 1024.0))
    }

    private fun applyExifOrientation(filePath: String, bmp: Bitmap): Pair<Bitmap, Boolean> {
        val orient = runCatching {
            ExifInterface(filePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val deg = when (orient) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg == 0f) return bmp to false
        val m = Matrix().apply { postRotate(deg) }
        val rotated = runCatching { Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true) }.getOrNull() ?: return bmp to false
        if (rotated !== bmp) bmp.recycle()
        return rotated to (deg == 90f || deg == 270f)
    }

    fun loadImageThumbnail(context: Context, imagePath: String): ImageBitmap? {
        imageThumbCache.get(imagePath)?.let { return it }
        val local = ensureReadableLocalCopy(context, imagePath) ?: return null
        val isTemp = local.parentFile?.name == "kac_fm_tmp"
        return try {
            if (local.length() <= 0L || local.length() > 32L * 1024L * 1024L) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(local.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            val target = 96
            while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBmp = BitmapFactory.decodeFile(local.absolutePath, opts) ?: return null
            val (bmp, _) = applyExifOrientation(local.absolutePath, rawBmp)
            val img = bmp.asImageBitmap()
            imageThumbCache.put(imagePath, img)
            img
        } catch (_: Throwable) {
            null
        } finally {
            if (isTemp) local.delete()
        }
    }

    fun loadImagePreview(context: Context, imagePath: String, displayName: String? = null): Result<ImagePreviewInfo> = runCatching {
        val local = ensureReadableLocalCopy(context, imagePath) ?: error("无法读取图片")
        val isTemp = local.parentFile?.name == "kac_fm_tmp"
        try {
            val size = local.length().coerceAtLeast(0L)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(local.absolutePath, bounds)
            val origW = bounds.outWidth
            val origH = bounds.outHeight
            if (origW <= 0 || origH <= 0) error("不支持的图片格式")
            var sample = 1
            val maxDim = maxOf(origW, origH)
            while (maxDim / sample > 2048) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBmp = BitmapFactory.decodeFile(local.absolutePath, opts) ?: error("解码图片失败")
            val (bmp, swappedAxes) = applyExifOrientation(local.absolutePath, rawBmp)
            ImagePreviewInfo(
                name = displayName ?: File(imagePath).name,
                fullPath = imagePath,
                bitmap = bmp.asImageBitmap(),
                width = if (swappedAxes) origH else origW,
                height = if (swappedAxes) origW else origH,
                sizeBytes = size,
            )
        } finally {
            if (isTemp) local.delete()
        }
    }

    fun peekIsLikelyText(context: Context, path: String): Boolean {
        val local = ensureReadableLocalCopy(context, path) ?: return false
        val isTemp = local.parentFile?.name == "kac_fm_tmp"
        return try {
            val len = local.length()
            if (len == 0L) return true
            if (len > 8L * 1024L * 1024L) return false
            val buf = ByteArray(1024)
            val n = local.inputStream().use { it.read(buf) }
            if (n <= 0) return true
            // Reject ELF / ZIP / DEX / PDF / PNG magic headers immediately
            if (n >= 4 && buf[0] == 0x7F.toByte() && buf[1] == 'E'.code.toByte()) return false
            if (n >= 2 && buf[0] == 'P'.code.toByte() && buf[1] == 'K'.code.toByte()) return false
            var ctrl = 0
            for (i in 0 until n) {
                val b = buf[i].toInt() and 0xFF
                if (b == 0) return false
                if (b < 0x09 || (b in 0x0E..0x1F)) ctrl++
            }
            ctrl * 20 <= n
        } catch (_: Throwable) {
            false
        } finally {
            if (isTemp) local.delete()
        }
    }

    fun extractZipEntryForPreview(context: Context, zipPath: String, entryPath: String): File? {
        val localZip = ensureReadableLocalCopy(context, zipPath) ?: return null
        val isTemp = localZip.parentFile?.name == "kac_fm_tmp"
        return try {
            val previewDir = File(context.cacheDir, "kac_zip_preview").apply { mkdirs() }
            val cutoff = System.currentTimeMillis() - 20L * 60L * 1000L
            previewDir.listFiles()?.forEach { if (it.isFile && it.lastModified() < cutoff) it.delete() }
            ZipFile(localZip).use { zf ->
                val clean = entryPath.trimStart('/')
                val ze = zf.getEntry(clean) ?: return null
                if (ze.isDirectory || ze.size > 16L * 1024L * 1024L) return null
                val safeName = clean.substringAfterLast('/').ifBlank { "entry" }
                    .replace(Regex("[/\\\\:*?\"<>|]"), "_")
                val out = File(previewDir, safeName)
                zf.getInputStream(ze).use { inp ->
                    FileOutputStream(out).use { fos -> inp.copyTo(fos) }
                }
                out
            }
        } catch (_: Throwable) {
            null
        } finally {
            if (isTemp) localZip.delete()
        }
    }

    /**
     * Instant (<20ms) metadata read: stat + SELinux context + symlink target.
     * Recursive directory size is computed asynchronously via [computeDirectoryStats] so opening
     * Properties on huge folders like `/sdcard/Android` or `/data` never stalls the UI.
     */
    fun inspectPropertiesFast(path: String): Result<FilePropertiesInfo> = runCatching {
        val norm = normalizePath(path)
        val cmd = """
            P=${q(norm)}
            [ -d "${'$'}P" ] && echo "DIR=1" || echo "DIR=0"
            echo "ST=${'$'}(stat -c '%A|%a|%U:%G (%u:%g)|%s|%y' "${'$'}P" 2>/dev/null)"
            echo "SE=${'$'}(ls -Zd "${'$'}P" 2>/dev/null | awk '{print ${'$'}1}')"
            echo "LN=${'$'}(readlink "${'$'}P" 2>/dev/null || echo '')"
        """.trimIndent()
        val lines = KsuCli.SHELL.newJob().add(cmd).to(ArrayList<String>(), null).exec().out
        var isDir = false
        var symMode = "-"
        var octMode = "-"
        var ownerGrp = "-"
        var fileBytes = 0L
        var mtime = "-"
        var seCtx = "-"
        var linkTo = ""

        for (line in lines) {
            when {
                line.startsWith("DIR=") -> isDir = line.removePrefix("DIR=").trim() == "1"
                line.startsWith("ST=") -> {
                    val p = line.removePrefix("ST=").split('|')
                    symMode = p.getOrElse(0) { "-" }.trim().ifBlank { "-" }
                    octMode = p.getOrElse(1) { "-" }.trim().padStart(4, '0')
                    ownerGrp = p.getOrElse(2) { "-" }.trim().ifBlank { "-" }
                    fileBytes = p.getOrElse(3) { "0" }.trim().toLongOrNull() ?: 0L
                    mtime = p.getOrElse(4) { "-" }.trim().substringBefore('.').ifBlank { "-" }
                }
                line.startsWith("SE=") -> seCtx = line.removePrefix("SE=").trim().ifBlank { "-" }
                line.startsWith("LN=") -> linkTo = line.removePrefix("LN=").trim()
            }
        }
        FilePropertiesInfo(
            name = norm.substringAfterLast('/').ifEmpty { "/" },
            fullPath = norm,
            isDirectory = isDir,
            sizeBytes = fileBytes,
            isComputingSize = isDir,
            itemSummary = if (isDir) "正在统计子项…" else "",
            modeSymbolic = symMode,
            modeOctal = octMode,
            ownerGroup = ownerGrp,
            selinuxContext = seCtx,
            symlinkTarget = linkTo,
            modifiedTime = mtime,
        )
    }

    fun computeDirectoryStats(path: String): Result<DirectorySizeStats> = runCatching {
        val norm = normalizePath(path)
        // Run in an isolated root shell so closing Properties never blocks directory navigation on KsuCli.SHELL
        val lines = withNewRootShell {
            val simpleCmd = """
                P=${q(norm)}
                DIR_BYTES=${'$'}(timeout 2 du -sb "${'$'}P" 2>/dev/null | awk '{print ${'$'}1}')
                DCNT=${'$'}(timeout 2 find "${'$'}P" -maxdepth 3 -mindepth 1 -type d 2>/dev/null | wc -l)
                FCNT=${'$'}(timeout 2 find "${'$'}P" -maxdepth 3 -type f 2>/dev/null | wc -l)
                echo "${'$'}{DIR_BYTES:-0}|${'$'}{DCNT:-0}|${'$'}{FCNT:-0}"
            """.trimIndent()
            newJob().add(simpleCmd).to(ArrayList<String>(), null).exec().out
        }
        val parts = lines.lastOrNull()?.split('|').orEmpty()
        DirectorySizeStats(
            totalBytes = parts.getOrNull(0)?.trim()?.toLongOrNull() ?: 0L,
            folderCount = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0,
            fileCount = parts.getOrNull(2)?.trim()?.toIntOrNull() ?: 0,
        )
    }

    fun queryStorageVolumes(): List<StorageVolumeStat> {
        fun statMount(label: String, displayPath: String, probePath: String): StorageVolumeStat? = runCatching {
            val sf = StatFs(probePath)
            val total = sf.totalBytes
            val avail = sf.availableBytes
            if (total <= 0L) null
            else StorageVolumeStat(
                label = label,
                path = displayPath,
                usedBytes = (total - avail).coerceAtLeast(0L),
                totalBytes = total,
            )
        }.getOrNull()

        val result = ArrayList<StorageVolumeStat>(4)
        val internal = statMount("内部存储", "/sdcard", "/storage/emulated/0")
            ?: statMount("内部存储", "/sdcard", "/data")
        if (internal != null) result.add(internal)

        // Only add /data separately if it sits on a distinct filesystem capacity from /sdcard
        val dataVol = statMount("Data 分区", "/data", "/data")
        if (dataVol != null && (internal == null || dataVol.totalBytes != internal.totalBytes)) {
            result.add(dataVol)
        }

        // Detect external SD card / USB OTG mounts under /storage/*
        runCatching {
            File("/storage").listFiles()?.forEach { f ->
                if (f.isDirectory && f.name != "emulated" && f.name != "self" && f.canRead()) {
                    statMount("外置存储 (${f.name})", f.absolutePath, f.absolutePath)?.let { ext ->
                        if (result.none { it.totalBytes == ext.totalBytes && it.usedBytes == ext.usedBytes }) {
                            result.add(ext)
                        }
                    }
                }
            }
        }

        statMount("系统根分区 /", "/", "/")?.let { rootVol ->
            if (result.none { it.totalBytes == rootVol.totalBytes && it.path == rootVol.path }) {
                result.add(rootVol)
            }
        }
        return result
    }

    fun shareFile(context: Context, rootPath: String): Result<Unit> = runCatching {
        val shareDir = File(context.cacheDir, "kac_share").apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - 30L * 60L * 1000L
        shareDir.listFiles()?.forEach { if (it.isFile && it.lastModified() < cutoff) it.delete() }

        val src = File(rootPath)
        val safeName = src.name.ifBlank { "file" }
        val staged = File(shareDir, safeName)
        if (src.isFile && src.canRead() && src.length() <= 128L * 1024L * 1024L) {
            src.copyTo(staged, overwrite = true)
        } else {
            val ok = KsuCli.SHELL.newJob()
                .add("cp -f ${q(rootPath)} ${q(staged.absolutePath)} && chmod 644 ${q(staged.absolutePath)}")
                .exec().isSuccess
            if (!ok || !staged.exists()) error("无法准备分享文件")
        }
        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", staged)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "*/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, safeName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun androidVersionLabel(sdk: Int): String = when (sdk) {
        36 -> "Android 16 (API 36)"
        35 -> "Android 15 (API 35)"
        34 -> "Android 14 (API 34)"
        33 -> "Android 13 (API 33)"
        32 -> "Android 12L (API 32)"
        31 -> "Android 12 (API 31)"
        30 -> "Android 11 (API 30)"
        29 -> "Android 10 (API 29)"
        28 -> "Android 9 (API 28)"
        27 -> "Android 8.1 (API 27)"
        26 -> "Android 8.0 (API 26)"
        else -> if (sdk > 0) "API $sdk" else "-"
    }
}
