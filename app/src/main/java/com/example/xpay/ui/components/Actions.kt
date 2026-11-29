package com.example.xpay.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

@Immutable
data class Action(
    val title: String,
    @DrawableRes val iconId: Int,
    val actionDetails: String? = null
)
