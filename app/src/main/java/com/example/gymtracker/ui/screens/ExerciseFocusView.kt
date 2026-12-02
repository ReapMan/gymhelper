package com.example.gymtracker.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.data.model.Exercise
import com.example.gymtracker.data.model.ExerciseHistoryDay
import com.example.gymtracker.data.model.WorkoutSet
import com.example.gymtracker.ui.GymViewModel
import com.example.gymtracker.ui.RestTimerMode
import com.example.gymtracker.ui.components.AddSetDialog
import com.example.gymtracker.ui.components.EditSetDialog
import com.example.gymtracker.ui.components.ExerciseIcons
import com.example.gymtracker.ui.components.SetRow
import com.example.gymtracker.ui.i18n.LocalAppStrings
import com.example.gymtracker.ui.theme.BackgroundDark
import com.example.gymtracker.ui.theme.PrimaryContainerDark
import com.example.gymtracker.ui.theme.SecondaryAccent
import com.example.gymtracker.ui.theme.SurfaceDark
import com.example.gymtracker.ui.theme.SurfaceVariantDark
import com.example.gymtracker.ui.theme.TagColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExerciseFocusView(
    viewModel: GymViewModel,
    exercise: Exercise,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    val exerciseVariations by viewModel.exerciseVariations.collectAsState()
    val selectedVariation by viewModel.selectedVariation.collectAsState()
    val lastSetHint by viewModel.lastSetHint.collectAsState()
    val sessionSets by viewModel.activeSessionSets.collectAsState()
    val workoutPlan by viewModel.workoutPlan.collectAsState()

    val isPerformingSet by viewModel.isPerformingSet.collectAsState()
    val restTimerMode by viewModel.restTimerMode.collectAsState()
    val targetRestSeconds by viewModel.targetRestSeconds.collectAsState()
    val quickWeightStepsVariant by viewModel.quickWeightStepsVariant.collectAsState()

    val isSetTagsEnabled by viewModel.isSetTagsEnabled.collectAsState()
    val availableFeelings by viewModel.availableFeelings.collectAsState()
    val availableTags by viewModel.availableTags.collectAsState()

    val exerciseSets = remember(sessionSets, exercise.id) {
        sessionSets.filter { it.exerciseId == exercise.id }
    }
    val hasNextExercise = remember(workoutPlan, exercise.id) {
        val currentIndex = workoutPlan.indexOfFirst { it.id == exercise.id }
        currentIndex != -1 && currentIndex < workoutPlan.size - 1
    }

    var showAddSetDialog by remember { mutableStateOf(false) }
    var showAddVariationDialog by remember { mutableStateOf(false) }
    var showEditNotesDialog by remember { mutableStateOf(false) }
    var showPyramidHistoryDialog by remember { mutableStateOf(false) }
    var setToDelete by remember { mutableStateOf<WorkoutSet?>(null) }
    var setToEdit by remember { mutableStateOf<WorkoutSet?>(null) }

    BackHandler {
        viewModel.exitExerciseFocus()
    }

    Box(modifier = modifier.fillMaxSize().background(BackgroundDark)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                bottom = 120.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                top = 8.dp
            )
        ) {
            // ВЕРХНИЙ БАР: К СЦЕНАРИЮ + ТАЙМЕР УПРАЖНЕНИЯ
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.exitExerciseFocus() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceDark)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.toRoadmap,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    ExerciseElapsedBadge(viewModel = viewModel)

                    Spacer(modifier = Modifier.size(48.dp))
                }
            }

            // КАРТОЧКА УПРАЖНЕНИЯ: ИКОНКА, НАЗВАНИЕ, ФИШКИ И ПОДСКАЗКА
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = ExerciseIcons.getIcon(exercise.icon),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = exercise.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { showEditNotesDialog = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = strings.editNotes,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Заметка к упражнению
                        if (exercise.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = exercise.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Фишки (вариации хвата/техники)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = strings.variationsTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondaryAccent
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedVariation == null,
                                    onClick = { viewModel.selectVariation(null) },
                                    label = { Text(strings.standardVariation) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SecondaryAccent.copy(alpha = 0.3f)
                                    )
                                )
                            }
                            items(exerciseVariations, key = { it.id }) { v ->
                                FilterChip(
                                    selected = selectedVariation?.id == v.id,
                                    onClick = { viewModel.selectVariation(v) },
                                    label = { Text(v.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SecondaryAccent.copy(alpha = 0.3f)
                                    )
                                )
                            }
                            item {
                                IconButton(
                                    onClick = { showAddVariationDialog = true },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = strings.addVariationBtn)
                                }
                            }
                        }

                        // Подсказка прошлого подхода + кнопка истории
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (lastSetHint != null) {
                                Surface(
                                    onClick = { showPyramidHistoryDialog = true },
                                    color = PrimaryContainerDark.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val varSuffix = selectedVariation?.let { " (${it.name})" } ?: ""
                                        val weightText = if (lastSetHint!!.weightKg % 1 == 0f) lastSetHint!!.weightKg.toInt() else lastSetHint!!.weightKg
                                        Text(
                                            text = "${strings.prevWorkoutHistory}$varSuffix $weightText ${strings.kgUnit} × ${lastSetHint!!.reps}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            // Кнопка истории прошлых тренировок
                            Button(
                                onClick = { showPyramidHistoryDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SurfaceVariantDark,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = SecondaryAccent
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = strings.historyTitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // БЛОК ТАЙМЕРА: СЕТ / ОТДЫХ (изолирован, чтобы не перерисовывать весь экран раз в секунду)
            item {
                RestTimerCard(
                    viewModel = viewModel,
                    isPerformingSet = isPerformingSet,
                    setNumber = exerciseSets.size + 1,
                    restTimerMode = restTimerMode,
                    targetRestSeconds = targetRestSeconds
                )
            }

            // СПИСОК ВЫПОЛНЕННЫХ ПОДХОДОВ
            if (exerciseSets.isNotEmpty()) {
                item {
                    Text(
                        text = "${strings.recordedSets} (${exerciseSets.size}):",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                items(exerciseSets, key = { it.id }) { set ->
                    val varName = exerciseVariations.find { it.id == set.variationId }?.name
                    SetRow(
                        set = set,
                        variationName = varName,
                        onDelete = { setToDelete = set },
                        onEdit = { setToEdit = set },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                    )
                }
            } else {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${strings.noSetsYet}\n${strings.noSetsYetDesc}",
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // ПЛАВАЮЩИЙ НИЖНИЙ БАР УПРАВЛЕНИЯ СЕТОМ
        // ВАЖНО: navigationBarsPadding() поднимает бар над системными кнопками Asus ROG
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            color = SurfaceDark,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (isPerformingSet) {
                    Button(
                        onClick = { showAddSetDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            strings.finishSet,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.startSet() },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                strings.startSet,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }

                        OutlinedButton(
                            onClick = { viewModel.goToNextExercise() },
                            modifier = Modifier.heightIn(min = 54.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (hasNextExercise) strings.nextExercise else strings.toRoadmap,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        // ДИАЛОГ ДОБАВЛЕНИЯ СЕТА
        if (showAddSetDialog) {
            val lastSet = exerciseSets.lastOrNull()
            val initW = lastSet?.weightKg ?: lastSetHint?.weightKg ?: 60f
            val initR = lastSet?.reps ?: lastSetHint?.reps ?: 10

            AddSetDialog(
                initialWeight = initW,
                initialReps = initR,
                variations = exerciseVariations,
                initialVariationId = selectedVariation?.id,
                isTagsEnabled = isSetTagsEnabled,
                availableFeelings = availableFeelings,
                availableTags = availableTags,
                quickWeightSteps = quickWeightStepsVariant.steps,
                onDismiss = { showAddSetDialog = false },
                onConfirm = { w, r, tags, intensity, notes, varId ->
                    viewModel.recordSetAndStartRest(w, r, tags, intensity, notes, varId)
                    showAddSetDialog = false
                }
            )
        }

        // ДИАЛОГ РЕДАКТИРОВАНИЯ СЕТА (ПО ТАПУ НА ЛЮБОЙ СЕТ)
        if (setToEdit != null) {
            EditSetDialog(
                set = setToEdit!!,
                variations = exerciseVariations,
                isTagsEnabled = isSetTagsEnabled,
                availableFeelings = availableFeelings,
                availableTags = availableTags,
                quickWeightSteps = quickWeightStepsVariant.steps,
                onDismiss = { setToEdit = null },
                onConfirm = { updated ->
                    viewModel.updateSet(updated)
                    setToEdit = null
                }
            )
        }

        // ДИАЛОГ ДОБАВЛЕНИЯ ФИШКИ
        if (showAddVariationDialog) {
            var varName by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAddVariationDialog = false },
                title = { Text(strings.addVariationTitle) },
                text = {
                    OutlinedTextField(
                        value = varName,
                        onValueChange = { varName = it },
                        label = { Text(strings.variationNamePlaceholder) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (varName.isNotBlank()) {
                                viewModel.addVariationToExercise(exercise.id, varName.trim())
                                showAddVariationDialog = false
                            }
                        }
                    ) {
                        Text(strings.saveBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddVariationDialog = false }) { Text(strings.cancelBtn) }
                }
            )
        }

        // ДИАЛОГ РЕДАКТИРОВАНИЯ ЗАМЕТКИ
        if (showEditNotesDialog) {
            var nText by remember { mutableStateOf(exercise.notes) }
            AlertDialog(
                onDismissRequest = { showEditNotesDialog = false },
                title = { Text(strings.editNotes) },
                text = {
                    OutlinedTextField(
                        value = nText,
                        onValueChange = { nText = it },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateExerciseNotes(exercise, nText.trim())
                            showEditNotesDialog = false
                        }
                    ) {
                        Text(strings.saveBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditNotesDialog = false }) { Text(strings.cancelBtn) }
                }
            )
        }

        // ДИАЛОГ ИСТОРИИ ПРОШЛЫХ ТРЕНИРОВОК
        if (showPyramidHistoryDialog) {
            var historyDays by remember { mutableStateOf<List<ExerciseHistoryDay>>(emptyList()) }
            var isLoading by remember { mutableStateOf(true) }
            var loadError by remember { mutableStateOf(false) }
            var reloadKey by remember { mutableIntStateOf(0) }
            val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

            LaunchedEffect(exercise.id, selectedVariation?.id, reloadKey) {
                isLoading = true
                loadError = false
                try {
                    historyDays = viewModel.loadExerciseHistory(exercise.id, selectedVariation?.id)
                } catch (_: Exception) {
                    loadError = true
                } finally {
                    isLoading = false
                }
            }

            AlertDialog(
                onDismissRequest = { showPyramidHistoryDialog = false },
                title = { Text(strings.prevWorkoutHistory) },
                text = {
                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    Text(
                                        text = strings.loadingHistory,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        loadError -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = strings.historyLoadError,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedButton(onClick = { reloadKey++ }) {
                                    Text(strings.retryBtn)
                                }
                            }
                        }
                        historyDays.isEmpty() -> {
                            Text(strings.noHistoryYet)
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(historyDays, key = { it.timestamp }) { day ->
                                    val dateStr = dateFormatter.format(Date(day.timestamp))
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(dateStr, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            day.sets.forEach { s ->
                                                Text(
                                                    text = "${strings.setLabel} ${s.setNumber}: ${if (s.weightKg % 1 == 0f) s.weightKg.toInt() else s.weightKg} ${strings.kgUnit} × ${s.reps} ${strings.repsUnit}",
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showPyramidHistoryDialog = false }) {
                        Text(strings.okBtn)
                    }
                }
            )
        }

        // ДИАЛОГ УДАЛЕНИЯ СЕТА
        if (setToDelete != null) {
            val targetSet = setToDelete!!
            AlertDialog(
                onDismissRequest = { setToDelete = null },
                title = { Text(strings.deleteSetConfirmTitle) },
                text = {
                    Text("${strings.deleteSetConfirmMsg} (${strings.setLabel} #${targetSet.setNumber}, ${targetSet.weightKg} ${strings.kgUnit} × ${targetSet.reps})")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteSet(targetSet)
                            setToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(strings.deleteBtn)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { setToDelete = null }) { Text(strings.cancelBtn) }
                }
            )
        }
    }
}

@Composable
private fun ExerciseElapsedBadge(viewModel: GymViewModel) {
    val currentExerciseSeconds by viewModel.currentExerciseSeconds.collectAsState()
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SurfaceDark
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = formatExerciseSeconds(currentExerciseSeconds),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun RestTimerCard(
    viewModel: GymViewModel,
    isPerformingSet: Boolean,
    setNumber: Int,
    restTimerMode: RestTimerMode,
    targetRestSeconds: Long
) {
    val strings = LocalAppStrings.current
    val restSeconds by viewModel.restSeconds.collectAsState()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPerformingSet) {
                PrimaryContainerDark
            } else {
                SurfaceVariantDark
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isPerformingSet) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "${strings.setLabel} #$setNumber",
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = strings.setInProgress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (restTimerMode == RestTimerMode.COUNTDOWN) {
                    val remaining = targetRestSeconds - restSeconds
                    val isOver = remaining <= 0

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isOver) Icons.Default.NotificationsActive else Icons.Default.Timer,
                            contentDescription = null,
                            tint = if (isOver) MaterialTheme.colorScheme.primary else TagColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isOver) strings.restFinished else strings.restTimer,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOver) MaterialTheme.colorScheme.primary else TagColor,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "(${strings.restPlanFormat.format(formatExerciseSeconds(targetRestSeconds))})",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (isOver) "+${formatExerciseSeconds(kotlin.math.abs(remaining))}" else formatExerciseSeconds(remaining),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isOver) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Быстрые кнопки управления временем отдыха на лету
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { viewModel.adjustTargetRestSeconds(-30L) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = strings.restMinus30s,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Surface(
                            onClick = { viewModel.adjustTargetRestSeconds(30L) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = strings.restPlus30s,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Surface(
                            onClick = { viewModel.adjustTargetRestSeconds(60L) },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                                Text(
                                    text = strings.restPlus1m,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.resetRestTimer() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = strings.resetTimer,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Text(
                        text = strings.restTimer,
                        style = MaterialTheme.typography.labelMedium,
                        color = TagColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatExerciseSeconds(restSeconds),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun formatExerciseSeconds(sec: Long): String {
    val m = sec / 60
    val s = sec % 60
    return "%02d:%02d".format(m, s)
}
