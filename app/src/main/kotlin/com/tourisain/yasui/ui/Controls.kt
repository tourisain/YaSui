package com.tourisain.yasui.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.tourisain.yasui.data.ArchiveFormat
import com.tourisain.yasui.data.CompressionLevel

@Composable
fun SectionLabel(text: String) {
    BasicText(
        text = text,
        style = EyebrowStyle
    )
}

@Composable
fun FormatGrid(
    backdrop: Backdrop,
    selected: ArchiveFormat,
    onSelect: (ArchiveFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ArchiveFormat.entries.chunked(3).forEach { rowFormats ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowFormats.forEach { format ->
                    GlassChoice(
                        backdrop = backdrop,
                        label = format.label,
                        selected = format == selected,
                        onClick = { onSelect(format) },
                        modifier = Modifier.weight(1f),
                        height = 40.dp
                    )
                }
                repeat(3 - rowFormats.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun CompressionGrid(
    backdrop: Backdrop,
    selected: CompressionLevel,
    onSelect: (CompressionLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompressionLevel.entries.forEach { level ->
            GlassChoice(
                backdrop = backdrop,
                label = level.label.uppercase(),
                selected = level == selected,
                onClick = { onSelect(level) },
                modifier = Modifier.weight(1f),
                height = 40.dp
            )
        }
    }
}
