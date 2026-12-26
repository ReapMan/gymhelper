package com.example.gymtracker.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import com.example.gymtracker.ui.theme.*

@Composable
internal fun WeightSteps(steps: List<Float>, change: (Float) -> Unit) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = Space.inset)) {
        val columns = when {
            maxWidth >= GymSize.quickRow * scale -> 6
            maxWidth >= GymSize.primary * 3 * scale -> 3
            else -> 2
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space.tight)) {
            steps.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(Space.tight)) {
                    row.forEach { step ->
                        val label = step.toString().removeSuffix(".0")
                        val positive = step > 0
                        Surface(onClick = { change(step) },
                            modifier = Modifier.weight(1f).heightIn(min = GymSize.touch),
                            shape = Corners.control,
                            color = if (positive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                                Text(if (positive) "+$label" else label, style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold, color = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}
