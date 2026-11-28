package com.tubezero.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

// The Roku app's YouTube TV palette: near-black surfaces, white focus, muted secondary text.
object TzColors {
    val Background = Color(0xFF0F0F0F)
    val Surface = Color(0xFF212121)
    val Focus = Color(0xFFFFFFFF)
    val TextPrimary = Color(0xFFF1F1F1)
    val TextSecondary = Color(0xFFAAAAAA)
    val Live = Color(0xFFCC0000)
}

@Composable
fun TubeZeroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = TzColors.Background,
            surface = TzColors.Surface,
            onSurface = TzColors.TextPrimary,
            onBackground = TzColors.TextPrimary,
            primary = TzColors.Focus,
            onPrimary = Color.Black,
            border = TzColors.Focus,
        ),
        content = content,
    )
}
