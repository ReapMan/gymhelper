package com.example.gymtracker.ui.components
import com.example.gymtracker.ui.theme.GymText
import com.example.gymtracker.ui.theme.Corners
import com.example.gymtracker.ui.theme.Space
import com.example.gymtracker.plan.*
import com.example.gymtracker.ui.plans.*
import androidx.compose.runtime.collectAsState
import org.json.JSONObject
import org.json.JSONArray
import com.example.gymtracker.ui.theme.GymSize

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.data.model.ExerciseVariation
import com.example.gymtracker.ui.i18n.LocalAppStrings
import com.example.gymtracker.ui.theme.EasyTagColor
import com.example.gymtracker.ui.theme.FailureTagColor
import com.example.gymtracker.ui.theme.SurfaceDark
import com.example.gymtracker.ui.theme.TagColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSetDialog(
    initialWeight: Float,
    initialReps: Int,
    variations: List<ExerciseVariation> = emptyList(),
    initialVariationId: Long? = null,
    isTagsEnabled: Boolean = true,
    availableFeelings: List<String> = emptyList(),
    availableTags: List<String> = emptyList(),
    quickWeightSteps: List<Float> = listOf(-5f, -2.5f, -0.5f, 0.5f, 2.5f, 5f),
    liveVm: com.example.gymtracker.ui.GymViewModel? = null,
    onDismiss: () -> Unit,
    onConfirm: (weight: Float, reps: Int, tags: List<String>, intensity: String, notes: String, variationId: Long?) -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val draft = remember { liveVm?.recording?.value?.takeIf { it.isNotBlank() }?.let { JSONObject(it) } }
    var drops by remember { mutableStateOf(draft?.objects("drops").orEmpty()) }
    val busy = liveVm?.planBusy?.collectAsState()?.value == true
    var weight by remember { mutableFloatStateOf(draft?.optString("weight")?.toFloatOrNull() ?: initialWeight.coerceAtLeast(0f)) }
    var reps by remember { mutableIntStateOf(draft?.optInt("reps", initialReps) ?: initialReps) }
    var selectedVariationId by remember { mutableStateOf<Long?>(if (draft?.has("variation")==true) draft.optLong("variation").takeIf { it>0 } else initialVariationId) }

    var isEditingWeight by remember { mutableStateOf(false) }
    var directWeightText by remember { mutableStateOf("") }

    var isEditingReps by remember { mutableStateOf(false) }
    var directRepsText by remember { mutableStateOf("") }

    val defaultTagList = remember(availableTags, strings) {
        if (availableTags.isNotEmpty()) availableTags else listOf(strings.tagDrop, strings.tagFailure, strings.tagWarmup, strings.tagEasy)
    }
    val selectedTags = remember { mutableStateListOf<String>().apply { draft?.optJSONArray("tags")?.let { a -> repeat(a.length()) { add(a.getString(it)) } } } }

    val defaultFeelingList = remember(availableFeelings, strings) {
        if (availableFeelings.isNotEmpty()) availableFeelings else listOf(
            strings.setTypeNormal,
            strings.setTypeWarmup,
            strings.setTypeDrop,
            strings.setTypeFailure
        )
    }
    var selectedIntensity by remember { mutableStateOf(draft?.optString("intensity").orEmpty()) }
    var notes by remember { mutableStateOf(draft?.optString("notes").orEmpty()) }
    var showNotesInput by remember { mutableStateOf(false) }

    fun persistEntry() {
        if (draft == null || liveVm == null || liveVm.planBusy.value) return
        val current = liveVm.recording.value
        if (current.isBlank() || JSONObject(current).optString("key") != draft.optString("key")) return
        liveVm.saveDraft(draft.put("weight",if(isEditingWeight) directWeightText.replace(',','.').toFloatOrNull()?.takeIf{it.isFinite()} ?: weight else weight)
            .put("reps",if(isEditingReps) directRepsText.toIntOrNull()?.takeIf{it>0} ?: reps else reps)
            .put("tags",JSONArray(selectedTags.toList())).put("intensity",selectedIntensity).put("notes",notes)
            .put("variation",selectedVariationId ?: 0L).put("drops",JSONArray(drops)))
    }
    if (draft != null) {
        androidx.compose.runtime.LaunchedEffect(draft) {
            androidx.compose.runtime.snapshotFlow {
                listOf(weight,reps,isEditingWeight,directWeightText,isEditingReps,directRepsText,selectedTags.toList(),
                    selectedIntensity,notes,selectedVariationId,drops)
            }.collect { persistEntry() }
        }
    }

    fun applyDirectWeight() {
        directWeightText.replace(',', '.').toFloatOrNull()?.let {
            weight = (((it * 10).roundToInt()) / 10f).coerceAtLeast(0f)
        }
        isEditingWeight = false
    }

    fun applyDirectReps() {
        directRepsText.toIntOrNull()?.let { if (it > 0) reps = it }
        isEditingReps = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark
    ) {
        // Внешний контейнер шторки
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = Space.page)
        ) {
            Text(
                text = strings.recordSetTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(Space.inset))

            // unslop-anything-ignore unvirtualized-list
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.page)
            ) {
                if (liveVm != null) RestLine(liveVm)
                // ВЕС
                Column {
                    Text(
                        text = strings.weightLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(Space.tight))
                    if (isEditingWeight) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.small)
                        ) {
                            OutlinedTextField(
                                value = directWeightText,
                                onValueChange = { directWeightText = it },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { applyDirectWeight() }),
                                singleLine = true,
                                placeholder = { Text("${if (weight % 1 == 0f) weight.toInt() else weight}") },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { applyDirectWeight() },
                                modifier = Modifier.size(GymSize.touch)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = strings.saveBtn, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    weight = (((weight - 1.0f) * 10).roundToInt() / 10f).coerceAtLeast(0f)
                                },
                                modifier = Modifier.size(GymSize.touch)
                            ) {
                                Icon(Icons.Default.Remove, "-1 ${strings.kgUnit}")
                            }

                            Surface(
                                onClick = {
                                    directWeightText = "${if (weight % 1 == 0f) weight.toInt() else weight}"
                                    isEditingWeight = true
                                },
                                shape = Corners.control,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.heightIn(min = GymSize.touch)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = Space.inset)
                                ) {
                                    Text(
                                        text = "${if (weight % 1 == 0f) weight.toInt() else weight} ${strings.kgUnit}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = {
                                    weight = (((weight + 1.0f) * 10).roundToInt() / 10f)
                                },
                                modifier = Modifier.size(GymSize.touch)
                            ) {
                                Icon(Icons.Default.Add, "+1 ${strings.kgUnit}")
                            }
                        }
                    }

                    WeightSteps(quickWeightSteps) { step ->
                        isEditingWeight = false
                        weight = (((weight + step) * 10).roundToInt() / 10f).coerceAtLeast(0f)
                    }
                }

                // ПОВТОРЕНИЯ
                Column {
                    Text(
                        text = strings.repsLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(Space.tight))
                    if (isEditingReps) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Space.small)
                        ) {
                            OutlinedTextField(
                                value = directRepsText,
                                onValueChange = { directRepsText = it },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { applyDirectReps() }),
                                singleLine = true,
                                placeholder = { Text("$reps") },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { applyDirectReps() },
                                modifier = Modifier.size(GymSize.touch)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = strings.saveBtn, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            FilledTonalIconButton(
                                onClick = { if (reps > 1) reps -= 1 },
                                modifier = Modifier.size(GymSize.touch)
                            ) {
                                Icon(Icons.Default.Remove, "-1 ${strings.repsUnit}")
                            }

                            Surface(
                                onClick = {
                                    directRepsText = "$reps"
                                    isEditingReps = true
                                },
                                shape = Corners.control,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.heightIn(min = GymSize.touch)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = Space.inset)
                                ) {
                                    Text(
                                        text = "$reps ${strings.repsUnit}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = { reps += 1 },
                                modifier = Modifier.size(GymSize.touch)
                            ) {
                                Icon(Icons.Default.Add, "+1 ${strings.repsUnit}")
                            }
                        }
                    }
                }

                if (liveVm != null) DropFields(drops) { drops=it }
                // ВАРИАЦИИ / ХВАТ
                if (variations.isNotEmpty()) {
                    Column {
                        Text(
                            text = strings.variationsTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(Space.tight))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Space.tight),
                            verticalArrangement = Arrangement.spacedBy(Space.tight)
                        ) {
                            FilterChip(
                                selected = selectedVariationId == null,
                                onClick = { selectedVariationId = null },
                                label = { Text(strings.standardVariation) },
                                shape = Corners.chip
                            )
                            variations.forEach { v ->
                                FilterChip(
                                    selected = selectedVariationId == v.id,
                                    onClick = { selectedVariationId = v.id },
                                    label = { Text(v.name) },
                                    shape = Corners.chip
                                )
                            }
                        }
                    }
                }

                // ТИП ПОДХОДА / ОЩУЩЕНИЕ
                if (isTagsEnabled) {
                    Column {
                        Text(
                            text = strings.setLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(Space.tight))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Space.tight),
                            verticalArrangement = Arrangement.spacedBy(Space.tight)
                        ) {
                            defaultFeelingList.forEach { opt ->
                                FilterChip(
                                    selected = selectedIntensity.equals(opt, ignoreCase = true),
                                    onClick = {
                                        selectedIntensity = if (selectedIntensity == opt) "" else opt
                                    },
                                    label = { Text(opt) },
                                    shape = Corners.chip
                                )
                            }
                        }
                    }

                    // ТЕГИ ПОДХОДА
                    Column {
                        Text(
                            text = strings.tagsLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(Space.tight))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Space.tight),
                            verticalArrangement = Arrangement.spacedBy(Space.tight)
                        ) {
                            defaultTagList.forEach { tag ->
                                val isSelected = selectedTags.contains(tag)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) selectedTags.remove(tag) else selectedTags.add(tag)
                                    },
                                    label = { Text(tag) },
                                    shape = Corners.chip,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = when {
                                            tag.contains("Отказ") || tag.contains("Відмова") || tag.contains("ჩავარდნა") -> FailureTagColor.copy(alpha = 0.3f)
                                            tag.contains("Легко") || tag.contains("მარტივი") -> EasyTagColor.copy(alpha = 0.3f)
                                            else -> TagColor.copy(alpha = 0.3f)
                                        }
                                    )
                                )
                            }
                        }
                    }
                }

                // ЗАМЕТКА К ПОДХОДУ
                if (!showNotesInput && notes.isBlank()) {
                    TextButton(
                        onClick = { showNotesInput = true },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(Space.tight))
                        Text(strings.addSetNote, fontSize = GymText.label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(strings.workoutNotesPlaceholder) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    notes = ""
                                    showNotesInput = false
                                },
                                modifier = Modifier.size(GymSize.touch)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = strings.clearNote, modifier = Modifier.size(18.dp))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }
            }

            Spacer(modifier = Modifier.height(Space.page))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Space.inset)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = GymSize.touch),
                    shape = Corners.control
                ) {
                    Text(strings.cancelBtn)
                }
                Button(
                    enabled = !busy && drops.all { it.validEntry() },
                    onClick = {
                        if (isEditingWeight) applyDirectWeight()
                        if (isEditingReps) applyDirectReps()
                        persistEntry()
                        onConfirm(weight, reps, selectedTags.toList(), selectedIntensity, notes.trim(), selectedVariationId)
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .heightIn(min = GymSize.touch),
                    shape = Corners.control
                ) {
                    Text(strings.saveBtn, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
