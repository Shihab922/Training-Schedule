package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppTheme
import com.example.ui.theme.IbmPlexMono

private val plateIncrements = listOf(
    2.5 to "+2.5",
    5.0 to "+5",
    10.0 to "+10",
    20.0 to "+20",
    0.0 to "CLR"
)

@Composable
fun PlatePickerBar(
    onPlateClick: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AppTheme.tokens
    Surface(
        color = tokens.surface2,
        shape = CircleShape,
        border = BorderStroke(1.dp, tokens.accent),
        shadowElevation = 8.dp,
        modifier = modifier.testTag("plate_picker_bar")
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            plateIncrements.forEach { (inc, label) ->
                val isClear = inc == 0.0
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(tokens.surface)
                        .clickable { onPlateClick(inc) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("plate_${label.replace("+", "plus_").lowercase()}")
                ) {
                    Text(
                        text = label,
                        fontFamily = IbmPlexMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (isClear) tokens.danger else tokens.fg
                    )
                }
            }
        }
    }
}
