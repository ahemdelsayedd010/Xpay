package com.example.xpay.navigation

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

@Immutable
data class BottomMenuContent(
    val title: String,
    @DrawableRes val iconId: Int,
    @DrawableRes val selectedIconId: Int = iconId,
    val route: String = title
)
