package com.example.gymtracker.ui.screens
import com.example.gymtracker.ui.theme.GymText
import com.example.gymtracker.ui.theme.Corners
import com.example.gymtracker.ui.theme.Space
import com.example.gymtracker.ui.theme.GymSize

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.data.model.Exercise
import com.example.gymtracker.data.model.WorkoutSession
import com.example.gymtracker.ui.GymViewModel
import com.example.gymtracker.ui.components.ExerciseIcons
import com.example.gymtracker.ui.components.ExercisePickerModal
import com.example.gymtracker.ui.i18n.LocalAppStrings
import com.example.gymtracker.ui.theme.BackgroundDark
import com.example.gymtracker.ui.theme.BorderDark
import com.example.gymtracker.ui.theme.SurfaceDark
import com.example.gymtracker.ui.theme.SurfaceVariantDark

@Composable
fun WorkoutRoadmapView(
    viewModel: GymViewModel,
    session: WorkoutSession,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    val openDraft by viewModel.recording.collectAsState()
    val savingPlan by viewModel.planBusy.collectAsState()
    val documents by viewModel.planRows.collectAsState()
    val hasBlocks = remember(documents,session.id) { viewModel.document(session).getJSONArray("blocks").length() > 0 }
    val workoutPlan by viewModel.workoutPlan.collectAsState()
    val allExercises by viewModel.exercises.collectAsState()
    val muscleGroups by viewModel.muscleGroups.collectAsState()
    val sessionSets by viewModel.activeSessionSets.collectAsState()
    val selectedExercise by viewModel.selectedExercise.collectAsState()

    val setsByExercise = remember(sessionSets) {
        sessionSets.groupBy { it.exerciseId }
    }

    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var exerciseToReplace by remember { mutableStateOf<Exercise?>(null) }
    var exerciseToDeleteFromPlan by remember { mutableStateOf<Exercise?>(null) }

    BackHandler {
        viewModel.minimizeWorkout()
    }

    Box(modifier = modifier.fillMaxSize().background(BackgroundDark)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 120.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            )
        ) {
            // ШАПКА ТРЕНИРОВКИ
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = { viewModel.minimizeWorkout() },
                            modifier = Modifier
                                .size(GymSize.touch)
                                .clip(CircleShape)
                                .background(SurfaceVariantDark)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.minimizeWorkout,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(Space.inset))

                        // Название тренировки + возможность быстро переименовать
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(Corners.chip)
                                .clickable { showRenameDialog = true }
                                .padding(vertical = Space.tight, horizontal = Space.tight)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = session.title.ifBlank { strings.defaultWorkoutTitle },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(Space.tight))
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = strings.renameWorkout,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(Space.fine))
                            WorkoutDurationText(viewModel = viewModel)
                        }
                    }

                    Spacer(modifier = Modifier.width(Space.small))

                    // Кнопка "+" для добавления упражнения
                    IconButton(
                        onClick = { showAddExerciseDialog = true },
                        modifier = Modifier
                            .size(GymSize.touch)
                            .clip(CircleShape)
                            .background(SurfaceVariantDark)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = strings.addExercise,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Space.page))
            }

            item { com.example.gymtracker.ui.plans.PlanRoadmap(viewModel,session) }
            // ПУСТОЙ ПЛАН
            if (workoutPlan.isEmpty() && !hasBlocks) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = Corners.card,
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Space.section),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = strings.workoutPlanEmpty,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(Space.small))
                            Text(
                                text = strings.workoutPlanEmptyDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = { showAddExerciseDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = Corners.control,
                                modifier = Modifier.heightIn(min = GymSize.touch)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(Space.tight))
                                Text(
                                    strings.selectExercise,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // СПИСОК УПРАЖНЕНИЙ В РОАДМАПЕ
                itemsIndexed(workoutPlan, key = { _, ex -> ex.id }) { index, exercise ->
                    val setsForEx = setsByExercise[exercise.id].orEmpty()
                    val isCompleted = setsForEx.isNotEmpty() && setsForEx.all { it.isCompleted }
                    val isActive = selectedExercise?.id == exercise.id

                    RoadmapExerciseItem(
                        index = index,
                        totalCount = workoutPlan.size,
                        exercise = exercise,
                        setsCount = setsForEx.size,
                        isCompleted = isCompleted,
                        isActive = isActive,
                        onClick = { viewModel.enterExerciseFocus(exercise) },
                        onMoveUp = { viewModel.moveExerciseUp(index) },
                        onMoveDown = { viewModel.moveExerciseDown(index) },
                        onReplace = { exerciseToReplace = exercise },
                        onDelete = { exerciseToDeleteFromPlan = exercise }
                    )
                    Spacer(modifier = Modifier.height(Space.inset))
                }
            }
        }

        // ЗАКРЕПЛЕННАЯ НИЖНЯЯ КНОПКА «ЗАВЕРШИТЬ ТРЕНИРОВКУ»
        // ВАЖНО ДЛЯ ASUS ROG И 3 КНОПОК: navigationBarsPadding() поднимает кнопку над системными кнопками
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            color = BackgroundDark
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Space.page, vertical = Space.inset)
            ) {
                Button(
                    enabled = openDraft.isBlank() && !savingPlan,
                    onClick = { showFinishDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp),
                    shape = Corners.panel,
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceVariantDark)
                ) {
                    Text(
                        strings.finishWorkout,
                        fontSize = GymText.heading,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // ДИАЛОГ ПЕРЕИМЕНОВАНИЯ ТРЕНИРОВКИ
        if (showRenameDialog) {
            var newTitle by remember { mutableStateOf(session.title) }
            AlertDialog(
                onDismissRequest = { showRenameDialog = false },
                title = { Text(strings.renameWorkout, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text(strings.renameWorkoutPlaceholder) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.renameActiveSession(newTitle)
                            showRenameDialog = false
                        }
                    ) {
                        Text(strings.saveBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRenameDialog = false }) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }

        // СОВРЕМЕННЫЙ ВЫБОР УПРАЖНЕНИЙ (МОДАЛЬНЫЙ ЭКРАН С ГРУППАМИ, ЧИПАМИ И МУЛЬТИВЫБОРОМ)
        if (showAddExerciseDialog) {
            ExercisePickerModal(
                allExercises = allExercises,
                muscleGroups = muscleGroups,
                onDismiss = { showAddExerciseDialog = false },
                onSelectExercises = { selectedList ->
                    viewModel.addExercisesToPlan(selectedList)
                    showAddExerciseDialog = false
                    if (workoutPlan.isEmpty() && selectedList.isNotEmpty()) {
                        viewModel.enterExerciseFocus(selectedList.first())
                    }
                },
                onCreateCustomExercise = { name, mgId ->
                    viewModel.createCustomExercise(name, mgId) { created ->
                        viewModel.addExerciseToPlan(created)
                        if (workoutPlan.isEmpty()) {
                            viewModel.enterExerciseFocus(created)
                        }
                    }
                }
            )
        }

        // ДИАЛОГ ЗАМЕНЫ УПРАЖНЕНИЯ
        if (exerciseToReplace != null) {
            ExercisePickerModal(
                allExercises = allExercises.filter { it.id != exerciseToReplace!!.id },
                muscleGroups = muscleGroups,
                onDismiss = { exerciseToReplace = null },
                onSelectExercises = { selectedList ->
                    if (selectedList.isNotEmpty()) {
                        viewModel.replaceExerciseInPlan(exerciseToReplace!!, selectedList.first())
                    }
                    exerciseToReplace = null
                }
            )
        }

        // ДИАЛОГ ПОДТВЕРЖДЕНИЯ УДАЛЕНИЯ ИЗ ПЛАНА
        if (exerciseToDeleteFromPlan != null) {
            AlertDialog(
                onDismissRequest = { exerciseToDeleteFromPlan = null },
                title = { Text(strings.deleteExerciseConfirmTitle) },
                text = { Text(strings.deleteExerciseConfirmMsg.format(exerciseToDeleteFromPlan!!.name)) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.removeExerciseFromPlan(exerciseToDeleteFromPlan!!)
                            exerciseToDeleteFromPlan = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(strings.deleteBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { exerciseToDeleteFromPlan = null }) {
                        Text(strings.cancelBtn)
                    }
                }
            )
        }

        // ДИАЛОГ ЗАВЕРШЕНИЯ ТРЕНИРОВКИ
        if (showFinishDialog) {
            FinishWorkoutDialog(
                viewModel = viewModel,
                onDismiss = { showFinishDialog = false },
                onConfirm = { notes ->
                    viewModel.finishWorkout(notes)
                    showFinishDialog = false
                }
            )
        }
    }
}

@Composable
private fun WorkoutDurationText(viewModel: GymViewModel) {
    val strings = LocalAppStrings.current
    val workoutSeconds by viewModel.workoutSeconds.collectAsState()
    Text(
        text = "${strings.totalDuration} ${formatDuration(workoutSeconds)}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun FinishWorkoutDialog(
    viewModel: GymViewModel,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val workoutSeconds by viewModel.workoutSeconds.collectAsState()
    var finishNotes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.finishWorkoutDialogTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Space.small)) {
                Text("${strings.totalDuration}: ${formatDuration(workoutSeconds)}")
                Text(strings.finishWorkoutDialogMsg)
                OutlinedTextField(
                    value = finishNotes,
                    onValueChange = { finishNotes = it },
                    label = { Text(strings.workoutNotesPlaceholder) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(finishNotes) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(strings.finishBtn, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

private fun formatDuration(sec: Long): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) "%02d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

@Composable
private fun RoadmapExerciseItem(
    index: Int,
    totalCount: Int,
    exercise: Exercise,
    setsCount: Int,
    isCompleted: Boolean,
    isActive: Boolean,
    onClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showMenu by remember { mutableStateOf(false) }

    val icon = ExerciseIcons.getIcon(exercise.icon)

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) MaterialTheme.colorScheme.primary else BorderDark,
                shape = Corners.card
            ),
        shape = Corners.card,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) SurfaceVariantDark else SurfaceDark
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Space.page, end = Space.tight, top = Space.inset, bottom = Space.inset),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    } else {
                        SurfaceVariantDark
                    }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isCompleted) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(Space.inset))

                Column {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(Space.fine))
                    Text(
                        text = if (setsCount > 0) "${strings.recordedSets}: $setsCount" else strings.noSetsYet,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(GymSize.touch)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = strings.exerciseMenu,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    if (index > 0) {
                        DropdownMenuItem(
                            text = { Text(strings.moveUp) },
                            leadingIcon = { Icon(Icons.Default.ArrowUpward, null) },
                            onClick = {
                                onMoveUp()
                                showMenu = false
                            }
                        )
                    }
                    if (index < totalCount - 1) {
                        DropdownMenuItem(
                            text = { Text(strings.moveDown) },
                            leadingIcon = { Icon(Icons.Default.ArrowDownward, null) },
                            onClick = {
                                onMoveDown()
                                showMenu = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(strings.replaceExercise) },
                        leadingIcon = { Icon(Icons.Default.SwapHoriz, null) },
                        onClick = {
                            onReplace()
                            showMenu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.deleteFromPlan) },
                        leadingIcon = { Icon(Icons.Default.Close, null) },
                        onClick = {
                            onDelete()
                            showMenu = false
                        }
                    )
                }
            }
        }
    }
}
