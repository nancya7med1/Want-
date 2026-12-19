package com.example.ui.i18n

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

@Composable
fun ProvideAppLocale(
    languageCode: String,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val safeCode = if (languageCode == "en") "en" else "ar"

    val localizedContext = remember(baseContext, safeCode) {
        val locale = Locale.forLanguageTag(safeCode)
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        baseContext.createConfigurationContext(config)
    }

    val layoutDirection = if (safeCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalLayoutDirection provides layoutDirection
    ) {
        content()
    }
}

fun formatTimeShort(timestampMs: Long): String {
    val sdf = java.text.SimpleDateFormat("HH:mm:ss", Locale.US)
    return sdf.format(java.util.Date(timestampMs))
}

fun formatDateTimeShort(timestampMs: Long): String {
    val sdf = java.text.SimpleDateFormat("MM/dd HH:mm", Locale.US)
    return sdf.format(java.util.Date(timestampMs))
}

fun formatDeltaSec(postTs: Long, viewTs: Long, isArabic: Boolean): String {
    val diffSec = ((viewTs - postTs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> if (isArabic) "+${diffSec}ث" else "+${diffSec}s"
        diffSec < 3600 -> if (isArabic) "+${diffSec / 60}د ${diffSec % 60}ث" else "+${diffSec / 60}m ${diffSec % 60}s"
        else -> if (isArabic) "+${diffSec / 3600}س ${(diffSec % 3600) / 60}د" else "+${diffSec / 3600}h ${(diffSec % 3600) / 60}m"
    }
}
