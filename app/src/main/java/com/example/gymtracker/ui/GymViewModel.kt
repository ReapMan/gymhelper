package com.example.gymtracker.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.gymtracker.data.backup.GymBackupManager
import com.example.gymtracker.data.cloud.CloudBackupMeta
import com.example.gymtracker.data.cloud.CloudUploadResult
import com.example.gymtracker.data.cloud.CloudUser
import com.example.gymtracker.data.cloud.FirebaseCloudBackupManager
import com.example.gymtracker.data.dao.GymDao
import com.example.gymtracker.data.export.AiExportManager
import com.example.gymtracker.data.model.Exercise
import com.example.gymtracker.data.model.ExerciseHistoryDay
import com.example.gymtracker.data.model.ExerciseVariation
import com.example.gymtracker.data.model.MuscleGroup
import com.example.gymtracker.data.model.ProgramFolder
import com.example.gymtracker.data.model.WorkoutSession
import com.example.gymtracker.data.model.WorkoutSet
import com.example.gymtracker.data.model.WorkoutTemplate
import com.example.gymtracker.data.model.WorkoutTemplateItem
import com.example.gymtracker.ui.theme.AppThemeColor
import com.example.gymtracker.ui.i18n.AppLanguage
import com.example.gymtracker.service.WorkoutNotificationService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class QuickWeightStepVariant(val id: String, val title: String, val steps: List<Float>) {
    STANDARD("standard", "±0.5 / ±2.5 / ±5 кг", listOf(-5f, -2.5f, -0.5f, 0.5f, 2.5f, 5f)),
    MICRO("micro", "±0.3 / ±0.5 / ±2.5 кг", listOf(-2.5f, -0.5f, -0.3f, 0.3f, 0.5f, 2.5f));

    companion object {
        fun fromId(id: String?): QuickWeightStepVariant {
            return entries.find { it.id == id } ?: STANDARD
        }
    }
}

enum class RestTimerMode(val id: String, val title: String) {
    STOPWATCH("stopwatch", "Секундомер (прямой отсчёт)"),
    COUNTDOWN("countdown", "Таймер (обратный отсчёт)");

    companion object {
        fun fromId(id: String?): RestTimerMode {
            return entries.find { it.id == id } ?: STOPWATCH
        }
    }
}

enum class ScreenTab {
    WORKOUT,
    TEMPLATES,
    HISTORY,
    MENU
}

data class ProgressSnapshot(
    val sessions: List<WorkoutSession> = emptyList(),
    val sets: List<WorkoutSet> = emptyList(),
    val exercises: List<Exercise> = emptyList(),
    val muscleGroups: List<MuscleGroup> = emptyList(),
    val variations: List<ExerciseVariation> = emptyList()
)


class GymViewModel(
    private val gymDao: GymDao,
    private val context: Context? = null
) : ViewModel() {

    // Текущая вкладка навигации
    private val _currentTab = MutableStateFlow(ScreenTab.WORKOUT)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    // Облачный бэкап (Firebase Auth + Firestore)
    private val _cloudUser = MutableStateFlow(FirebaseCloudBackupManager.currentUser())
    val cloudUser: StateFlow<CloudUser?> = _cloudUser.asStateFlow()

    private val _cloudLastBackupTime = MutableStateFlow<Long?>(null)
    val cloudLastBackupTime: StateFlow<Long?> = _cloudLastBackupTime.asStateFlow()

    private val _cloudLastBackupMeta = MutableStateFlow<CloudBackupMeta?>(null)
    val cloudLastBackupMeta: StateFlow<CloudBackupMeta?> = _cloudLastBackupMeta.asStateFlow()

    private val _cloudBackupHistory = MutableStateFlow<List<CloudBackupMeta>>(emptyList())
    val cloudBackupHistory: StateFlow<List<CloudBackupMeta>> = _cloudBackupHistory.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    fun switchTab(tab: ScreenTab) {
        _currentTab.value = tab
        if (tab == ScreenTab.WORKOUT && activeSession.value != null) {
            _isWorkoutMinimized.value = false
        }
    }

    // Цветовая тема приложения
    private val themePrefs = context?.getSharedPreferences("gym_theme_prefs", Context.MODE_PRIVATE)
    private val _themeColor = MutableStateFlow(
        AppThemeColor.fromId(themePrefs?.getString("theme_color_id", AppThemeColor.NEON_GREEN.id))
    )
    val themeColor: StateFlow<AppThemeColor> = _themeColor.asStateFlow()

    fun setThemeColor(color: AppThemeColor) {
        _themeColor.value = color
        themePrefs?.edit()?.putString("theme_color_id", color.id)?.apply()
        markPendingCloudBackupAndSync()
    }

    // Язык приложения
    private val appPrefs = context?.getSharedPreferences("gym_app_prefs", Context.MODE_PRIVATE)
    private val _hasPendingCloudBackup = MutableStateFlow(
        appPrefs?.getBoolean("pending_cloud_backup", false) ?: false
    )
    val hasPendingCloudBackup: StateFlow<Boolean> = _hasPendingCloudBackup.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        AppLanguage.fromCode(appPrefs?.getString("app_language_code", AppLanguage.RUSSIAN.code) ?: "ru")
    )
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    fun setAppLanguage(language: AppLanguage) {
        _appLanguage.value = language
        appPrefs?.edit()?.putString("app_language_code", language.code)?.apply()
        markPendingCloudBackupAndSync()
    }

    // Уведомление активной тренировки в шторке
    private val _isWorkoutNotificationEnabled = MutableStateFlow(
        appPrefs?.getBoolean("workout_notification_enabled", true) ?: true
    )
    val isWorkoutNotificationEnabled: StateFlow<Boolean> = _isWorkoutNotificationEnabled.asStateFlow()

    fun setWorkoutNotificationEnabled(enabled: Boolean) {
        _isWorkoutNotificationEnabled.value = enabled
        appPrefs?.edit()?.putBoolean("workout_notification_enabled", enabled)?.apply()
        if (enabled && activeSession.value != null) {
            startWorkoutNotification()
        } else {
            stopWorkoutNotification()
        }
    }

    // Включение/отключение тегов и ощущений в диалогах подходов
    private val _isSetTagsEnabled = MutableStateFlow(
        appPrefs?.getBoolean("is_set_tags_enabled", true) ?: true
    )
    val isSetTagsEnabled: StateFlow<Boolean> = _isSetTagsEnabled.asStateFlow()

    fun setTagsEnabled(enabled: Boolean) {
        _isSetTagsEnabled.value = enabled
        appPrefs?.edit()?.putBoolean("is_set_tags_enabled", enabled)?.apply()
    }

    // Список доступных ощущений / типов подходов
    private val defaultFeelingsList = listOf("Обычный", "Разминка", "Дропсет", "До отказа")
    private val _availableFeelings = MutableStateFlow(
        appPrefs?.getString("available_feelings_csv", null)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?: defaultFeelingsList
    )
    val availableFeelings: StateFlow<List<String>> = _availableFeelings.asStateFlow()

    fun addFeeling(feeling: String) {
        val trimmed = feeling.trim()
        if (trimmed.isNotBlank() && !_availableFeelings.value.contains(trimmed)) {
            val updated = _availableFeelings.value + trimmed
            _availableFeelings.value = updated
            appPrefs?.edit()?.putString("available_feelings_csv", updated.joinToString(","))?.apply()
        }
    }

    fun removeFeeling(feeling: String) {
        val updated = _availableFeelings.value.filter { it != feeling }
        _availableFeelings.value = updated
        appPrefs?.edit()?.putString("available_feelings_csv", updated.joinToString(","))?.apply()
    }

    fun resetFeelingsToDefault() {
        _availableFeelings.value = defaultFeelingsList
        appPrefs?.edit()?.putString("available_feelings_csv", defaultFeelingsList.joinToString(","))?.apply()
    }

    // Список доступных тегов подходов
    private val defaultTagsList = listOf("Дроп", "Отказ", "Разминка", "Легко", "Тяжело", "С читингом", "В бинтах")
    private val _availableTags = MutableStateFlow(
        appPrefs?.getString("available_tags_csv", null)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
            ?: defaultTagsList
    )
    val availableTags: StateFlow<List<String>> = _availableTags.asStateFlow()

    fun addTag(tag: String) {
        val trimmed = tag.trim()
        if (trimmed.isNotBlank() && !_availableTags.value.contains(trimmed)) {
            val updated = _availableTags.value + trimmed
            _availableTags.value = updated
            appPrefs?.edit()?.putString("available_tags_csv", updated.joinToString(","))?.apply()
        }
    }

    fun removeTag(tag: String) {
        val updated = _availableTags.value.filter { it != tag }
        _availableTags.value = updated
        appPrefs?.edit()?.putString("available_tags_csv", updated.joinToString(","))?.apply()
    }

    fun resetTagsToDefault() {
        _availableTags.value = defaultTagsList
        appPrefs?.edit()?.putString("available_tags_csv", defaultTagsList.joinToString(","))?.apply()
    }

    // Шаги быстрого веса в диалогах добавления подходов
    private val _quickWeightStepsVariant = MutableStateFlow(
        QuickWeightStepVariant.fromId(appPrefs?.getString("quick_weight_steps_variant", QuickWeightStepVariant.STANDARD.id))
    )
    val quickWeightStepsVariant: StateFlow<QuickWeightStepVariant> = _quickWeightStepsVariant.asStateFlow()

    fun setQuickWeightStepsVariant(variant: QuickWeightStepVariant) {
        _quickWeightStepsVariant.value = variant
        appPrefs?.edit()?.putString("quick_weight_steps_variant", variant.id)?.apply()
        markPendingCloudBackupAndSync()
    }

    // Режим отдыха: Секундомер vs Таймер
    private val _restTimerMode = MutableStateFlow(
        RestTimerMode.fromId(appPrefs?.getString("rest_timer_mode", RestTimerMode.STOPWATCH.id))
    )
    val restTimerMode: StateFlow<RestTimerMode> = _restTimerMode.asStateFlow()

    fun setRestTimerMode(mode: RestTimerMode) {
        _restTimerMode.value = mode
        appPrefs?.edit()?.putString("rest_timer_mode", mode.id)?.apply()
        updateWorkoutNotification()
        markPendingCloudBackupAndSync()
    }

    // Время отдыха по умолчанию (в секундах) для таймера обратного отсчета
    private val _defaultRestSeconds = MutableStateFlow(
        appPrefs?.getLong("default_rest_seconds", 60L) ?: 60L
    )
    val defaultRestSeconds: StateFlow<Long> = _defaultRestSeconds.asStateFlow()

    fun setDefaultRestSeconds(seconds: Long) {
        val safeSeconds = seconds.coerceAtLeast(10L)
        _defaultRestSeconds.value = safeSeconds
        appPrefs?.edit()?.putLong("default_rest_seconds", safeSeconds)?.apply()
        markPendingCloudBackupAndSync()
    }

    // Текущая цель таймера отдыха (может корректироваться прямо во время отдыха)
    private val _targetRestSeconds = MutableStateFlow(
        appPrefs?.getLong("default_rest_seconds", 60L) ?: 60L
    )
    val targetRestSeconds: StateFlow<Long> = _targetRestSeconds.asStateFlow()

    fun adjustTargetRestSeconds(deltaSeconds: Long) {
        val currentRemaining = _targetRestSeconds.value - _restSeconds.value
        if (currentRemaining <= 0 && deltaSeconds > 0) {
            _targetRestSeconds.value = _restSeconds.value + deltaSeconds
        } else {
            val newTarget = (_targetRestSeconds.value + deltaSeconds).coerceAtLeast(10L)
            _targetRestSeconds.value = newTarget
        }
        updateWorkoutNotification()
    }

    fun resetRestTimer() {
        _restSeconds.value = 0L
        _targetRestSeconds.value = _defaultRestSeconds.value
        updateWorkoutNotification()
    }

    fun triggerVibratePattern() {
        try {
            val ctx = context ?: return
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val pattern = longArrayOf(0, 350, 200, 350)
                    val amplitudes = intArrayOf(0, 255, 0, 255)
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, amplitudes, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 350, 200, 350), -1)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GymViewModel", "triggerVibratePattern failed", e)
        }
    }

    fun startWorkoutNotification() {
        try {
            val ctx = context ?: return
            if (!_isWorkoutNotificationEnabled.value) return
            val session = activeSession.value ?: return
            WorkoutNotificationService.start(ctx, session.title, session.startTime)
        } catch (e: Exception) {
            android.util.Log.e("GymViewModel", "startWorkoutNotification failed", e)
        }
    }

    fun updateWorkoutNotification() {
        try {
            val ctx = context ?: return
            if (!_isWorkoutNotificationEnabled.value) return
            val session = activeSession.value ?: return
            val isResting = !_isPerformingSet.value
            val isCountdown = _restTimerMode.value == RestTimerMode.COUNTDOWN
            val remaining = (_targetRestSeconds.value - _restSeconds.value).coerceAtLeast(0L)
            WorkoutNotificationService.updateRest(
                context = ctx,
                isResting = isResting,
                restSeconds = _restSeconds.value,
                title = session.title,
                isCountdown = isCountdown,
                remainingSeconds = remaining
            )
        } catch (e: Exception) {
            android.util.Log.e("GymViewModel", "updateWorkoutNotification failed", e)
        }
    }

    fun stopWorkoutNotification() {
        try {
            val ctx = context ?: return
            WorkoutNotificationService.stop(ctx)
        } catch (e: Exception) {
            android.util.Log.e("GymViewModel", "stopWorkoutNotification failed", e)
        }
    }

    fun renameActiveSession(newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            activeSession.value?.let { session ->
                gymDao.updateSession(session.copy(title = trimmed))
                if (_isWorkoutNotificationEnabled.value) {
                    val ctx = context ?: return@launch
                    val isResting = !_isPerformingSet.value
                    val isCountdown = _restTimerMode.value == RestTimerMode.COUNTDOWN
                    val remaining = (_targetRestSeconds.value - _restSeconds.value).coerceAtLeast(0L)
                    WorkoutNotificationService.updateRest(
                        context = ctx,
                        isResting = isResting,
                        restSeconds = _restSeconds.value,
                        title = trimmed,
                        isCountdown = isCountdown,
                        remainingSeconds = remaining
                    )
                }
            }
        }
    }

    // Свернута ли тренировка в фон (позволяет пользоваться вкладками навигации)
    private val _isWorkoutMinimized = MutableStateFlow(false)
    val isWorkoutMinimized: StateFlow<Boolean> = _isWorkoutMinimized.asStateFlow()

    fun minimizeWorkout() {
        _isWorkoutMinimized.value = true
        if (_currentTab.value == ScreenTab.WORKOUT) {
            _currentTab.value = ScreenTab.TEMPLATES
        }
    }

    fun maximizeWorkout() {
        _isWorkoutMinimized.value = false
        _currentTab.value = ScreenTab.WORKOUT
    }

    // Все фишки каталога для шторок в базе упражнений
    private val _allVariations = MutableStateFlow<List<ExerciseVariation>>(emptyList())
    val allVariations: StateFlow<List<ExerciseVariation>> = _allVariations.asStateFlow()

    fun refreshAllVariations() {
        viewModelScope.launch {
            _allVariations.value = gymDao.getAllVariations()
        }
    }

    // --- ДАННЫЕ ИЗ БАЗЫ ---
    val muscleGroups: StateFlow<List<MuscleGroup>> = gymDao.getAllMuscleGroups()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val exercises: StateFlow<List<Exercise>> = gymDao.getAllExercises()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val activeSession: StateFlow<WorkoutSession?> = gymDao.getActiveSession()
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val completedSessions: StateFlow<List<WorkoutSession>> = gymDao.getCompletedSessions()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val folders: StateFlow<List<ProgramFolder>> = gymDao.getAllFolders()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val templates: StateFlow<List<WorkoutTemplate>> = gymDao.getAllTemplates()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Подходы текущей сессии
    private val _activeSessionSets = MutableStateFlow<List<WorkoutSet>>(emptyList())
    val activeSessionSets: StateFlow<List<WorkoutSet>> = _activeSessionSets.asStateFlow()

    // --- РОАДМАП ТРЕНИРОВКИ ---
    private val _workoutPlan = MutableStateFlow<List<Exercise>>(emptyList())
    val workoutPlan: StateFlow<List<Exercise>> = _workoutPlan.asStateFlow()

    fun moveExerciseInPlan(fromIndex: Int, toIndex: Int) {
        val current = _workoutPlan.value.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices) return
        val item = current.removeAt(fromIndex)
        current.add(toIndex, item)
        _workoutPlan.value = current
    }

    // --- РЕЖИМ ФОКУСА НА УПРАЖНЕНИИ ---
    private val _isInExerciseFocus = MutableStateFlow(false)
    val isInExerciseFocus: StateFlow<Boolean> = _isInExerciseFocus.asStateFlow()

    private val _selectedExercise = MutableStateFlow<Exercise?>(null)
    val selectedExercise: StateFlow<Exercise?> = _selectedExercise.asStateFlow()

    private val _exerciseVariations = MutableStateFlow<List<ExerciseVariation>>(emptyList())
    val exerciseVariations: StateFlow<List<ExerciseVariation>> = _exerciseVariations.asStateFlow()

    private val _selectedVariation = MutableStateFlow<ExerciseVariation?>(null)
    val selectedVariation: StateFlow<ExerciseVariation?> = _selectedVariation.asStateFlow()

    private val _lastSetHint = MutableStateFlow<WorkoutSet?>(null)
    val lastSetHint: StateFlow<WorkoutSet?> = _lastSetHint.asStateFlow()

    // --- СЕКУНДОМЕРЫ И ФАЗЫ (ПОДХОД / ОТДЫХ) ---
    private val _workoutSeconds = MutableStateFlow(0L)
    val workoutSeconds: StateFlow<Long> = _workoutSeconds.asStateFlow()

    // Секундомеры для каждого упражнения (не сбрасываются при выходе в роадмап!)
    private val exerciseDurationMap = mutableMapOf<Long, Long>()
    private val _currentExerciseSeconds = MutableStateFlow(0L)
    val currentExerciseSeconds: StateFlow<Long> = _currentExerciseSeconds.asStateFlow()

    private val _restSeconds = MutableStateFlow(0L)
    val restSeconds: StateFlow<Long> = _restSeconds.asStateFlow()

    private val _isPerformingSet = MutableStateFlow(false)
    val isPerformingSet: StateFlow<Boolean> = _isPerformingSet.asStateFlow()

    private var tickerJob: Job? = null

    init {
        refreshAllVariations()
        if (_hasPendingCloudBackup.value && FirebaseCloudBackupManager.currentUser() != null) {
            refreshCloudState()
        }
        viewModelScope.launch {
            activeSession.collect { session ->
                if (session != null) {
                    val elapsed = (System.currentTimeMillis() - session.startTime).coerceAtLeast(0L) / 1000L
                    _workoutSeconds.value = elapsed
                    if (tickerJob == null || tickerJob?.isActive != true) {
                        _isWorkoutMinimized.value = _currentTab.value != ScreenTab.WORKOUT
                        startTickers()
                        startWorkoutNotification()
                    }
                    gymDao.getSetsForSession(session.id).collect { sets ->
                        _activeSessionSets.value = sets
                        val existingPlanIds = _workoutPlan.value.map { it.id }.toSet()
                        val newExerciseIds = sets.map { it.exerciseId }.distinct().filter { !existingPlanIds.contains(it) }
                        if (newExerciseIds.isNotEmpty()) {
                            val newExercises = exercises.value.filter { newExerciseIds.contains(it.id) }
                            _workoutPlan.value = _workoutPlan.value + newExercises
                        }
                    }
                } else {
                    _activeSessionSets.value = emptyList()
                    _workoutPlan.value = emptyList()
                    _isWorkoutMinimized.value = false
                    stopTickers()
                    stopWorkoutNotification()
                }
            }
        }
    }

    private fun startTickers() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val session = activeSession.value
                if (session != null) {
                    _workoutSeconds.value = (System.currentTimeMillis() - session.startTime) / 1000L

                    // Секундомер упражнения тикает непрерывно в фоне, даже если открыт роадмап
                    val curEx = _selectedExercise.value
                    if (curEx != null) {
                        val currentExTime = (exerciseDurationMap[curEx.id] ?: 0L) + 1
                        exerciseDurationMap[curEx.id] = currentExTime
                        _currentExerciseSeconds.value = currentExTime
                    }

                    // Секундомер отдыха тикает непрерывно в фоне
                    if (!_isPerformingSet.value) {
                        _restSeconds.value += 1
                        if (_restTimerMode.value == RestTimerMode.COUNTDOWN && _restSeconds.value == _targetRestSeconds.value) {
                            triggerVibratePattern()
                        }
                        if (_isWorkoutNotificationEnabled.value && (_restSeconds.value % 2 == 0L || (_restTimerMode.value == RestTimerMode.COUNTDOWN && _restSeconds.value == _targetRestSeconds.value))) {
                            updateWorkoutNotification()
                        }
                    }
                }

            }
        }
    }

    private fun stopTickers() {
        tickerJob?.cancel()
        _workoutSeconds.value = 0L
        _currentExerciseSeconds.value = 0L
        exerciseDurationMap.clear()
        _restSeconds.value = 0L
        _targetRestSeconds.value = _defaultRestSeconds.value
        _isPerformingSet.value = false
    }

    // --- РОАДМАП ТРЕНИРОВКИ ---

    fun addExerciseToPlan(exercise: Exercise) {
        if (!_workoutPlan.value.any { it.id == exercise.id }) {
            _workoutPlan.value = _workoutPlan.value + exercise
        }
    }

    fun addExercisesToPlan(exercisesToAdd: List<Exercise>) {
        val currentPlan = _workoutPlan.value.toMutableList()
        val currentIds = currentPlan.map { it.id }.toSet()
        val toAdd = exercisesToAdd.filter { !currentIds.contains(it.id) }
        if (toAdd.isNotEmpty()) {
            currentPlan.addAll(toAdd)
            _workoutPlan.value = currentPlan
        }
    }

    fun createCustomExercise(name: String, muscleGroupId: Long, onCreated: (Exercise) -> Unit) {
        viewModelScope.launch {
            val ex = Exercise(
                name = name.trim(),
                muscleGroupId = muscleGroupId,
                notes = "",
                icon = "dumbbell"
            )
            val id = gymDao.insertExercise(ex)
            val created = ex.copy(id = id)
            onCreated(created)
        }
    }

    fun removeExerciseFromPlan(exercise: Exercise) {
        _workoutPlan.value = _workoutPlan.value.filter { it.id != exercise.id }
        if (_selectedExercise.value?.id == exercise.id) {
            exitExerciseFocus()
        }
    }

    fun moveExerciseUp(index: Int) {
        if (index > 0 && index < _workoutPlan.value.size) {
            val list = _workoutPlan.value.toMutableList()
            val item = list.removeAt(index)
            list.add(index - 1, item)
            _workoutPlan.value = list
        }
    }

    fun moveExerciseDown(index: Int) {
        if (index >= 0 && index < _workoutPlan.value.size - 1) {
            val list = _workoutPlan.value.toMutableList()
            val item = list.removeAt(index)
            list.add(index + 1, item)
            _workoutPlan.value = list
        }
    }

    fun replaceExerciseInPlan(oldExercise: Exercise, newExercise: Exercise) {
        val list = _workoutPlan.value.toMutableList()
        val idx = list.indexOfFirst { it.id == oldExercise.id }
        if (idx != -1) {
            list[idx] = newExercise
            _workoutPlan.value = list
            if (_selectedExercise.value?.id == oldExercise.id) {
                enterExerciseFocus(newExercise)
            }
        }
    }

    // --- ФОКУС НА УПРАЖНЕНИИ ---

    fun enterExerciseFocus(exercise: Exercise) {
        _selectedExercise.value = exercise
        _isInExerciseFocus.value = true
        _currentExerciseSeconds.value = exerciseDurationMap[exercise.id] ?: 0L

        addExerciseToPlan(exercise)

        viewModelScope.launch {
            val variations = gymDao.getVariationsList(exercise.id)
            _exerciseVariations.value = variations
            _selectedVariation.value = variations.firstOrNull()
            updateLastSetHint(exercise.id, _selectedVariation.value?.id)
        }
    }

    fun exitExerciseFocus() {
        _isInExerciseFocus.value = false
    }

    fun goToNextExercise() {
        // При переходе к следующему упражнению выключается отдых
        _restSeconds.value = 0L
        _targetRestSeconds.value = _defaultRestSeconds.value
        _isPerformingSet.value = false

        val plan = _workoutPlan.value
        val currentIndex = plan.indexOfFirst { it.id == _selectedExercise.value?.id }
        if (currentIndex != -1 && currentIndex < plan.size - 1) {
            enterExerciseFocus(plan[currentIndex + 1])
        } else {
            exitExerciseFocus()
        }
    }

    fun selectVariation(variation: ExerciseVariation?) {
        _selectedVariation.value = variation
        _selectedExercise.value?.let { ex ->
            updateLastSetHint(ex.id, variation?.id)
        }
    }

    private fun updateLastSetHint(exerciseId: Long, variationId: Long?) {
        viewModelScope.launch {
            val currentSessionId = activeSession.value?.id ?: 0L
            _lastSetHint.value = gymDao.getLastSetForVariation(exerciseId, variationId, currentSessionId)
        }
    }

    suspend fun loadExerciseHistory(exerciseId: Long, variationId: Long?): List<ExerciseHistoryDay> {
        return gymDao.getExerciseHistory(exerciseId, variationId)
    }

    // --- ФАЗЫ ПОДХОДОВ И ТАЙМЕРЫ ---

    fun startSet() {
        _isPerformingSet.value = true
        _restSeconds.value = 0L
        updateWorkoutNotification()
    }

    fun recordSetAndStartRest(
        weight: Float,
        reps: Int,
        tags: List<String> = emptyList(),
        intensity: String = "",
        notes: String = "",
        variationId: Long? = selectedVariation.value?.id
    ) {
        val session = activeSession.value ?: return
        val exercise = selectedExercise.value ?: return

        viewModelScope.launch {
            if (variationId != _selectedVariation.value?.id) {
                _selectedVariation.value = exerciseVariations.value.find { it.id == variationId }
            }
            val existingSets = _activeSessionSets.value.filter { it.exerciseId == exercise.id }
            val nextSetNumber = existingSets.size + 1
            val newSet = WorkoutSet(
                sessionId = session.id,
                exerciseId = exercise.id,
                variationId = variationId,
                setNumber = nextSetNumber,
                weightKg = weight,
                reps = reps,
                tags = tags.joinToString(", "),
                intensityStatus = intensity,
                notes = notes,
                isCompleted = true
            )
            gymDao.insertSet(newSet)
            updateLastSetHint(exercise.id, variationId)

            _isPerformingSet.value = false
            _restSeconds.value = 0L
            _targetRestSeconds.value = _defaultRestSeconds.value
            updateWorkoutNotification()
        }
    }

    fun deleteSet(set: WorkoutSet) {
        viewModelScope.launch {
            gymDao.deleteSet(set)
        }
    }

    // --- СЕССИИ ТРЕНИРОВОК ---

    fun startLiveWorkout(title: String = "Тренировка") {
        viewModelScope.launch {
            gymDao.createSession(title = title, startTime = System.currentTimeMillis())
            _workoutPlan.value = emptyList()
            _isInExerciseFocus.value = false
            _isWorkoutMinimized.value = false
            _currentTab.value = ScreenTab.WORKOUT
            startTickers()
        }
    }

    fun startWorkoutFromTemplate(template: WorkoutTemplate) {
        viewModelScope.launch {
            gymDao.createSession(title = template.name, startTime = System.currentTimeMillis())
            val items = gymDao.getTemplateItems(template.id)
            val planExercises = items.mapNotNull { item ->
                exercises.value.find { it.id == item.exerciseId }
            }
            _workoutPlan.value = planExercises
            _isInExerciseFocus.value = false
            _isWorkoutMinimized.value = false
            _currentTab.value = ScreenTab.WORKOUT
            startTickers()
        }
    }

    fun recordPastWorkout(title: String, startTime: Long, endTime: Long, notes: String, sets: List<WorkoutSet>) {
        viewModelScope.launch {
            val sessionId = gymDao.createSession(
                title = title.ifBlank { "Прошедшая тренировка" },
                startTime = startTime,
                endTime = endTime,
                notes = notes
            )
            sets.forEach { set ->
                gymDao.insertSet(set.copy(sessionId = sessionId, isCompleted = true))
            }
            _currentTab.value = ScreenTab.HISTORY
            context?.let { ctx ->
                GymBackupManager.saveAutoBackup(ctx, gymDao)
            }
            markPendingCloudBackupAndSync()
        }
    }

    fun finishWorkout(notes: String = "") {
        viewModelScope.launch {
            activeSession.value?.let { session ->
                gymDao.updateSession(
                    session.copy(
                        endTime = System.currentTimeMillis(),
                        notes = notes.ifBlank { session.notes }
                    )
                )
                stopTickers()
                _selectedExercise.value = null
                _selectedVariation.value = null
                _lastSetHint.value = null
                _isInExerciseFocus.value = false
                _workoutPlan.value = emptyList()
                _currentTab.value = ScreenTab.HISTORY
                context?.let { ctx ->
                    GymBackupManager.saveAutoBackup(ctx, gymDao)
                }
                markPendingCloudBackupAndSync()
            }
        }
    }

    fun updateSessionDetails(sessionId: Long, title: String, notes: String, startTime: Long, endTime: Long?) {
        viewModelScope.launch {
            gymDao.updateSessionDetails(sessionId, title, notes, startTime, endTime)
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            gymDao.deleteSession(sessionId)
        }
    }

    suspend fun getSetsForHistorySession(sessionId: Long): List<WorkoutSet> {
        return gymDao.getSetsForSessionSync(sessionId)
    }

    // --- КАТАЛОГ: ГРУППЫ, УПРАЖНЕНИЯ, ФИШКИ ---

    fun addMuscleGroup(name: String) {
        viewModelScope.launch {
            gymDao.insertMuscleGroup(name)
        }
    }

    fun addExerciseSimple(name: String, muscleGroupId: Long) {
        viewModelScope.launch {
            gymDao.insertExercise(
                Exercise(name = name.trim(), muscleGroupId = muscleGroupId, notes = "")
            )
        }
    }

    fun updateExerciseNotes(exercise: Exercise, newNotes: String) {
        viewModelScope.launch {
            gymDao.updateExercise(exercise.copy(notes = newNotes))
            if (_selectedExercise.value?.id == exercise.id) {
                _selectedExercise.value = exercise.copy(notes = newNotes)
            }
        }
    }

    fun addVariationToExercise(exerciseId: Long, name: String) {
        viewModelScope.launch {
            gymDao.insertVariation(ExerciseVariation(exerciseId = exerciseId, name = name.trim()))
            if (_selectedExercise.value?.id == exerciseId) {
                val variations = gymDao.getVariationsList(exerciseId)
                _exerciseVariations.value = variations
            }
            refreshAllVariations()
        }
    }

    fun renameVariation(id: Long, newName: String, exerciseId: Long) {
        viewModelScope.launch {
            gymDao.updateVariationName(id, newName.trim())
            if (_selectedExercise.value?.id == exerciseId) {
                val variations = gymDao.getVariationsList(exerciseId)
                _exerciseVariations.value = variations
            }
            refreshAllVariations()
        }
    }

    fun deleteVariation(id: Long, exerciseId: Long) {
        viewModelScope.launch {
            gymDao.deleteVariation(id)
            if (_selectedExercise.value?.id == exerciseId) {
                val variations = gymDao.getVariationsList(exerciseId)
                _exerciseVariations.value = variations
            }
            refreshAllVariations()
        }
    }

    fun updateExerciseFull(exerciseId: Long, name: String, notes: String, icon: String, muscleGroupId: Long) {
        viewModelScope.launch {
            val updated = Exercise(
                id = exerciseId,
                name = name.trim(),
                notes = notes.trim(),
                icon = icon,
                muscleGroupId = muscleGroupId
            )
            gymDao.updateExercise(updated)
            if (_selectedExercise.value?.id == exerciseId) {
                _selectedExercise.value = updated
            }
        }
    }

    fun deleteExercise(id: Long) {
        viewModelScope.launch {
            gymDao.deleteExercise(id)
            if (_selectedExercise.value?.id == id) {
                _selectedExercise.value = null
            }
        }
    }

    // --- ПАПКИ И ПРОГРАММЫ (СПЛИТЫ) ---

    fun createFolder(name: String, description: String = "") {
        viewModelScope.launch {
            gymDao.insertFolder(name, description)
        }
    }

    fun updateFolder(folderId: Long, name: String, description: String = "") {
        viewModelScope.launch {
            gymDao.updateFolder(folderId, name, description)
        }
    }

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            gymDao.deleteFolder(folderId)
        }
    }

    fun createTemplate(name: String, description: String, folderId: Long?, items: List<WorkoutTemplateItem>) {
        viewModelScope.launch {
            gymDao.createTemplate(name, description, folderId, items)
        }
    }

    suspend fun getTemplateItems(templateId: Long): List<WorkoutTemplateItem> {
        return gymDao.getTemplateItems(templateId)
    }

    fun addExerciseToTemplate(templateId: Long, exerciseId: Long, variationId: Long?, targetSets: Int = 3) {
        viewModelScope.launch {
            gymDao.addExerciseToTemplate(templateId, exerciseId, variationId, targetSets)
        }
    }

    fun removeExerciseFromTemplate(templateId: Long, exerciseId: Long) {
        viewModelScope.launch {
            gymDao.removeExerciseFromTemplate(templateId, exerciseId)
        }
    }

    fun deleteTemplate(templateId: Long) {
        viewModelScope.launch {
            gymDao.deleteTemplate(templateId)
        }
    }

    fun updateTemplate(templateId: Long, name: String, description: String = "") {
        viewModelScope.launch {
            gymDao.updateTemplate(templateId, name, description)
        }
    }

    fun moveExerciseInTemplate(templateId: Long, items: List<WorkoutTemplateItem>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in items.indices || toIndex !in items.indices) return
        val mutable = items.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        viewModelScope.launch {
            gymDao.reorderTemplateItems(templateId, mutable)
        }
    }

    // --- ПОДХОДЫ: ОБНОВЛЕНИЕ И СИНХРОНИЗАЦИЯ ---

    fun updateSet(set: WorkoutSet) {
        viewModelScope.launch {
            gymDao.updateSet(set)
        }
    }

    suspend fun updateSetSync(set: WorkoutSet) {
        gymDao.updateSet(set)
    }

    suspend fun deleteSetSync(set: WorkoutSet) {
        gymDao.deleteSet(set)
    }

    suspend fun getVariationsForExerciseSync(exerciseId: Long): List<ExerciseVariation> {
        return gymDao.getVariationsList(exerciseId)
    }

    // --- РЕЗЕРВНОЕ КОПИРОВАНИЕ И ВОССТАНОВЛЕНИЕ (BACKUP & RESTORE) ---

    suspend fun createFullBackup(): String {
        return GymBackupManager.createFullBackupJson(gymDao, context)
    }

    private fun setPendingCloudBackup(pending: Boolean) {
        _hasPendingCloudBackup.value = pending
        appPrefs?.edit()?.putBoolean("pending_cloud_backup", pending)?.apply()
    }

    private fun markPendingCloudBackupAndSync() {
        if (FirebaseCloudBackupManager.currentUser() == null) return
        setPendingCloudBackup(true)
        viewModelScope.launch {
            runCatching { backupToCloud(forceOverwrite = false) }
        }
    }

    private fun reloadSettingsFromPrefs() {
        _themeColor.value = AppThemeColor.fromId(
            themePrefs?.getString("theme_color_id", AppThemeColor.NEON_GREEN.id)
        )
        _appLanguage.value = AppLanguage.fromCode(
            appPrefs?.getString("app_language_code", AppLanguage.RUSSIAN.code) ?: "ru"
        )
        _isWorkoutNotificationEnabled.value =
            appPrefs?.getBoolean("workout_notification_enabled", true) ?: true
        _isSetTagsEnabled.value =
            appPrefs?.getBoolean("is_set_tags_enabled", true) ?: true
        _availableFeelings.value =
            appPrefs?.getString("available_feelings_csv", null)
                ?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
                ?: defaultFeelingsList
        _availableTags.value =
            appPrefs?.getString("available_tags_csv", null)
                ?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }
                ?: defaultTagsList
        _quickWeightStepsVariant.value = QuickWeightStepVariant.fromId(
            appPrefs?.getString("quick_weight_steps_variant", QuickWeightStepVariant.STANDARD.id)
        )
        _restTimerMode.value = RestTimerMode.fromId(
            appPrefs?.getString("rest_timer_mode", RestTimerMode.STOPWATCH.id)
        )
        val savedRest = appPrefs?.getLong("default_rest_seconds", 60L) ?: 60L
        _defaultRestSeconds.value = savedRest
        _targetRestSeconds.value = savedRest
    }

    fun refreshCloudState() {
        val user = FirebaseCloudBackupManager.currentUser()
        _cloudUser.value = user
        if (user != null) {
            viewModelScope.launch {
                if (_hasPendingCloudBackup.value) {
                    backupToCloud(forceOverwrite = false)
                }
                val meta = FirebaseCloudBackupManager.fetchBackupMeta().getOrNull()
                _cloudLastBackupMeta.value = meta
                _cloudLastBackupTime.value = meta?.updatedAt
                _cloudBackupHistory.value = FirebaseCloudBackupManager.fetchBackupHistory().getOrDefault(emptyList())
            }
        } else {
            _cloudLastBackupMeta.value = null
            _cloudLastBackupTime.value = null
            _cloudBackupHistory.value = emptyList()
        }
    }

    suspend fun signInWithGoogle(activityContext: Context, webClientId: String): Result<CloudUser> {
        _isCloudSyncing.value = true
        return try {
            val res = FirebaseCloudBackupManager.signInWithGoogle(activityContext, webClientId)
            res.onSuccess { user ->
                _cloudUser.value = user
                val meta = FirebaseCloudBackupManager.fetchBackupMeta().getOrNull()
                _cloudLastBackupMeta.value = meta
                _cloudLastBackupTime.value = meta?.updatedAt
                _cloudBackupHistory.value = FirebaseCloudBackupManager.fetchBackupHistory().getOrDefault(emptyList())
            }
            res
        } finally {
            _isCloudSyncing.value = false
        }
    }

    fun signOutCloud() {
        FirebaseCloudBackupManager.signOut()
        _cloudUser.value = null
        _cloudLastBackupMeta.value = null
        _cloudLastBackupTime.value = null
        _cloudBackupHistory.value = emptyList()
        setPendingCloudBackup(false)
    }

    suspend fun backupToCloud(forceOverwrite: Boolean = false): CloudUploadResult {
        _isCloudSyncing.value = true
        return try {
            val sessionsCount = withContext(Dispatchers.IO) { gymDao.getAllSessionsSync().size }
            val setsCount = withContext(Dispatchers.IO) { gymDao.getAllSets().size }
            val json = createFullBackup()
            val res = FirebaseCloudBackupManager.uploadBackup(
                json = json,
                sessionsCount = sessionsCount,
                setsCount = setsCount,
                forceOverwrite = forceOverwrite
            )
            when (res) {
                is CloudUploadResult.Success -> {
                    setPendingCloudBackup(false)
                    _cloudLastBackupTime.value = res.updatedAt
                    _cloudLastBackupMeta.value = FirebaseCloudBackupManager.fetchBackupMeta().getOrNull()
                    _cloudBackupHistory.value = FirebaseCloudBackupManager.fetchBackupHistory().getOrDefault(emptyList())
                }
                is CloudUploadResult.BlockedByRicherCloud -> {
                    // Оставляем локальные данные и не перезаписываем более полное облако
                }
                is CloudUploadResult.Failure -> {
                    setPendingCloudBackup(true)
                }
            }
            res
        } finally {
            _isCloudSyncing.value = false
        }
    }

    suspend fun downloadCloudBackupJson(snapshotId: String? = null): Result<String> {
        _isCloudSyncing.value = true
        return try {
            FirebaseCloudBackupManager.downloadBackupJson(snapshotId)
        } finally {
            _isCloudSyncing.value = false
        }
    }

    suspend fun loadProgressSnapshot(): ProgressSnapshot = withContext(Dispatchers.IO) {
        val sessions = gymDao.getAllSessionsSync()
            .filter { it.endTime != null }
            .sortedBy { it.startTime }
        val sets = gymDao.getAllSets()
        val exercisesList = gymDao.getAllExercisesSync()
        val groups = gymDao.getAllMuscleGroupsSync()
        val variationsList = gymDao.getAllVariations()
        ProgressSnapshot(
            sessions = sessions,
            sets = sets,
            exercises = exercisesList,
            muscleGroups = groups,
            variations = variationsList
        )
    }

    suspend fun restoreFromBackup(jsonString: String): Boolean {
        val success = gymDao.restoreDatabaseFromBackup(jsonString)
        if (success) {
            refreshAllVariations()
        }
        return success
    }

    suspend fun getAiExportMarkdown(): String {
        val exercisesList = exercises.value
        val variationsList = gymDao.getAllVariations()
        val sessionsList = completedSessions.value
        val setsList = gymDao.getAllSets()
        return AiExportManager.generateMarkdown(
            sessions = sessionsList,
            allSets = setsList,
            exercises = exercisesList,
            variations = variationsList
        )
    }

    suspend fun getAiExportJson(): String {
        val exercisesList = exercises.value
        val variationsList = gymDao.getAllVariations()
        val sessionsList = completedSessions.value
        val setsList = gymDao.getAllSets()
        return AiExportManager.generateJson(
            sessions = sessionsList,
            allSets = setsList,
            exercises = exercisesList,
            variations = variationsList
        )
    }

    suspend fun exportHistoryMarkdown(): String = getAiExportMarkdown()
    suspend fun exportHistoryJson(): String = getAiExportJson()

    suspend fun exportBackupToUri(uri: android.net.Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val ctx = context ?: return@withContext false
            val json = createFullBackup()
            ctx.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(json.toByteArray(Charsets.UTF_8))
                os.flush()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun restoreBackupFromJson(jsonString: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val success = restoreFromBackup(jsonString)
            if (success) {
                context?.let { ctx ->
                    GymBackupManager.restoreSettingsFromBackupJson(ctx, jsonString)
                    withContext(Dispatchers.Main) {
                        reloadSettingsFromPrefs()
                    }
                }
                Result.success("База данных и настройки успешно восстановлены!")
            } else {
                Result.failure(Exception("Не удалось восстановить базу данных"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addSetToHistorySession(
        sessionId: Long,
        exerciseId: Long,
        weight: Float,
        reps: Int,
        tags: List<String> = emptyList(),
        intensity: String = "",
        notes: String = "",
        variationId: Long? = null
    ) {
        val existing = gymDao.getSetsForSessionSync(sessionId).filter { it.exerciseId == exerciseId }
        val nextSetNum = existing.size + 1
        val set = WorkoutSet(
            sessionId = sessionId,
            exerciseId = exerciseId,
            variationId = variationId,
            setNumber = nextSetNum,
            weightKg = weight,
            reps = reps,
            tags = tags.joinToString(", "),
            intensityStatus = intensity,
            notes = notes,
            isCompleted = true
        )
        gymDao.insertSet(set)
    }
}


class GymViewModelFactory(
    private val gymDao: GymDao,
    private val context: Context? = null
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(GymViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return GymViewModel(gymDao, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
