package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

enum class WindowClass {
    COMPACT,
    MEDIUM,
    EXPANDED;

    val isTablet: Boolean get() = this != COMPACT
    val isExpanded: Boolean get() = this == EXPANDED
}

fun windowClassForWidth(width: Dp): WindowClass = when {
    width >= 840.dp -> WindowClass.EXPANDED
    width >= 600.dp -> WindowClass.MEDIUM
    else -> WindowClass.COMPACT
}

fun horizontalPaddingFor(windowClass: WindowClass): Dp = when (windowClass) {
    WindowClass.EXPANDED -> 24.dp
    WindowClass.MEDIUM -> 20.dp
    WindowClass.COMPACT -> 16.dp
}

@Composable
fun ResponsiveScreenBox(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = 1440.dp,
    content: @Composable BoxScope.(WindowClass, Dp) -> Unit,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val windowClass = windowClassForWidth(maxWidth)
        val availableWidth = maxWidth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
        ) {
            content(windowClass, availableWidth)
        }
    }
}

@Composable
fun ResponsiveDialog(
    onDismissRequest: () -> Unit,
    maxWidth: Dp = 540.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = containerColor,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = maxWidth),
            ) {
                content()
            }
        }
    }
}
