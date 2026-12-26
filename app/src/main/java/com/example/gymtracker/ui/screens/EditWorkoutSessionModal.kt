package com.example.gymtracker.ui.screens
import com.example.gymtracker.ui.theme.GymText
import com.example.gymtracker.ui.theme.GymSize
import com.example.gymtracker.ui.theme.Space

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.gymtracker.ui.i18n.LocalAppStrings
import java.util.Calendar
import java.util.TimeZone
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.data.model.Exercise
import com.example.gymtracker.data.model.WorkoutSession
import com.example.gymtracker.data.model.WorkoutSet
import com.example.gymtracker.ui.GymViewModel
import com.example.gymtracker.ui.components.AddSetDialog
import com.example.gymtracker.ui.components.EditSetDialog
import com.example.gymtracker.ui.components.ExercisePickerModal
import com.example.gymtracker.ui.theme.PrimaryNeon
import com.example.gymtracker.ui.theme.SurfaceDark
import com.example.gymtracker.ui.theme.SurfaceVariantDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditWorkoutSessionModal(
    session: WorkoutSession,
    viewModel: GymViewModel,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(session.title) }
    var notes by remember { mutableStateOf(session.notes) }
    var startTimeMs by remember { mutableLongStateOf(session.startTime) }
    val strings = LocalAppStrings.current
    val steps by viewModel.quickWeightStepsVariant.collectAsState()
    val duration = ((session.endTime ?: session.startTime) - session.startTime).coerceAtLeast(0)
    var minutes by remember { mutableStateOf((duration / 60000).toString()) }
    var time by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.US).format(Date(startTimeMs))) }
    val valid = time.matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]")) &&
        (minutes.toLongOrNull() ?: -1L) in 0L..525600L && title.isNotBlank()
    var previous by remember { mutableStateOf<List<WorkoutSet>?>(null) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    var sessionSets by remember { mutableStateOf<List<WorkoutSet>>(emptyList()) }
    val allExercises by viewModel.exercises.collectAsState()
    val allVariations by viewModel.allVariations.collectAsState()
    val muscleGroups by viewModel.muscleGroups.collectAsState()
    val isSetTagsEnabled by viewModel.isSetTagsEnabled.collectAsState()
    val availableFeelings by viewModel.availableFeelings.collectAsState()
    val availableTags by viewModel.availableTags.collectAsState()

    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var exerciseForNewSet by remember { mutableStateOf<Exercise?>(null) }
    var setForEdit by remember { mutableStateOf<WorkoutSet?>(null) }
    var setForDeletionConfirm by remember { mutableStateOf<WorkoutSet?>(null) }

    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()) }


    LaunchedEffect(session.id) {
        sessionSets = viewModel.getSetsForHistorySession(session.id)
        previous = sessionSets
    }

    if (showDatePicker) {
        val local = Calendar.getInstance().apply { timeInMillis = startTimeMs }
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utc.timeInMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        utc.timeInMillis = it
                        local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
                        startTimeMs = local.timeInMillis
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Отмена") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.widthIn(max = GymSize.readable).fillMaxWidth(0.96f),
        title = {
            Text("Редактирование тренировки", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Space.inset)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        modifier = Modifier.weight(1f), text = "Дата: ${dateFormat.format(Date(startTimeMs))}",
                        fontSize = GymText.label,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        contentPadding = PaddingValues(horizontal = Space.small, vertical = Space.fine)
                    ) {
                        Text("Изменить дату", fontSize = GymText.caption)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(Space.small)) {
                    OutlinedTextField(time, { time = it.take(5) }, label = { Text(strings.timeLabel) },
                        singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(6) },
                        label = { Text(strings.lengthLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (failed) Text(strings.saveError, color = MaterialTheme.colorScheme.error)

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Общая заметка") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Упражнения и подходы:", modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(enabled = previous != null, onClick = { showAddExerciseDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(Space.tight))
                        Text("Добавить упр.", fontSize = GymText.caption)
                    }
                }

                // Список подходов по упражнениям
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                    val grouped = sessionSets.groupBy { it.exerciseId }
                    if (grouped.isEmpty()) {
                        item {
                            Text(
                                "Подходов нет",
                                color = MaterialTheme.colorScheme.outline,
                                fontSize = GymText.caption,
                                modifier = Modifier.padding(vertical = Space.inset)
                            )
                        }
                    } else {
                        grouped.forEach { (exId, sets) ->
                            val exName = allExercises.find { it.id == exId }?.name ?: "Упражнение"
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = Space.small),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = exName,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontSize = GymText.label
                                    )
                                    IconButton(
                                        onClick = {
                                            allExercises.find { it.id == exId }?.let { exerciseForNewSet = it }
                                        },
                                        modifier = Modifier.size(GymSize.touch)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Добавить подход", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            items(sets) { s ->
                                val varName = s.variationId?.let { vId -> allVariations.find { it.id == vId }?.name }
                                Card(
                                    onClick = { setForEdit = s },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = Space.fine),
                                    colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Space.small, vertical = Space.tight),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "Сет ${s.setNumber}: ${if (s.weightKg % 1 == 0f) s.weightKg.toInt() else s.weightKg} кг × ${s.reps}",
                                                    fontSize = GymText.caption,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (!varName.isNullOrBlank()) {
                                                    Spacer(modifier = Modifier.width(Space.tight))
                                                    Surface(
                                                        color = PrimaryNeon.copy(alpha = 0.15f),
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = varName,
                                                            color = PrimaryNeon,
                                                            fontSize = GymText.caption,
                                                            fontWeight = FontWeight.SemiBold,
                                                            modifier = Modifier.padding(horizontal = Space.tight, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (s.intensityStatus.isNotBlank() || s.tags.isNotBlank()) {
                                                val tagsText = listOf(s.intensityStatus, s.tags).filter { it.isNotBlank() }.joinToString(" • ")
                                                Text(tagsText, fontSize = GymText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(Space.page))
                                            IconButton(
                                                onClick = { setForDeletionConfirm = s },
                                                modifier = Modifier.size(GymSize.touch)
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Удалить подход",
                                                    tint = MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = valid && previous != null && !saving,
                onClick = {
                    val start = Calendar.getInstance().apply {
                        timeInMillis = startTimeMs
                        set(Calendar.HOUR_OF_DAY, time.substringBefore(':').toInt())
                        set(Calendar.MINUTE, time.substringAfter(':').toInt())
                    }.timeInMillis
                    val length = if (minutes == (duration / 60000).toString()) duration else minutes.toLong() * 60000
                    saving = true
                    viewModel.saveHistory(session, session.copy(title = title.trim(), notes = notes.trim(),
                        startTime = start, endTime = start + length), previous!!, sessionSets) { ok ->
                        saving = false
                        failed = !ok
                        if (ok) onDismiss()
                    }
                }
            ) {
                Text("Сохранить всё")
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(strings.cancelBtn) }
        }
    )

    // ПОДТВЕРЖДЕНИЕ УДАЛЕНИЯ ПОДХОДА
    val activeSetForDeletion = setForDeletionConfirm
    if (activeSetForDeletion != null) {
        AlertDialog(
            onDismissRequest = { setForDeletionConfirm = null },
            title = { Text("Удалить подход?") },
            text = { Text("Точно удалить сет ${activeSetForDeletion.setNumber} (${activeSetForDeletion.weightKg} кг × ${activeSetForDeletion.reps})?") },
            confirmButton = {
                Button(
                    onClick = {
                        val toDel = activeSetForDeletion
                        setForDeletionConfirm = null
                        sessionSets = sessionSets.filterNot { it.id == toDel.id }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { setForDeletionConfirm = null }) { Text("Отмена") }
            }
        )
    }

    // РЕДАКТИРОВАНИЕ ПОДХОДА В ТРЕНИРОВКЕ
    val activeSetForEdit = setForEdit
    if (activeSetForEdit != null) {
        val exerciseVariations = allVariations.filter { it.exerciseId == activeSetForEdit.exerciseId }
        EditSetDialog(
            set = activeSetForEdit,
            variations = exerciseVariations,
            quickWeightSteps = steps.steps,
            isTagsEnabled = isSetTagsEnabled,
            availableFeelings = availableFeelings,
            availableTags = availableTags,
            onDismiss = { setForEdit = null },
            onConfirm = { updated ->
                setForEdit = null
                sessionSets = sessionSets.map { if (it.id == updated.id) updated else it }
            }
        )
    }

    // ДОБАВЛЕНИЕ ПОДХОДА В РЕДАКТИРУЕМУЮ ТРЕНИРОВКУ
    val activeExerciseForNewSet = exerciseForNewSet
    if (activeExerciseForNewSet != null) {
        val targetExerciseId = activeExerciseForNewSet.id
        val exerciseVariations = allVariations.filter { it.exerciseId == targetExerciseId }
        AddSetDialog(
            initialWeight = 60f,
            initialReps = 10,
            variations = exerciseVariations,
            quickWeightSteps = steps.steps,
            isTagsEnabled = isSetTagsEnabled,
            availableFeelings = availableFeelings,
            availableTags = availableTags,
            onDismiss = { exerciseForNewSet = null },
            onConfirm = { w, r, tags, intensity, sNotes, varId ->
                exerciseForNewSet = null
                val number = (sessionSets.filter { it.exerciseId == targetExerciseId }.maxOfOrNull { it.setNumber } ?: 0) + 1
                sessionSets = sessionSets + WorkoutSet(
                    id = minOf(0L, sessionSets.minOfOrNull { it.id } ?: 0L) - 1,
                    sessionId = session.id, exerciseId = targetExerciseId, variationId = varId,
                    setNumber = number, weightKg = w, reps = r, tags = tags.joinToString(", "),
                    intensityStatus = intensity, notes = sNotes, timestamp = session.startTime)

            }
        )
    }

    // ВЫБОР УПРАЖНЕНИЯ ДЛЯ ДОБАВЛЕНИЯ В ТРЕНИРОВКУ
    if (showAddExerciseDialog) {
        ExercisePickerModal(
            allExercises = allExercises,
            muscleGroups = muscleGroups,
            onDismiss = { showAddExerciseDialog = false },
            onSelectExercises = { selectedList ->
                val first = selectedList.firstOrNull()
                if (first != null) {
                    exerciseForNewSet = first
                }
                showAddExerciseDialog = false
            },
            onCreateCustomExercise = { name, groupId ->
                viewModel.createCustomExercise(name, groupId) { created ->
                    exerciseForNewSet = created
                    showAddExerciseDialog = false
                }
            }
        )
    }
}
