package me.weishu.kernelsu.ui.viewmodel

import androidx.compose.runtime.Immutable
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.theme.AppSettings

@Immutable
data class MainActivityUiState(
    val appSettings: AppSettings,
    val pageScale: Float,
    val enableBlur: Boolean,
    val enableFloatingBottomBar: Boolean,
    val enableNavigationBadge: Boolean,
    val enableSwipeDismiss: Boolean,
    val pagerInterceptionMode: Int,
    val moduleDescriptionMaxLines: Int = 4,
    val customBackgroundPath: String = "",
    val customBackgroundUpdatedAt: Long = 0L,
    val cardBackgroundAlphaPercent: Int = 78,
    val customBackgroundBlurPercent: Int = 20,
    val customBackgroundScrimPercent: Int = 30,
    val uiMode: UiMode,
)
