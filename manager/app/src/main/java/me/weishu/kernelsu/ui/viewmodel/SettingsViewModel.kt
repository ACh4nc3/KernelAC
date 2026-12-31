package me.weishu.kernelsu.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.system.OsConstants
import android.widget.Toast
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.materialkolor.dynamiccolor.ColorSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.repository.SettingsRepository
import me.weishu.kernelsu.data.repository.SettingsRepositoryImpl
import me.weishu.kernelsu.ksuApp
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.screen.settings.SettingsUiState
import me.weishu.kernelsu.ui.theme.AnimeArtChannel
import me.weishu.kernelsu.ui.theme.ColorMode
import me.weishu.kernelsu.ui.theme.KacFontStore
import me.weishu.kernelsu.ui.theme.KacThemeConfigBackup
import me.weishu.kernelsu.ui.theme.KacThemePreset
import me.weishu.kernelsu.ui.theme.KacThemeStore
import me.weishu.kernelsu.ui.theme.KacUiSkin
import me.weishu.kernelsu.ui.theme.KacWallpaperStore
import me.weishu.kernelsu.ui.theme.PaletteStyle
import me.weishu.kernelsu.ui.util.KacAppIconManager
import me.weishu.kernelsu.ui.util.KacBackupManager
import me.weishu.kernelsu.ui.util.KacEnvGuard
import me.weishu.kernelsu.ui.util.KacLauncherIcon

class SettingsViewModel(
    private val repo: SettingsRepository = SettingsRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val checkUpdate = repo.checkUpdate
            val checkModuleUpdate = repo.checkModuleUpdate
            val themeMode = repo.themeMode
            val miuixMonet = repo.miuixMonet
            val keyColor = repo.keyColor
            val enablePredictiveBack = repo.enablePredictiveBack
            val enableSwipeDismiss = repo.enableSwipeDismiss
            val pagerInterceptionMode = repo.pagerInterceptionMode
            val enableBlur = repo.enableBlur
            val enableFloatingBottomBar = repo.enableFloatingBottomBar
            val enableNavigationBadge = repo.enableNavigationBadge
            val pageScale = repo.pageScale
            val moduleDescriptionMaxLines = repo.moduleDescriptionMaxLines
            val customBackgroundPath = repo.customBackgroundPath
            val customBackgroundUpdatedAt = repo.customBackgroundUpdatedAt
            val cardBackgroundAlphaPercent = repo.cardBackgroundAlphaPercent
            val customBackgroundBlurPercent = repo.customBackgroundBlurPercent
            val customBackgroundScrimPercent = repo.customBackgroundScrimPercent
            val homeBannerPath = repo.homeBannerPath
            val homeBannerUpdatedAt = repo.homeBannerUpdatedAt
            val customFontPath = repo.customFontPath
            val customFontUpdatedAt = repo.customFontUpdatedAt
            val launcherIconId = KacAppIconManager.getCurrentIcon(ksuApp).id
            val updateMirrorMode = repo.updateMirrorMode
            val enableWebDebugging = repo.enableWebDebugging
            val colorStyle = repo.colorStyle
            val colorSpec = repo.colorSpec
            val isLkmMode = repo.isLkmMode()

            // Async loading for natives/features
            val suCompatStatus = repo.getSuCompatStatus()
            val suCompatPersistValue = repo.getSuCompatPersistValue()
            val isSuEnabled = repo.isSuEnabled()

            // Forced features show the value in effect, the persisted one is ignored
            val suCompatMode = when {
                suCompatStatus == "forced" -> if (isSuEnabled) 0 else 2
                suCompatPersistValue == 0L -> 2
                !isSuEnabled -> 1
                else -> 0
            }

            val kernelUmountStatus = repo.getKernelUmountStatus()
            val isKernelUmountEnabled = repo.isKernelUmountEnabled()
            val selinuxHideStatus = repo.getSelinuxHideStatus()
            val isSelinuxHideEnabled = repo.isSelinuxHideEnabled()
            val sulogStatus = repo.getSulogStatus()
            val isSulogEnabled = if (sulogStatus == "forced") {
                repo.getSulogValue() == 1L
            } else {
                repo.getSulogPersistValue() == 1L
            }
            val adbRootStatus = repo.getAdbRootStatus()
            val isAdbRootEnabled = if (adbRootStatus == "forced") {
                repo.getAdbRootValue() == 1L
            } else {
                repo.getAdbRootPersistValue() == 1L
            }
            val shellSuAdbOnlyStatus = repo.getShellSuAdbOnlyStatus()
            val isShellSuAdbOnlyEnabled = if (shellSuAdbOnlyStatus == "forced") {
                repo.getShellSuAdbOnlyValue() == 1L
            } else {
                repo.getShellSuAdbOnlyPersistValue() == 1L
            }
            val isDefaultUmountModules = repo.isDefaultUmountModules()
            val uiMode = repo.uiMode
            val uiSkin = KacUiSkin.fromId(repo.uiSkin)
            val autoJailbreak = repo.autoJailbreak
            val useSoftReboot = repo.useSoftReboot
            val isLateLoadMode = Natives.isLateLoadMode
            val isKacEnvGuardEnabled = withContext(Dispatchers.IO) {
                runCatching { KacEnvGuard.isEnabled() }.getOrDefault(false)
            }

            _uiState.update {
                it.copy(
                    uiMode = uiMode,
                    uiSkin = uiSkin,
                    checkUpdate = checkUpdate,
                    checkModuleUpdate = checkModuleUpdate,
                    themeMode = themeMode,
                    miuixMonet = miuixMonet,
                    miuixPureBlack = repo.miuixPureBlack,
                    keyColor = keyColor,
                    enablePredictiveBack = enablePredictiveBack,
                    enableSwipeDismiss = enableSwipeDismiss,
                    pagerInterceptionMode = pagerInterceptionMode,
                    enableBlur = enableBlur,
                    enableFloatingBottomBar = enableFloatingBottomBar,
                    enableNavigationBadge = enableNavigationBadge,
                    pageScale = pageScale,
                    moduleDescriptionMaxLines = moduleDescriptionMaxLines,
                    customBackgroundPath = customBackgroundPath,
                    customBackgroundUpdatedAt = customBackgroundUpdatedAt,
                    cardBackgroundAlphaPercent = cardBackgroundAlphaPercent,
                    customBackgroundBlurPercent = customBackgroundBlurPercent,
                    customBackgroundScrimPercent = customBackgroundScrimPercent,
                    homeBannerPath = homeBannerPath,
                    homeBannerUpdatedAt = homeBannerUpdatedAt,
                    customFontPath = customFontPath,
                    customFontUpdatedAt = customFontUpdatedAt,
                    launcherIconId = launcherIconId,
                    updateMirrorMode = updateMirrorMode,
                    enableWebDebugging = enableWebDebugging,
                    colorStyle = colorStyle,
                    colorSpec = colorSpec,
                    suCompatStatus = suCompatStatus,
                    suCompatMode = suCompatMode,
                    isSuEnabled = isSuEnabled,
                    adbRootStatus = adbRootStatus,
                    isAdbRootEnabled = isAdbRootEnabled,
                    shellSuAdbOnlyStatus = shellSuAdbOnlyStatus,
                    isShellSuAdbOnlyEnabled = isShellSuAdbOnlyEnabled,
                    kernelUmountStatus = kernelUmountStatus,
                    isKernelUmountEnabled = isKernelUmountEnabled,
                    selinuxHideStatus = selinuxHideStatus,
                    isSelinuxHideEnabled = isSelinuxHideEnabled,
                    sulogStatus = sulogStatus,
                    isSulogEnabled = isSulogEnabled,
                    isDefaultUmountModules = isDefaultUmountModules,
                    isLkmMode = isLkmMode,
                    autoJailbreak = autoJailbreak,
                    useSoftReboot = useSoftReboot,
                    isLateLoadMode = isLateLoadMode,
                    isKacEnvGuardEnabled = isKacEnvGuardEnabled,
                )
            }
        }
    }

    fun setCheckUpdate(enabled: Boolean) {
        repo.checkUpdate = enabled
        _uiState.update { it.copy(checkUpdate = enabled) }
    }

    fun setUiMode(mode: String) {
        val oldMode = repo.uiMode
        val currentThemeMode = repo.themeMode

        val newThemeMode = when (oldMode) {
            "material" if mode == "miuix" -> {
                val colorMode = ColorMode.fromValue(currentThemeMode)
                val baseMode = if (colorMode == ColorMode.DARK_AMOLED) 2 else currentThemeMode
                if (repo.miuixMonet && !colorMode.isMonet) {
                    ColorMode.fromValue(baseMode).toMonetMode()
                } else if (!repo.miuixMonet && colorMode.isMonet) {
                    ColorMode.fromValue(baseMode).toNonMonetMode()
                } else baseMode
            }

            "miuix" if mode == "material" -> {
                val colorMode = ColorMode.fromValue(currentThemeMode)
                if (colorMode.isMonet) {
                    colorMode.toNonMonetMode()
                } else currentThemeMode
            }

            else -> currentThemeMode
        }

        repo.uiMode = mode
        repo.themeMode = newThemeMode
        _uiState.update { it.copy(uiMode = mode, themeMode = newThemeMode) }
    }

    fun setCheckModuleUpdate(enabled: Boolean) {
        repo.checkModuleUpdate = enabled
        _uiState.update { it.copy(checkModuleUpdate = enabled) }
    }

    fun setUpdateMirrorMode(mode: String) {
        repo.updateMirrorMode = mode
        _uiState.update { it.copy(updateMirrorMode = mode) }
    }

    fun setAnimeChannel(channel: AnimeArtChannel) {
        _uiState.update { it.copy(selectedAnimeChannel = channel) }
    }

    fun applyUiSkin(context: Context, skin: KacUiSkin) {
        val accentArgb = skin.accentColor.toArgb()
        val currentUiMode = repo.uiMode
        val modeVal = when {
            skin == KacUiSkin.NATIVE -> 0
            currentUiMode == UiMode.Material.value -> if (skin.prefersDark == true) ColorMode.DARK.value else ColorMode.LIGHT.value
            skin.prefersDark == true -> ColorMode.MONET_DARK.value
            else -> ColorMode.MONET_LIGHT.value
        }
        repo.uiSkin = skin.id
        repo.themeMode = modeVal
        repo.miuixMonet = skin.isAcg
        repo.miuixPureBlack = false
        repo.keyColor = if (skin.isAcg) accentArgb else 0
        repo.colorStyle = if (skin.isAcg) PaletteStyle.Expressive.name else PaletteStyle.TonalSpot.name
        repo.cardBackgroundAlphaPercent = skin.defaultCardAlphaPercent
        if (!skin.isAcg) {
            repo.customBackgroundBlurPercent = 20
        } else {
            repo.customBackgroundBlurPercent = 0
            repo.customBackgroundScrimPercent = if (skin.prefersDark == true) 30 else 8
        }
        _uiState.update {
            it.copy(
                uiSkin = skin,
                selectedAnimeChannel = skin.defaultChannel,
                themeMode = modeVal,
                miuixMonet = skin.isAcg,
                miuixPureBlack = false,
                keyColor = if (skin.isAcg) accentArgb else 0,
                colorStyle = if (skin.isAcg) PaletteStyle.Expressive.name else PaletteStyle.TonalSpot.name,
                cardBackgroundAlphaPercent = skin.defaultCardAlphaPercent,
                customBackgroundBlurPercent = if (skin.isAcg) 0 else 20,
                customBackgroundScrimPercent = if (skin.isAcg) (if (skin.prefersDark == true) 30 else 8) else it.customBackgroundScrimPercent,
            )
        }
        // If user activates an ACG skin and has no wallpaper yet, fetch a real HD anime illustration automatically
        if (skin.isAcg && repo.customBackgroundPath.isEmpty() && !_uiState.value.isFetchingAnimeArt) {
            fetchAnimeWallpaper(context, keepSkinColor = true)
        }
    }

    fun fetchAnimeWallpaper(context: Context, keepSkinColor: Boolean = false) {
        if (_uiState.value.isFetchingAnimeArt) return
        val channel = _uiState.value.selectedAnimeChannel
        val currentSkin = _uiState.value.uiSkin
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingAnimeArt = true) }
            val res = withContext(Dispatchers.IO) {
                KacThemeStore.fetchAnimeArtwork(context, channel, asHomeBanner = false)
            }
            res.fold(
                onSuccess = { art ->
                    val ts = System.currentTimeMillis()
                    val activeSkin = if (currentSkin.isAcg) currentSkin else KacUiSkin.SAKURA_GLASS
                    val currentUiMode = repo.uiMode
                    val dark = if (keepSkinColor && activeSkin.prefersDark != null) activeSkin.prefersDark else !art.isLightBackdrop
                    val modeVal = if (currentUiMode == UiMode.Material.value) {
                        if (dark) ColorMode.DARK.value else ColorMode.LIGHT.value
                    } else {
                        if (dark) ColorMode.MONET_DARK.value else ColorMode.MONET_LIGHT.value
                    }
                    val chosenKey = if (keepSkinColor) activeSkin.accentColor.toArgb() else art.dominantAccentColor
                    repo.uiSkin = activeSkin.id
                    repo.miuixMonet = true
                    repo.miuixPureBlack = false
                    repo.themeMode = modeVal
                    repo.keyColor = chosenKey
                    repo.colorStyle = PaletteStyle.Expressive.name
                    repo.customBackgroundPath = art.filePath
                    repo.customBackgroundUpdatedAt = ts
                    repo.customBackgroundBlurPercent = 0
                    repo.customBackgroundScrimPercent = if (dark) 30 else 8
                    repo.cardBackgroundAlphaPercent = activeSkin.defaultCardAlphaPercent
                    _uiState.update {
                        it.copy(
                            uiSkin = activeSkin,
                            isFetchingAnimeArt = false,
                            miuixMonet = true,
                            miuixPureBlack = false,
                            themeMode = modeVal,
                            keyColor = chosenKey,
                            colorStyle = PaletteStyle.Expressive.name,
                            customBackgroundPath = art.filePath,
                            customBackgroundUpdatedAt = ts,
                            customBackgroundBlurPercent = 0,
                            customBackgroundScrimPercent = if (dark) 30 else 8,
                            cardBackgroundAlphaPercent = activeSkin.defaultCardAlphaPercent,
                        )
                    }
                    Toast.makeText(context, "已切换随机插画", Toast.LENGTH_SHORT).show()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isFetchingAnimeArt = false) }
                    Toast.makeText(context, e.message ?: "获取插画失败", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    fun fetchAnimeHomeBanner(context: Context) {
        if (_uiState.value.isFetchingAnimeArt) return
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingAnimeArt = true) }
            val res = withContext(Dispatchers.IO) {
                KacThemeStore.fetchAnimeArtwork(context, AnimeArtChannel.ANIME_WIDE, asHomeBanner = true)
            }
            res.fold(
                onSuccess = { art ->
                    val ts = System.currentTimeMillis()
                    repo.homeBannerPath = art.filePath
                    repo.homeBannerUpdatedAt = ts
                    _uiState.update {
                        it.copy(
                            isFetchingAnimeArt = false,
                            homeBannerPath = art.filePath,
                            homeBannerUpdatedAt = ts,
                        )
                    }
                    Toast.makeText(context, "已更新首页二次元头图", Toast.LENGTH_SHORT).show()
                },
                onFailure = { e ->
                    _uiState.update { it.copy(isFetchingAnimeArt = false) }
                    Toast.makeText(context, e.message ?: "获取头图失败", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    fun pickLocalHomeBanner(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = KacThemeStore.saveHomeBannerFromUri(context, uri)
            if (saved != null) {
                val ts = System.currentTimeMillis()
                repo.homeBannerPath = saved
                repo.homeBannerUpdatedAt = ts
                _uiState.update { it.copy(homeBannerPath = saved, homeBannerUpdatedAt = ts) }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "已设置首页头图", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun clearHomeBanner(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            KacThemeStore.clearHomeBanner(context)
            val ts = System.currentTimeMillis()
            repo.homeBannerPath = ""
            repo.homeBannerUpdatedAt = ts
            _uiState.update { it.copy(homeBannerPath = "", homeBannerUpdatedAt = ts) }
        }
    }

    fun pickCustomFont(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val saved = KacFontStore.saveFromUri(context, uri)
            if (saved != null) {
                val ts = System.currentTimeMillis()
                repo.customFontPath = saved
                repo.customFontUpdatedAt = ts
                _uiState.update { it.copy(customFontPath = saved, customFontUpdatedAt = ts) }
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "字体已应用", Toast.LENGTH_SHORT).show()
                }
            } else {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "无效字体文件", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun clearCustomFont(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            KacFontStore.clear(context)
            val ts = System.currentTimeMillis()
            repo.customFontPath = ""
            repo.customFontUpdatedAt = ts
            _uiState.update { it.copy(customFontPath = "", customFontUpdatedAt = ts) }
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "已恢复系统字体", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun setLauncherIcon(context: Context, icon: KacLauncherIcon) {
        val ok = KacAppIconManager.applyIcon(context, icon)
        if (ok) {
            repo.launcherIconId = icon.id
            _uiState.update { it.copy(launcherIconId = icon.id) }
            Toast.makeText(context, "桌面图标已切换", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportFullBackup(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = KacBackupManager.exportToUri(context, uri)
            withContext(Dispatchers.Main) {
                val msg = res.fold(
                    onSuccess = { s -> "备份成功：护盾 ${s.shieldedCount} 项 · 模块快照 ${s.moduleSnapshotCount} 项" },
                    onFailure = { e -> "备份失败：${e.message ?: "未知错误"}" }
                )
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun importFullBackup(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = KacBackupManager.importFromUri(context, uri)
            withContext(Dispatchers.Main) {
                val msg = res.fold(
                    onSuccess = { s -> "还原成功：护盾 ${s.shieldedCount} 项" },
                    onFailure = { e -> "还原失败：${e.message ?: "格式无效"}" }
                )
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
            refresh()
        }
    }

    fun setThemeMode(mode: Int) {
        val currentUiMode = repo.uiMode
        val effectiveMode = if (currentUiMode == "miuix" && _uiState.value.miuixMonet) {
            mode + 3
        } else {
            mode
        }
        repo.themeMode = effectiveMode
        _uiState.update { it.copy(themeMode = effectiveMode) }
    }

    fun setColorMode(mode: ColorMode) {
        repo.themeMode = mode.value
        _uiState.update { it.copy(themeMode = mode.value) }
    }

    fun setMiuixPureBlack(enabled: Boolean) {
        repo.miuixPureBlack = enabled
        _uiState.update { it.copy(miuixPureBlack = enabled) }
    }

    fun setMiuixMonet(enabled: Boolean) {
        val currentThemeMode = repo.themeMode
        val colorMode = ColorMode.fromValue(currentThemeMode)
        val newThemeMode = if (enabled) {
            if (!colorMode.isMonet) colorMode.toMonetMode() else currentThemeMode
        } else {
            if (colorMode.isMonet) colorMode.toNonMonetMode() else currentThemeMode
        }
        repo.miuixMonet = enabled
        repo.themeMode = newThemeMode
        _uiState.update { it.copy(miuixMonet = enabled, themeMode = newThemeMode) }
    }

    fun setKeyColor(color: Int) {
        repo.keyColor = color
        _uiState.update { it.copy(keyColor = color) }
    }

    fun setColorStyle(style: String) {
        repo.colorStyle = style
        _uiState.update { it.copy(colorStyle = style) }
    }

    fun setColorSpec(spec: String) {
        repo.colorSpec = spec
        _uiState.update { it.copy(colorSpec = spec) }
    }

    fun setEnablePredictiveBack(enabled: Boolean) {
        repo.enablePredictiveBack = enabled
        _uiState.update { it.copy(enablePredictiveBack = enabled) }
    }

    fun setEnableSwipeDismiss(enabled: Boolean) {
        repo.enableSwipeDismiss = enabled
        _uiState.update { it.copy(enableSwipeDismiss = enabled) }
    }

    fun setPagerInterceptionMode(mode: Int) {
        repo.pagerInterceptionMode = mode
        val savedMode = repo.pagerInterceptionMode
        _uiState.update { it.copy(pagerInterceptionMode = savedMode) }
    }

    fun setEnableBlur(enabled: Boolean) {
        repo.enableBlur = enabled
        _uiState.update { it.copy(enableBlur = enabled) }
    }

    fun setEnableFloatingBottomBar(enabled: Boolean) {
        repo.enableFloatingBottomBar = enabled
        _uiState.update { it.copy(enableFloatingBottomBar = enabled) }
    }

    fun setEnableNavigationBadge(enabled: Boolean) {
        repo.enableNavigationBadge = enabled
        _uiState.update { it.copy(enableNavigationBadge = enabled) }
    }

    fun setPageScale(scale: Float) {
        repo.pageScale = scale
        _uiState.update { it.copy(pageScale = scale) }
    }

    fun setModuleDescriptionMaxLines(lines: Int) {
        repo.moduleDescriptionMaxLines = lines
        _uiState.update { it.copy(moduleDescriptionMaxLines = lines) }
    }

    fun applyThemePreset(preset: KacThemePreset) {
        val currentUiMode = repo.uiMode
        val effectiveMode = if (currentUiMode == UiMode.Material.value) {
            if (preset.colorMode == ColorMode.DARK_AMOLED) ColorMode.DARK_AMOLED.value
            else if (preset.colorMode.isMonet) preset.colorMode.toNonMonetMode()
            else preset.colorMode.value
        } else {
            if (preset.miuixMonet && !preset.colorMode.isMonet) preset.colorMode.toMonetMode()
            else if (!preset.miuixMonet && preset.colorMode.isMonet) preset.colorMode.toNonMonetMode()
            else if (preset.colorMode == ColorMode.DARK_AMOLED) ColorMode.MONET_DARK.value
            else preset.colorMode.value
        }
        repo.miuixMonet = preset.miuixMonet
        repo.miuixPureBlack = preset.miuixPureBlack
        repo.themeMode = effectiveMode
        repo.keyColor = preset.keyColor
        repo.colorStyle = preset.paletteStyle.name
        _uiState.update {
            it.copy(
                miuixMonet = preset.miuixMonet,
                miuixPureBlack = preset.miuixPureBlack,
                themeMode = effectiveMode,
                keyColor = preset.keyColor,
                colorStyle = preset.paletteStyle.name,
            )
        }
    }

    fun pickCustomBackground(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = KacWallpaperStore.saveFromUri(context, uri)
            if (savedPath != null) {
                val ts = System.currentTimeMillis()
                repo.customBackgroundPath = savedPath
                repo.customBackgroundUpdatedAt = ts
                _uiState.update {
                    it.copy(
                        customBackgroundPath = savedPath,
                        customBackgroundUpdatedAt = ts,
                    )
                }
            } else {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, R.string.kac_wallpaper_save_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun clearCustomBackground(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            KacWallpaperStore.clear(context)
            repo.customBackgroundPath = ""
            repo.customBackgroundUpdatedAt = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    customBackgroundPath = "",
                    customBackgroundUpdatedAt = repo.customBackgroundUpdatedAt,
                )
            }
        }
    }

    fun setCardBackgroundAlphaPercent(percent: Int) {
        val clamped = percent.coerceIn(20, 100)
        repo.cardBackgroundAlphaPercent = clamped
        _uiState.update { it.copy(cardBackgroundAlphaPercent = clamped) }
    }

    fun setCustomBackgroundBlurPercent(percent: Int) {
        val clamped = percent.coerceIn(0, 100)
        repo.customBackgroundBlurPercent = clamped
        _uiState.update { it.copy(customBackgroundBlurPercent = clamped) }
    }

    fun setCustomBackgroundScrimPercent(percent: Int) {
        val clamped = percent.coerceIn(-60, 80)
        repo.customBackgroundScrimPercent = clamped
        _uiState.update { it.copy(customBackgroundScrimPercent = clamped) }
    }

    fun resetThemeToDefault(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            KacWallpaperStore.clear(context)
            KacThemeStore.clearHomeBanner(context)
            repo.uiSkin = KacUiSkin.NATIVE.id
            repo.themeMode = 0
            repo.miuixMonet = false
            repo.miuixPureBlack = true
            repo.keyColor = 0
            repo.colorStyle = PaletteStyle.TonalSpot.name
            repo.colorSpec = ColorSpec.SpecVersion.SPEC_2025.name
            repo.customBackgroundPath = ""
            repo.customBackgroundUpdatedAt = System.currentTimeMillis()
            repo.homeBannerPath = ""
            repo.homeBannerUpdatedAt = repo.customBackgroundUpdatedAt
            repo.cardBackgroundAlphaPercent = 78
            repo.customBackgroundBlurPercent = 20
            repo.customBackgroundScrimPercent = 30
            _uiState.update {
                it.copy(
                    uiSkin = KacUiSkin.NATIVE,
                    themeMode = 0,
                    miuixMonet = false,
                    miuixPureBlack = true,
                    keyColor = 0,
                    colorStyle = PaletteStyle.TonalSpot.name,
                    colorSpec = ColorSpec.SpecVersion.SPEC_2025.name,
                    customBackgroundPath = "",
                    customBackgroundUpdatedAt = repo.customBackgroundUpdatedAt,
                    homeBannerPath = "",
                    homeBannerUpdatedAt = repo.customBackgroundUpdatedAt,
                    cardBackgroundAlphaPercent = 78,
                    customBackgroundBlurPercent = 20,
                    customBackgroundScrimPercent = 30,
                )
            }
            withContext(Dispatchers.Main) {
                Toast.makeText(context, R.string.kac_theme_reset_done, Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun exportThemeConfig(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val backup = KacThemeConfigBackup(
                uiMode = repo.uiMode,
                themeMode = repo.themeMode,
                miuixMonet = repo.miuixMonet,
                miuixPureBlack = repo.miuixPureBlack,
                keyColor = repo.keyColor,
                colorStyle = repo.colorStyle,
                colorSpec = repo.colorSpec,
                enableBlur = repo.enableBlur,
                enableFloatingBottomBar = repo.enableFloatingBottomBar,
                cardBackgroundAlphaPercent = repo.cardBackgroundAlphaPercent,
                customBackgroundBlurPercent = repo.customBackgroundBlurPercent,
                customBackgroundScrimPercent = repo.customBackgroundScrimPercent,
            )
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(backup.toJsonString().toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    context,
                    if (ok) R.string.kac_theme_export_success else R.string.kac_theme_export_failed,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    fun importThemeConfig(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = KacThemeStore.importThemePackage(context, uri)
            res.fold(
                onSuccess = { imported ->
                    val backup = imported.config
                    val wallPath = imported.wallpaperPath
                    val ts = System.currentTimeMillis()
                    if (backup != null) {
                        val safeUiMode = if (backup.uiMode == UiMode.Material.value) UiMode.Material.value else UiMode.Miuix.value
                        repo.uiMode = safeUiMode
                        repo.themeMode = backup.themeMode
                        repo.miuixMonet = backup.miuixMonet
                        repo.miuixPureBlack = backup.miuixPureBlack
                        repo.keyColor = if (backup.keyColor != 0) backup.keyColor else (imported.extractedAccentColor ?: 0)
                        repo.colorStyle = backup.colorStyle
                        repo.colorSpec = backup.colorSpec
                        repo.enableBlur = backup.enableBlur
                        repo.enableFloatingBottomBar = backup.enableFloatingBottomBar
                        repo.cardBackgroundAlphaPercent = backup.cardBackgroundAlphaPercent
                        repo.customBackgroundBlurPercent = if (wallPath != null) 0 else backup.customBackgroundBlurPercent
                        repo.customBackgroundScrimPercent = backup.customBackgroundScrimPercent
                    } else if (imported.extractedAccentColor != null) {
                        repo.miuixMonet = true
                        repo.keyColor = imported.extractedAccentColor
                        repo.customBackgroundBlurPercent = 0
                        repo.cardBackgroundAlphaPercent = 72
                    }
                    if (!wallPath.isNullOrEmpty()) {
                        repo.customBackgroundPath = wallPath
                        repo.customBackgroundUpdatedAt = ts
                    }
                    refresh()
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, R.string.kac_theme_import_success, Toast.LENGTH_SHORT).show()
                    }
                },
                onFailure = {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, R.string.kac_theme_import_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }

    fun setEnableWebDebugging(enabled: Boolean) {
        repo.enableWebDebugging = enabled
        _uiState.update { it.copy(enableWebDebugging = enabled) }
    }

    fun setSuCompatMode(mode: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            when (mode) {
                0 -> if (repo.setSuEnabled(true)) {
                    repo.execKsudFeatureSave()
                    repo.setSuCompatModePref(0)
                    _uiState.update { it.copy(suCompatMode = 0, isSuEnabled = true) }
                }

                1 -> if (repo.setSuEnabled(true)) {
                    repo.execKsudFeatureSave()
                    if (repo.setSuEnabled(false)) {
                        // "Disable until reboot" implies it should be enabled on next boot.
                        // We set the preference to 0 (Enabled) to match the persistent state.
                        repo.setSuCompatModePref(0)
                        _uiState.update { it.copy(suCompatMode = 1, isSuEnabled = false) }
                    }
                }

                2 -> if (repo.setSuEnabled(false)) {
                    repo.execKsudFeatureSave()
                    repo.setSuCompatModePref(2)
                    _uiState.update { it.copy(suCompatMode = 2, isSuEnabled = false) }
                }
            }
        }
    }

    fun setKernelUmountEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setKernelUmountEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isKernelUmountEnabled = enabled) }
            }
        }
    }

    fun setSelinuxHideEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val status = repo.setSelinuxHideEnabled(enabled)
            repo.execKsudFeatureSave()
            _uiState.update { it.copy(isSelinuxHideEnabled = enabled) }
            when (status) {
                0 -> {}
                -OsConstants.EAGAIN -> {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(ksuApp, R.string.settings_selinux_hide_reboot_required,
                            Toast.LENGTH_LONG).show()
                    }
                }
                else -> {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(ksuApp, ksuApp.getString(R.string.settings_selinux_hide_failed, status),
                            Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    fun setAutoJailbreak(enabled: Boolean) {
        repo.autoJailbreak = enabled
        _uiState.update { it.copy(autoJailbreak = enabled) }
    }

    fun setUseSoftReboot(enabled: Boolean) {
        repo.useSoftReboot = enabled
        _uiState.update { it.copy(useSoftReboot = enabled) }
    }

    fun setSulogEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setSulogEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isSulogEnabled = enabled) }
            }
        }
    }

    fun setShellSuAdbOnlyEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setShellSuAdbOnlyEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isShellSuAdbOnlyEnabled = enabled) }
            }
        }
    }

    fun setAdbRootEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setAdbRootEnabled(enabled)) {
                repo.execKsudFeatureSave()
                _uiState.update { it.copy(isAdbRootEnabled = enabled) }
            }
        }
    }

    fun setDefaultUmountModules(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            if (repo.setDefaultUmountModules(enabled)) {
                _uiState.update { it.copy(isDefaultUmountModules = enabled) }
            }
        }
    }

    fun setKacEnvGuardEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = if (enabled) KacEnvGuard.enable() else KacEnvGuard.disable()
            if (ok) {
                _uiState.update { it.copy(isKacEnvGuardEnabled = enabled) }
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        ksuApp,
                        if (enabled) R.string.settings_kac_env_guard_enabled else R.string.settings_kac_env_guard_disabled,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}
