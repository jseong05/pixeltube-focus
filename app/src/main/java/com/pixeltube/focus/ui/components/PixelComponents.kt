package com.pixeltube.focus.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 × Pixel container with a crisp 2dp border and solid offset shadow.
 */
@Composable
fun PixelCard(
    modifier: Modifier = Modifier,
    shadowOffset: Dp = 4.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)) {
        // Hard pixel offset shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(
                    color = borderColor.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium
                )
        )
        Surface(
            modifier = Modifier
                .let { base ->
                    if (onClick != null) base.clickable(onClick = onClick) else base
                },
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            border = BorderStroke(2.dp, borderColor)
        ) {
            Box(content = content)
        }
    }
}

@Composable
fun PixelBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = contentColor,
        modifier = modifier
            .background(containerColor, MaterialTheme.shapes.small)
            .border(1.dp, contentColor.copy(alpha = 0.4f), MaterialTheme.shapes.small)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
