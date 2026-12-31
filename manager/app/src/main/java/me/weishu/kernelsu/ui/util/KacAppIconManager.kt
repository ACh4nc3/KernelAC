package me.weishu.kernelsu.ui.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import me.weishu.kernelsu.R

enum class KacLauncherIcon(
    val id: String,
    val componentClass: String,
    @StringRes val labelRes: Int,
    @DrawableRes val previewIconRes: Int,
) {
    DEFAULT(
        id = "default",
        componentClass = "me.weishu.kernelsu.ui.MainActivity",
        labelRes = R.string.kac_icon_default,
        previewIconRes = R.drawable.ic_launcher_foreground,
    ),
    STEALTH_SHIELD(
        id = "stealth_shield",
        componentClass = "me.weishu.kernelsu.ui.LauncherAliasShield",
        labelRes = R.string.kac_icon_shield,
        previewIconRes = R.drawable.ic_kac_alias_shield,
    ),
    DISGUISE_TOOLS(
        id = "disguise_tools",
        componentClass = "me.weishu.kernelsu.ui.LauncherAliasTools",
        labelRes = R.string.kac_icon_tools,
        previewIconRes = R.drawable.ic_kac_alias_tools,
    ),
    DISGUISE_CALC(
        id = "disguise_calc",
        componentClass = "me.weishu.kernelsu.ui.LauncherAliasCalc",
        labelRes = R.string.kac_icon_calc,
        previewIconRes = R.drawable.ic_kac_alias_calc,
    );

    companion object {
        fun fromId(id: String?): KacLauncherIcon =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

object KacAppIconManager {

    fun getCurrentIcon(context: Context): KacLauncherIcon {
        val pm = context.packageManager
        for (icon in KacLauncherIcon.entries) {
            if (icon == KacLauncherIcon.DEFAULT) continue
            val state = pm.getComponentEnabledSetting(ComponentName(context.packageName, icon.componentClass))
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return icon
            }
        }
        return KacLauncherIcon.DEFAULT
    }

    fun applyIcon(context: Context, target: KacLauncherIcon): Boolean = runCatching {
        val pm = context.packageManager
        // Enable target FIRST so launcher never loses the app entry during switch
        pm.setComponentEnabledSetting(
            ComponentName(context.packageName, target.componentClass),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
        for (icon in KacLauncherIcon.entries) {
            if (icon == target) continue
            val desired = if (icon == KacLauncherIcon.DEFAULT) {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, icon.componentClass),
                desired,
                PackageManager.DONT_KILL_APP,
            )
        }
        true
    }.getOrDefault(false)
}
