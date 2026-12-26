package com.example.gymtracker.ui.components
import com.example.gymtracker.ui.theme.GymText
import com.example.gymtracker.ui.theme.Corners
import com.example.gymtracker.ui.theme.Space
import com.example.gymtracker.ui.theme.GymSize

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.data.model.WorkoutSet
import com.example.gymtracker.ui.i18n.LocalAppStrings
import com.example.gymtracker.ui.theme.EasyTagColor
import com.example.gymtracker.ui.theme.FailureTagColor
import com.example.gymtracker.ui.theme.SurfaceVariantDark
import com.example.gymtracker.ui.theme.TagColor

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetRow(
    set: WorkoutSet,
    variationName: String?,
    onDelete: () -> Unit,
    onEdit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val shape = Corners.control
    val colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark)

    if (onEdit != null) {
        Card(
            onClick = onEdit,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colors
        ) {
            SetRowContent(set = set, variationName = variationName, onDelete = onDelete, strings = strings)
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            colors = colors
        ) {
            SetRowContent(set = set, variationName = variationName, onDelete = onDelete, strings = strings)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetRowContent(
    set: WorkoutSet,
    variationName: String?,
    onDelete: () -> Unit,
    strings: com.example.gymtracker.ui.i18n.AppStrings
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Space.page, end = Space.tight, top = Space.small, bottom = Space.small)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Номер подхода в кружке
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${set.setNumber}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = GymText.label
                )
            }

            Spacer(modifier = Modifier.width(Space.inset))

            // Вес и повторения
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Space.small)
                ) {
                    Text(
                        text = "${if (set.weightKg % 1 == 0f) set.weightKg.toInt() else set.weightKg} ${strings.kgUnit}",
                        fontSize = GymText.heading,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "×",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${set.reps} ${strings.repsUnit}",
                        fontSize = GymText.heading,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Название фишки, если есть
                if (!variationName.isNullOrBlank()) {
                    Text(
                        text = variationName,
                        fontSize = GymText.caption,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(GymSize.touch)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = strings.deleteBtn,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Статус интенсивности и теги
        val tagsList = set.tags.split(", ").map { it.trim() }.filter { it.isNotEmpty() }
        if (set.intensityStatus.isNotBlank() || tagsList.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = Space.tight, end = Space.inset),
                horizontalArrangement = Arrangement.spacedBy(Space.tight),
                verticalArrangement = Arrangement.spacedBy(Space.tight)
            ) {
                if (set.intensityStatus.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when (set.intensityStatus.lowercase()) {
                            "отказ", "відмова", "ჩავარდნა" -> FailureTagColor.copy(alpha = 0.2f)
                            "разминка", "розминка", "გახურება" -> TagColor.copy(alpha = 0.2f)
                            "дропсет", "дроп", "დროპსეტი" -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        }
                    ) {
                        Text(
                            text = set.intensityStatus,
                            modifier = Modifier.padding(horizontal = Space.tight, vertical = Space.fine),
                            fontSize = GymText.caption,
                            fontWeight = FontWeight.Bold,
                            color = when (set.intensityStatus.lowercase()) {
                                "отказ", "відмова", "ჩავარდნა" -> FailureTagColor
                                "разминка", "розминка", "გახურება" -> TagColor
                                "дропсет", "дроп", "დროპსეტი" -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }

                tagsList.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = when (tag.lowercase()) {
                            "отказ", "відмова", "ჩავარდნა" -> FailureTagColor.copy(alpha = 0.15f)
                            "легко", "მარტივი" -> EasyTagColor.copy(alpha = 0.15f)
                            else -> TagColor.copy(alpha = 0.15f)
                        }
                    ) {
                        Text(
                            text = tag,
                            modifier = Modifier.padding(horizontal = Space.tight, vertical = Space.fine),
                            fontSize = GymText.caption,
                            color = when (tag.lowercase()) {
                                "отказ", "відмова", "ჩავარდნა" -> FailureTagColor
                                "легко", "მარტივი" -> EasyTagColor
                                else -> TagColor
                            }
                        )
                    }
                }
            }
        }

        // Заметка к сету
        if (set.notes.isNotBlank()) {
            Text(
                text = set.notes,
                fontSize = GymText.caption,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Space.tight, end = Space.inset)
            )
        }
    }
}
