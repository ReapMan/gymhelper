package com.example.gymtracker.ui.screens
import com.example.gymtracker.ui.theme.GymText
import com.example.gymtracker.ui.theme.Corners
import com.example.gymtracker.ui.theme.Space
import com.example.gymtracker.ui.theme.GymSize

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.data.model.Exercise
import com.example.gymtracker.data.model.ExerciseVariation
import com.example.gymtracker.data.model.MuscleGroup
import com.example.gymtracker.ui.GymViewModel
import com.example.gymtracker.ui.components.ExerciseIcons
import com.example.gymtracker.ui.i18n.LocalAppStrings
import com.example.gymtracker.ui.i18n.localizeMuscleGroupName
import com.example.gymtracker.ui.theme.BorderDark
import com.example.gymtracker.ui.theme.PrimaryNeon
import com.example.gymtracker.ui.theme.SecondaryAccent
import com.example.gymtracker.ui.theme.SurfaceDark
import com.example.gymtracker.ui.theme.SurfaceVariantDark
import com.example.gymtracker.ui.theme.TagColor

@Composable
fun ExercisesScreen(
    viewModel: GymViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val allExercises by viewModel.exercises.collectAsState()
    val muscleGroups by viewModel.muscleGroups.collectAsState()
    val allVariations by viewModel.allVariations.collectAsState()

    var selectedGroupId by remember { mutableStateOf<Long?>(null) }
    var expandedExerciseId by remember { mutableStateOf<Long?>(null) }

    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Exercise?>(null) }
    var groupToEdit by remember { mutableStateOf<MuscleGroup?>(null) }
    var showSimpleAddDialog by remember { mutableStateOf(false) }
    var showAddGroupDialog by remember { mutableStateOf(false) }

    var exerciseToDelete by remember { mutableStateOf<Exercise?>(null) }
    var variationToDelete by remember { mutableStateOf<ExerciseVariation?>(null) }
    var variationToRename by remember { mutableStateOf<ExerciseVariation?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshAllVariations()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Строка управления группами упражнений
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.page, vertical = Space.tight),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.groupTitle, modifier = Modifier.weight(1f),
                    fontSize = GymText.label,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                muscleGroups.find { it.id == selectedGroupId }?.let { group ->
                    IconButton(onClick = { groupToEdit = group }) {
                        Icon(Icons.Default.Edit, strings.editGroup)
                    }
                }
                TextButton(onClick = { showAddGroupDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(Space.tight))
                    Text(strings.groupLabel, fontSize = GymText.caption)
                }
                androidx.compose.material3.FilledIconButton(
                    onClick = { showSimpleAddDialog = true }, modifier = Modifier.size(GymSize.touch)
                ) { Icon(Icons.Default.Add, strings.newExercise) }
            }

            // Фильтры по группам
            LazyRow(
                contentPadding = PaddingValues(horizontal = Space.page),
                horizontalArrangement = Arrangement.spacedBy(Space.small)
            ) {
                item {
                    FilterChip(
                        selected = selectedGroupId == null,
                        onClick = { selectedGroupId = null },
                        label = { Text("${strings.allMuscleGroups} (${allExercises.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
                items(muscleGroups) { group ->
                    val count = allExercises.count { it.muscleGroupId == group.id }
                    FilterChip(
                        selected = selectedGroupId == group.id,
                        onClick = { selectedGroupId = group.id },
                        label = { Text("${localizeMuscleGroupName(group.name, strings)} ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(Space.inset))

            val filteredList = if (selectedGroupId == null) {
                allExercises
            } else {
                allExercises.filter { it.muscleGroupId == selectedGroupId }
            }

            LazyColumn(
                contentPadding = PaddingValues(start = Space.page, end = Space.page, bottom = Space.page),
                verticalArrangement = Arrangement.spacedBy(Space.inset)
            ) {
                items(filteredList, key = { it.id }) { exercise ->
                    val groupName = muscleGroups.find { it.id == exercise.muscleGroupId }?.name ?: ""
                    val exerciseVariations = allVariations.filter { it.exerciseId == exercise.id }
                    val isExpanded = expandedExerciseId == exercise.id

                    ExerciseAccordionCard(
                        exercise = exercise,
                        groupName = localizeMuscleGroupName(groupName, strings),
                        onEdit = { editing = exercise },
                        variations = exerciseVariations,
                        isExpanded = isExpanded,
                        onToggleExpand = {
                            expandedExerciseId = if (isExpanded) null else exercise.id
                        },
                        onIconSelected = { iconKey ->
                            viewModel.updateExerciseFull(
                                exerciseId = exercise.id,
                                name = exercise.name,
                                notes = exercise.notes,
                                icon = iconKey,
                                muscleGroupId = exercise.muscleGroupId
                            )
                        },
                        onSaveNotes = { newNotes ->
                            viewModel.updateExerciseNotes(exercise, newNotes)
                        },
                        onAddVariation = { varName ->
                            viewModel.addVariationToExercise(exercise.id, varName)
                        },
                        onRenameVariationClick = { v ->
                            variationToRename = v
                        },
                        onDeleteVariationClick = { v ->
                            variationToDelete = v
                        },
                        onDeleteExerciseClick = {
                            exerciseToDelete = exercise
                        }
                    )
                }
            }
        }

        // ДИАЛОГ ДОБАВЛЕНИЯ НОВОЙ ГРУППЫ УПРАЖНЕНИЙ
        if (showAddGroupDialog || groupToEdit != null) {
            val current = groupToEdit
            var groupName by rememberSaveable(current?.id) { mutableStateOf(current?.name.orEmpty()) }
            val duplicate = muscleGroups.any { it.id != current?.id && it.name.equals(groupName.trim(), true) }
            val close = { groupToEdit = null; showAddGroupDialog = false }
            AlertDialog(
                onDismissRequest = close,
                title = { Text(if (current == null) strings.newGroup else strings.editGroup) },
                text = {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text(strings.groupLabel) },
                        isError = duplicate, supportingText = { if (duplicate) Text(strings.groupDuplicate) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(enabled = groupName.isNotBlank() && !duplicate, onClick = {
                        if (current == null) {
                            viewModel.addMuscleGroup(groupName.trim())
                            close()
                        } else scope.launch {
                            if (viewModel.renameGroup(current.id, groupName.trim())) close()
                        }
                    }) {
                        Text(strings.saveBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = close) { Text(strings.cancelBtn) }
                }
            )
        }

        // УПРОЩЕННЫЙ ДИАЛОГ ДОБАВЛЕНИЯ УПРАЖНЕНИЯ
        if (showSimpleAddDialog || editing != null) {
            val current = editing
            SimpleAddExerciseModal(
                muscleGroups = muscleGroups,
                initial = current, defaultGroup = selectedGroupId,
                onDismiss = { showSimpleAddDialog = false; editing = null },
                onConfirm = { name, gId ->
                    if (current == null) viewModel.addExerciseSimple(name, gId)
                    else viewModel.updateExerciseFull(current.id, name, current.notes, current.icon, gId)
                    if (selectedGroupId != null) selectedGroupId = gId
                    editing = null
                    showSimpleAddDialog = false
                }
            )
        }

        // ПОДТВЕРЖДЕНИЕ УДАЛЕНИЯ УПРАЖНЕНИЯ
        if (exerciseToDelete != null) {
            AlertDialog(
                onDismissRequest = { exerciseToDelete = null },
                title = { Text("Удалить упражнение?") },
                text = { Text("Точно удалить «${exerciseToDelete!!.name}»? Все связанные с ним подходы и фишки также будут удалены.") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteExercise(exerciseToDelete!!.id)
                            exerciseToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Удалить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { exerciseToDelete = null }) { Text(strings.cancelBtn) }
                }
            )
        }

        // ПОДТВЕРЖДЕНИЕ УДАЛЕНИЯ ФИШКИ
        if (variationToDelete != null) {
            val v = variationToDelete!!
            AlertDialog(
                onDismissRequest = { variationToDelete = null },
                title = { Text("Удалить фишку?") },
                text = { Text("Точно удалить фишку «${v.name}»?") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteVariation(v.id, v.exerciseId)
                            variationToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Удалить")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { variationToDelete = null }) { Text(strings.cancelBtn) }
                }
            )
        }

        // ПЕРЕИМЕНОВАНИЕ ФИШКИ
        if (variationToRename != null) {
            val v = variationToRename!!
            var editName by remember { mutableStateOf(v.name) }
            AlertDialog(
                onDismissRequest = { variationToRename = null },
                title = { Text(strings.editVariant, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Название фишки (рукоять, хват, угол)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (editName.isNotBlank()) {
                                viewModel.renameVariation(v.id, editName.trim(), v.exerciseId)
                                variationToRename = null
                            }
                        },
                        enabled = editName.isNotBlank()
                    ) {
                        Text(strings.saveBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { variationToRename = null }) { Text(strings.cancelBtn) }
                }
            )
        }
    }
}

@Composable
private fun ExerciseAccordionCard(
    exercise: Exercise,
    groupName: String,
    variations: List<ExerciseVariation>,
    isExpanded: Boolean,
    onEdit: () -> Unit,
    onToggleExpand: () -> Unit,
    onIconSelected: (String) -> Unit,
    onSaveNotes: (String) -> Unit,
    onAddVariation: (String) -> Unit,
    onRenameVariationClick: (ExerciseVariation) -> Unit,
    onDeleteVariationClick: (ExerciseVariation) -> Unit,
    onDeleteExerciseClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    var notesText by remember(exercise.notes) { mutableStateOf(exercise.notes) }
    var newVarText by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = Corners.card,
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = if (isExpanded) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Space.page)
        ) {
            // ШАПКА КАРТОЧКИ (ВСЕГДА ВИДНА, НАЖАТИЕ РАСКРЫВАЕТ ШТОРКУ)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // АВАТАР-ИКОНКА УПРАЖНЕНИЯ
                    Surface(
                        shape = CircleShape,
                        color = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else SurfaceVariantDark,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = ExerciseIcons.getIcon(exercise.icon),
                                contentDescription = null,
                                tint = if (isExpanded) PrimaryNeon else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(Space.inset))

                    Column {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isExpanded) PrimaryNeon else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(Space.fine))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (groupName.isNotBlank()) {
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = " • ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "Фишек: ${variations.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDeleteExerciseClick,
                        modifier = Modifier.size(GymSize.touch)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Удалить упражнение",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Свернуть" else "Развернуть",
                        tint = if (isExpanded) PrimaryNeon else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // ШТОРКА (РАСКРЫВАЮЩАЯСЯ ЧАСТЬ)
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Space.inset),
                    verticalArrangement = Arrangement.spacedBy(Space.page)
                ) {
                    HorizontalDivider(color = BorderDark)

                    TextButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, null)
                        Spacer(Modifier.width(8.dp))
                        Text(LocalAppStrings.current.editExercise)
                    }

                    // 1. ВЫБОР ИКОНКИ ДЛЯ УПРАЖНЕНИЯ
                    Column {
                        Text(
                            text = "Иконка упражнения:",
                            fontSize = GymText.caption,
                            fontWeight = FontWeight.Bold,
                            color = SecondaryAccent
                        )
                        Spacer(modifier = Modifier.height(Space.tight))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(Space.small),
                            contentPadding = PaddingValues(vertical = Space.fine)
                        ) {
                            items(ExerciseIcons.allIcons) { iconItem ->
                                val isSelected = exercise.icon == iconItem.key
                                Surface(
                                    shape = Corners.control,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else SurfaceVariantDark,
                                    modifier = Modifier
                                        .clip(Corners.control)
                                        .clickable { onIconSelected(iconItem.key) }
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) PrimaryNeon else BorderDark,
                                            shape = Corners.control
                                        )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = Space.inset, vertical = Space.tight),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = iconItem.icon,
                                            contentDescription = iconItem.title,
                                            tint = if (isSelected) PrimaryNeon else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(Space.tight))
                                        Text(
                                            text = iconItem.title,
                                            fontSize = GymText.caption,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) PrimaryNeon else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. ЗАМЕТКА И НАСТРОЙКИ ТРЕНАЖЕРА
                    Column {
                        Text(
                            text = "Памятка / настройки тренажера:",
                            fontSize = GymText.caption,
                            fontWeight = FontWeight.Bold,
                            color = SecondaryAccent
                        )
                        Spacer(modifier = Modifier.height(Space.tight))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = notesText,
                                onValueChange = { notesText = it },
                                placeholder = { Text("Сиденье 4, угол 30°, упор 2...", fontSize = GymText.label) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(Space.small))
                            Button(
                                onClick = { onSaveNotes(notesText.trim()) },
                                shape = Corners.control
                            ) {
                                Text("ОК")
                            }
                        }
                    }

                    // 3. ФИШКИ УПРАЖНЕНИЯ (РУКОЯТИ, ХВАТЫ, УГЛЫ)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Фишки (рукояти, углы, хваты):",
                                fontSize = GymText.caption,
                                fontWeight = FontWeight.Bold,
                                color = SecondaryAccent
                            )
                            Text(
                                text = "${variations.size} шт.",
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(Space.tight))

                        if (variations.isEmpty()) {
                            Text(
                                text = "Фишки пока не добавлены. Добавь первую ниже (например: прямая рукоять, канаты, узкий хват).",
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = Space.tight)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(Space.tight)) {
                                variations.forEach { v ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = Corners.control,
                                        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = Space.inset, vertical = Space.tight),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                    modifier = Modifier.size(8.dp)
                                                ) {}
                                                Spacer(modifier = Modifier.width(Space.small))
                                                Text(
                                                    text = v.name,
                                                    fontSize = GymText.label,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { onRenameVariationClick(v) },
                                                    modifier = Modifier.size(GymSize.touch)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Edit,
                                                        contentDescription = strings.editVariant,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }

                                                IconButton(
                                                    onClick = { onDeleteVariationClick(v) },
                                                    modifier = Modifier.size(GymSize.touch)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Удалить фишку",
                                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(Space.small))

                        // ПОЛЕ ДОБАВЛЕНИЯ НОВОЙ ФИШКИ
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newVarText,
                                onValueChange = { newVarText = it },
                                placeholder = { Text("Новая фишка...", fontSize = GymText.label) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(Space.small))
                            Button(
                                onClick = {
                                    if (newVarText.isNotBlank()) {
                                        onAddVariation(newVarText.trim())
                                        newVarText = ""
                                    }
                                },
                                shape = Corners.control,
                                enabled = newVarText.isNotBlank()
                            ) {
                                Text("+")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleAddExerciseModal(
    initial: Exercise?, defaultGroup: Long?,
    muscleGroups: List<MuscleGroup>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, muscleGroupId: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var selectedGroupId by rememberSaveable(initial?.id) { mutableStateOf(initial?.muscleGroupId ?: defaultGroup ?: muscleGroups.firstOrNull()?.id ?: -1L) }
    var expanded by remember { mutableStateOf(false) }

    val selectedGroupName = muscleGroups.find { it.id == selectedGroupId }?.let { localizeMuscleGroupName(it.name, strings) } ?: strings.selectMuscleGroup

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) strings.newExercise else strings.editExercise, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.inset), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.newExerciseNamePlaceholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedGroupName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.selectMuscleGroup) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        muscleGroups.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(localizeMuscleGroupName(group.name, strings)) },
                                onClick = {
                                    selectedGroupId = group.id
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), selectedGroupId)
                    }
                },
                enabled = name.isNotBlank() && muscleGroups.any { it.id == selectedGroupId }
            ) {
                Text(strings.saveBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )
}
