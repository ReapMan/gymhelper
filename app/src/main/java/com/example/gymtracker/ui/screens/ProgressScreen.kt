package com.example.gymtracker.ui.screens
import com.example.gymtracker.ui.theme.GymText
import com.example.gymtracker.ui.theme.Corners
import com.example.gymtracker.ui.theme.Space
import com.example.gymtracker.ui.theme.GymSize

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.data.model.Exercise
import com.example.gymtracker.data.model.WorkoutSession
import com.example.gymtracker.data.model.WorkoutSet
import com.example.gymtracker.ui.GymViewModel
import com.example.gymtracker.ui.ProgressSnapshot
import com.example.gymtracker.ui.i18n.AppLanguage
import com.example.gymtracker.ui.i18n.LocalAppStrings
import com.example.gymtracker.ui.i18n.localizeMuscleGroupName
import com.example.gymtracker.ui.theme.BackgroundDark
import com.example.gymtracker.ui.theme.BorderDark
import com.example.gymtracker.ui.theme.SecondaryAccent
import com.example.gymtracker.ui.theme.SurfaceDark
import com.example.gymtracker.ui.theme.SurfaceVariantDark
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class ProgressSubSection {
    HUB,
    EXERCISES_PR,
    MUSCLE_VOLUME,
    WORKOUT_COMPARE,
    CALENDAR
}

private enum class ExerciseMetric(val label: String) {
    MAX_WEIGHT("Макс. вес"),
    ONE_RM("1RM (Эпли)"),
    TONNAGE("Тоннаж")
}

private enum class VolumePeriod(val label: String, val days: Int?) {
    DAYS_7("7 дней", 7),
    DAYS_30("30 дней", 30),
    ALL("Всё время", null)
}

@Composable
fun ProgressScreen(
    viewModel: GymViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val appLanguage by viewModel.appLanguage.collectAsState()
    var subSection by remember { mutableStateOf(ProgressSubSection.HUB) }
    var snapshot by remember { mutableStateOf<ProgressSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        isLoading = true
        snapshot = viewModel.loadProgressSnapshot()
        isLoading = false
    }

    BackHandler {
        if (subSection != ProgressSubSection.HUB) {
            subSection = ProgressSubSection.HUB
        } else {
            onBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.small, vertical = Space.tight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (subSection != ProgressSubSection.HUB) {
                        subSection = ProgressSubSection.HUB
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.size(GymSize.touch)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
            }
            Spacer(modifier = Modifier.width(Space.tight))
            Text(
                text = when (subSection) {
                    ProgressSubSection.HUB -> strings.progressTitle
                    ProgressSubSection.EXERCISES_PR -> "Упражнения и рекорды"
                    ProgressSubSection.MUSCLE_VOLUME -> "Объём по мышцам"
                    ProgressSubSection.WORKOUT_COMPARE -> "Сравнение тренировок"
                    ProgressSubSection.CALENDAR -> "Календарь тренировок"
                },
                fontWeight = FontWeight.Bold,
                fontSize = GymText.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            snapshot == null || snapshot!!.sessions.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(Space.section),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${strings.noHistoryTitle}\n${strings.noHistoryDesc}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                val data = snapshot!!
                when (subSection) {
                    ProgressSubSection.HUB -> ProgressHubView(
                        snapshot = data,
                        onSelect = { subSection = it }
                    )
                    ProgressSubSection.EXERCISES_PR -> ExercisesPrView(snapshot = data)
                    ProgressSubSection.MUSCLE_VOLUME -> MuscleVolumeView(snapshot = data)
                    ProgressSubSection.WORKOUT_COMPARE -> WorkoutCompareView(snapshot = data)
                    ProgressSubSection.CALENDAR -> WorkoutCalendarView(snapshot = data, appLanguage = appLanguage)
                }
            }
        }
    }
}

@Composable
private fun ProgressHubView(
    snapshot: ProgressSnapshot,
    onSelect: (ProgressSubSection) -> Unit
) {
    val activeExerciseCount = remember(snapshot) {
        snapshot.sets.map { it.exerciseId }.distinct().size
    }
    val setsLast7Days = remember(snapshot) {
        val cutoff = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        val validSessionIds = snapshot.sessions.filter { it.startTime >= cutoff }.map { it.id }.toSet()
        snapshot.sets.count { it.sessionId in validSessionIds && !isWarmupSet(it) }
    }
    val workoutsThisMonth = remember(snapshot) {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        snapshot.sessions.count { s ->
            cal.timeInMillis = s.startTime
            cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month
        }
    }

    // unslop-anything-ignore unvirtualized-list
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.page),
        verticalArrangement = Arrangement.spacedBy(Space.inset)
    ) {
        ProgressMenuCard(
            title = "Упражнения и рекорды (PR)",
            subtitle = "Упражнений с подходами: $activeExerciseCount · Графики, 1RM, лучший вес",
            icon = Icons.AutoMirrored.Filled.ShowChart,
            tint = MaterialTheme.colorScheme.primary,
            onClick = { onSelect(ProgressSubSection.EXERCISES_PR) }
        )

        ProgressMenuCard(
            title = "Объём по мышцам",
            subtitle = "Рабочих подходов за 7 дней: $setsLast7Days · Баланс по группам",
            icon = Icons.Default.BarChart,
            tint = SecondaryAccent,
            onClick = { onSelect(ProgressSubSection.MUSCLE_VOLUME) }
        )

        ProgressMenuCard(
            title = "Сравнение тренировок",
            subtitle = "Завершённых тренировок: ${snapshot.sessions.size} · Дельта весов и тоннажа",
            icon = Icons.AutoMirrored.Filled.CompareArrows,
            tint = MaterialTheme.colorScheme.primary,
            onClick = { onSelect(ProgressSubSection.WORKOUT_COMPARE) }
        )

        ProgressMenuCard(
            title = "Календарь тренировок",
            subtitle = "Тренировок в этом месяце: $workoutsThisMonth · Активность по дням",
            icon = Icons.Default.CalendarMonth,
            tint = SecondaryAccent,
            onClick = { onSelect(ProgressSubSection.CALENDAR) }
        )
    }
}

@Composable
private fun ProgressMenuCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp),
        shape = Corners.card,
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(Space.page))
                Column {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = GymText.body, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(Space.fine))
                    Text(subtitle, fontSize = GymText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(modifier = Modifier.width(Space.small))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 1. УПРАЖНЕНИЯ, ГРАФИКИ И РЕКОРДЫ (PR)
// -------------------------------------------------------------------------------------------------
private data class ExerciseSessionPoint(
    val session: WorkoutSession,
    val maxWeight: Float,
    val best1Rm: Float,
    val tonnage: Float,
    val bestSet: WorkoutSet
)

@Composable
private fun ExercisesPrView(snapshot: ProgressSnapshot) {
    val strings = LocalAppStrings.current
    val sessionMap = remember(snapshot) { snapshot.sessions.associateBy { it.id } }

    val exercisesWithSets = remember(snapshot) {
        val counts = snapshot.sets.groupingBy { it.exerciseId }.eachCount()
        snapshot.exercises
            .filter { (counts[it.id] ?: 0) > 0 }
            .sortedByDescending { counts[it.id] ?: 0 }
    }

    var searchQuery by remember { mutableStateOf("") }
    val filteredExercises = remember(exercisesWithSets, searchQuery) {
        if (searchQuery.isBlank()) exercisesWithSets
        else exercisesWithSets.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    var selectedExerciseId by remember(exercisesWithSets) {
        mutableStateOf(exercisesWithSets.firstOrNull()?.id)
    }
    var selectedVariationFilter by remember { mutableStateOf<Long?>(null) } // null = все, -1L = стандарт
    var selectedMetric by remember { mutableStateOf(ExerciseMetric.MAX_WEIGHT) }

    val selectedExercise = exercisesWithSets.find { it.id == selectedExerciseId }
    val variationsForSelected = remember(snapshot, selectedExerciseId) {
        snapshot.variations.filter { it.exerciseId == selectedExerciseId }
    }

    val points = remember(snapshot, selectedExerciseId, selectedVariationFilter) {
        val exId = selectedExerciseId ?: return@remember emptyList()
        val relevantSets = snapshot.sets.filter { set ->
            set.exerciseId == exId &&
                sessionMap.containsKey(set.sessionId) &&
                when (selectedVariationFilter) {
                    null -> true
                    -1L -> set.variationId == null
                    else -> set.variationId == selectedVariationFilter
                }
        }
        relevantSets
            .groupBy { it.sessionId }
            .mapNotNull { (sessId, sets) ->
                val sess = sessionMap[sessId] ?: return@mapNotNull null
                val maxW = sets.maxOf { it.weightKg }
                val best1Rm = sets.maxOf { calcEpley1Rm(it.weightKg, it.reps) }
                val tonnage = sets.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
                val bestSet = sets.maxBy { calcEpley1Rm(it.weightKg, it.reps) }
                ExerciseSessionPoint(sess, maxW, best1Rm, tonnage, bestSet)
            }
            .sortedBy { it.session.startTime }
    }

    val dateFormatter = remember { SimpleDateFormat("dd.MM.yy", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Space.page),
        verticalArrangement = Arrangement.spacedBy(Space.inset)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text(strings.searchPlaceholder) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.small)) {
                items(filteredExercises, key = { it.id }) { ex ->
                    FilterChip(
                        selected = ex.id == selectedExerciseId,
                        onClick = {
                            selectedExerciseId = ex.id
                            selectedVariationFilter = null
                        },
                        label = { Text(ex.name) }
                    )
                }
            }
        }

        if (variationsForSelected.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.small)) {
                    item {
                        FilterChip(
                            selected = selectedVariationFilter == null,
                            onClick = { selectedVariationFilter = null },
                            label = { Text("Все") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedVariationFilter == -1L,
                            onClick = { selectedVariationFilter = -1L },
                            label = { Text(strings.standardVariation) }
                        )
                    }
                    items(variationsForSelected, key = { it.id }) { v ->
                        FilterChip(
                            selected = selectedVariationFilter == v.id,
                            onClick = { selectedVariationFilter = v.id },
                            label = { Text(v.name) }
                        )
                    }
                }
            }
        }

        if (selectedExercise == null || points.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Text(
                        text = "По выбранному фильтру пока нет подходов",
                        modifier = Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val prWeight = points.maxOf { it.maxWeight }
            val pr1Rm = points.maxOf { it.best1Rm }
            val bestOverallSet = points.maxBy { it.best1Rm }.bestSet

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Space.small)
                ) {
                    PrStatCard(
                        title = "Лучший вес",
                        value = "${formatWeight(prWeight)} ${strings.kgUnit}",
                        modifier = Modifier.weight(1f)
                    )
                    PrStatCard(
                        title = "Лучший 1RM",
                        value = "${formatWeight(pr1Rm)} ${strings.kgUnit}",
                        modifier = Modifier.weight(1f)
                    )
                    PrStatCard(
                        title = "Лучший сет",
                        value = "${formatWeight(bestOverallSet.weightKg)}×${bestOverallSet.reps}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.small)) {
                    items(ExerciseMetric.entries) { metric ->
                        FilterChip(
                            selected = selectedMetric == metric,
                            onClick = { selectedMetric = metric },
                            label = { Text(metric.label) }
                        )
                    }
                }
            }

            item {
                val values = points.map {
                    when (selectedMetric) {
                        ExerciseMetric.MAX_WEIGHT -> it.maxWeight
                        ExerciseMetric.ONE_RM -> it.best1Rm
                        ExerciseMetric.TONNAGE -> it.tonnage
                    }
                }
                val unit = strings.kgUnit
                val lineColor = MaterialTheme.colorScheme.primary
                val gridColor = BorderDark
                val minVal = values.minOrNull() ?: 0f
                val maxVal = values.maxOrNull() ?: 0f

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.page)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedExercise.name} — ${selectedMetric.label}",
                                fontWeight = FontWeight.Bold,
                                fontSize = GymText.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "макс: ${formatWeight(maxVal)} $unit",
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(modifier = Modifier.height(Space.inset))

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        ) {
                            val padX = 12.dp.toPx()
                            val padY = 12.dp.toPx()
                            val w = (size.width - padX * 2).coerceAtLeast(1f)
                            val h = (size.height - padY * 2).coerceAtLeast(1f)

                            // 3 горизонтальные линии сетки
                            for (i in 0..2) {
                                val y = padY + h * (i / 2f)
                                drawLine(
                                    color = gridColor,
                                    start = Offset(padX, y),
                                    end = Offset(size.width - padX, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            val range = (maxVal - minVal).takeIf { it > 0.01f } ?: 1f
                            val coords = values.mapIndexed { idx, v ->
                                val x = if (values.size == 1) padX + w / 2f else padX + w * (idx.toFloat() / (values.size - 1))
                                val norm = if (values.size == 1 || maxVal == minVal) 0.5f else (v - minVal) / range
                                val y = padY + h * (1f - norm)
                                Offset(x, y)
                            }

                            if (coords.size >= 2) {
                                val path = Path().apply {
                                    moveTo(coords.first().x, coords.first().y)
                                    for (i in 1 until coords.size) {
                                        lineTo(coords[i].x, coords[i].y)
                                    }
                                }
                                drawPath(
                                    path = path,
                                    color = lineColor,
                                    style = Stroke(
                                        width = 3.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }

                            coords.forEach { pt ->
                                drawCircle(
                                    color = lineColor,
                                    radius = 4.5.dp.toPx(),
                                    center = pt
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(Space.small))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dateFormatter.format(Date(points.first().session.startTime)),
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "мин: ${formatWeight(minVal)} $unit",
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = dateFormatter.format(Date(points.last().session.startTime)),
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(points.asReversed(), key = { it.session.id }) { point ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.control,
                    colors = CardDefaults.cardColors(containerColor = SurfaceVariantDark)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.page, vertical = Space.inset),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dateFormatter.format(Date(point.session.startTime)),
                                fontWeight = FontWeight.Bold,
                                fontSize = GymText.label
                            )
                            Text(
                                text = point.session.title.ifBlank { strings.defaultWorkoutTitle },
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "макс ${formatWeight(point.maxWeight)} ${strings.kgUnit} · 1RM ${formatWeight(point.best1Rm)}",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = GymText.label,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "лучший ${formatWeight(point.bestSet.weightKg)}×${point.bestSet.reps} · тоннаж ${formatWeight(point.tonnage)} ${strings.kgUnit}",
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrStatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = Corners.control,
        colors = CardDefaults.cardColors(containerColor = SurfaceDark)
    ) {
        Column(modifier = Modifier.padding(Space.inset)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(Space.tight))
                Text(
                    text = title,
                    fontSize = GymText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(Space.tight))
            Text(
                text = value,
                fontWeight = FontWeight.Bold,
                fontSize = GymText.body,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 2. ОБЪЁМ ПО ГРУППАМ МЫШЦ
// -------------------------------------------------------------------------------------------------
private data class MuscleVolumeItem(
    val groupId: Long,
    val name: String,
    val workingSets: Int,
    val tonnage: Float
)

@Composable
private fun MuscleVolumeView(snapshot: ProgressSnapshot) {
    val strings = LocalAppStrings.current
    var period by remember { mutableStateOf(VolumePeriod.DAYS_7) }

    val exerciseMap = remember(snapshot) { snapshot.exercises.associateBy { it.id } }
    val groupMap = remember(snapshot) { snapshot.muscleGroups.associateBy { it.id } }

    val stats = remember(snapshot, period, strings) {
        val cutoff = period.days?.let { System.currentTimeMillis() - it.toLong() * 24 * 60 * 60 * 1000 } ?: 0L
        val periodSessions = snapshot.sessions.filter { it.startTime >= cutoff }
        val periodSessionIds = periodSessions.map { it.id }.toSet()
        val workingSets = snapshot.sets.filter { it.sessionId in periodSessionIds && !isWarmupSet(it) }

        val grouped = workingSets.groupBy { set ->
            exerciseMap[set.exerciseId]?.muscleGroupId ?: -1L
        }
        val items = grouped.map { (mgId, sets) ->
            val rawName = groupMap[mgId]?.name ?: strings.mgOther
            MuscleVolumeItem(
                groupId = mgId,
                name = localizeMuscleGroupName(rawName, strings),
                workingSets = sets.size,
                tonnage = sets.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
            )
        }.sortedByDescending { it.workingSets }

        Triple(periodSessions.size, workingSets.size, items)
    }

    val (sessionsCount, totalWorkingSets, items) = stats
    val maxSets = (items.maxOfOrNull { it.workingSets } ?: 1).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Space.page),
        verticalArrangement = Arrangement.spacedBy(Space.inset)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(Space.small)) {
                items(VolumePeriod.entries) { p ->
                    FilterChip(
                        selected = period == p,
                        onClick = { period = p },
                        label = { Text(p.label) }
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Corners.card,
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Column(modifier = Modifier.padding(Space.page)) {
                    Text(
                        text = "Тренировок: $sessionsCount · Рабочих подходов: $totalWorkingSets",
                        fontWeight = FontWeight.Bold,
                        fontSize = GymText.body
                    )
                    Spacer(modifier = Modifier.height(Space.tight))
                    Text(
                        text = "Разминочные подходы исключены из подсчёта",
                        fontSize = GymText.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Text(
                    text = "За выбранный период рабочих подходов нет",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(items, key = { it.groupId }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.page),
                        verticalArrangement = Arrangement.spacedBy(Space.tight)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.name, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                            Text(
                                text = "${item.workingSets} подх. · ${formatWeight(item.tonnage)} ${strings.kgUnit}",
                                fontSize = GymText.label,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { item.workingSets.toFloat() / maxSets.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            trackColor = SurfaceVariantDark
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 3. СРАВНЕНИЕ ТРЕНИРОВОК С ПРЕДЫДУЩЕЙ АНАЛОГИЧНОЙ
// -------------------------------------------------------------------------------------------------
private data class ExerciseWeightDelta(
    val name: String,
    val prevMax: Float,
    val currMax: Float
)

private data class WorkoutComparisonItem(
    val session: WorkoutSession,
    val tonnage: Float,
    val prevSession: WorkoutSession?,
    val prevTonnage: Float?,
    val exerciseDeltas: List<ExerciseWeightDelta>
)

@Composable
private fun WorkoutCompareView(snapshot: ProgressSnapshot) {
    val strings = LocalAppStrings.current
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }

    val comparisons = remember(snapshot) {
        val exerciseMap = snapshot.exercises.associateBy { it.id }
        val setsBySession = snapshot.sets.groupBy { it.sessionId }
        val sortedSessions = snapshot.sessions.sortedBy { it.startTime }

        sortedSessions.mapIndexed { idx, session ->
            val currSets = setsBySession[session.id].orEmpty()
            val currTonnage = currSets.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
            val currExercises = currSets.map { it.exerciseId }.toSet()

            // Ищем ближайшую предыдущую тренировку с хотя бы одним общим упражнением
            var matchedPrev: WorkoutSession? = null
            var prevSets: List<WorkoutSet> = emptyList()
            for (j in idx - 1 downTo 0) {
                val candidate = sortedSessions[j]
                val candSets = setsBySession[candidate.id].orEmpty()
                if (candSets.any { it.exerciseId in currExercises }) {
                    matchedPrev = candidate
                    prevSets = candSets
                    break
                }
            }

            val prevTonnage = matchedPrev?.let {
                prevSets.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
            }

            val deltas = if (matchedPrev != null) {
                currExercises.mapNotNull { exId ->
                    val prevMax = prevSets.filter { it.exerciseId == exId }.maxOfOrNull { it.weightKg } ?: return@mapNotNull null
                    val currMax = currSets.filter { it.exerciseId == exId }.maxOfOrNull { it.weightKg } ?: return@mapNotNull null
                    val name = exerciseMap[exId]?.name ?: return@mapNotNull null
                    ExerciseWeightDelta(name, prevMax, currMax)
                }
            } else emptyList()

            WorkoutComparisonItem(
                session = session,
                tonnage = currTonnage,
                prevSession = matchedPrev,
                prevTonnage = prevTonnage,
                exerciseDeltas = deltas
            )
        }.asReversed()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Space.page),
        verticalArrangement = Arrangement.spacedBy(Space.inset)
    ) {
        items(comparisons, key = { it.session.id }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = Corners.card,
                colors = CardDefaults.cardColors(containerColor = SurfaceDark)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Space.page),
                    verticalArrangement = Arrangement.spacedBy(Space.tight)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.session.title.ifBlank { strings.defaultWorkoutTitle },
                            fontWeight = FontWeight.Bold,
                            fontSize = GymText.body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(Space.small))
                        Text(
                            text = dateFormatter.format(Date(item.session.startTime)),
                            fontSize = GymText.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Тоннаж: ${formatWeight(item.tonnage)} ${strings.kgUnit}",
                            fontSize = GymText.label,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (item.prevTonnage != null && item.prevTonnage > 0f) {
                            val diff = item.tonnage - item.prevTonnage
                            val pct = ((diff / item.prevTonnage) * 100f).roundToInt()
                            val sign = if (diff > 0) "+" else ""
                            val color = when {
                                diff > 0f -> MaterialTheme.colorScheme.primary
                                diff < 0f -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = "$sign${formatWeight(diff)} ${strings.kgUnit} ($sign$pct%)",
                                fontSize = GymText.label,
                                fontWeight = FontWeight.Bold,
                                color = color
                            )
                        }
                    }

                    if (item.prevSession == null) {
                        Text(
                            text = "Первая тренировка с этими упражнениями",
                            fontSize = GymText.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Против ${dateFormatter.format(Date(item.prevSession.startTime))}:",
                            fontSize = GymText.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        item.exerciseDeltas.forEach { d ->
                            val diff = d.currMax - d.prevMax
                            val sign = if (diff > 0) "+" else ""
                            val deltaColor = when {
                                diff > 0f -> MaterialTheme.colorScheme.primary
                                diff < 0f -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = d.name,
                                    fontSize = GymText.caption,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(Space.small))
                                Text(
                                    text = "${formatWeight(d.prevMax)} → ${formatWeight(d.currMax)} ${strings.kgUnit} ($sign${formatWeight(diff)})",
                                    fontSize = GymText.caption,
                                    color = deltaColor,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// 4. КАЛЕНДАРЬ ТРЕНИРОВОК
// -------------------------------------------------------------------------------------------------
@Composable
private fun WorkoutCalendarView(
    snapshot: ProgressSnapshot,
    appLanguage: AppLanguage
) {
    val strings = LocalAppStrings.current
    val calendarLocale = remember(appLanguage) { Locale.forLanguageTag(appLanguage.code) }
    val initialCal = remember { Calendar.getInstance() }
    var currentYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }

    val setsBySession = remember(snapshot) { snapshot.sets.groupBy { it.sessionId } }

    val monthSessionsByDay = remember(snapshot, currentYear, currentMonth) {
        val cal = Calendar.getInstance()
        snapshot.sessions.filter { s ->
            cal.timeInMillis = s.startTime
            cal.get(Calendar.YEAR) == currentYear && cal.get(Calendar.MONTH) == currentMonth
        }.groupBy { s ->
            cal.timeInMillis = s.startTime
            cal.get(Calendar.DAY_OF_MONTH)
        }
    }

    val monthTitle = remember(currentYear, currentMonth, calendarLocale) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("LLLL yyyy", calendarLocale).format(cal.time)
            .replaceFirstChar { it.uppercase(calendarLocale) }
    }

    val daysInMonth = remember(currentYear, currentMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        // Сдвиг для понедельника = 0 .. воскресенья = 6
        val firstDow = cal.get(Calendar.DAY_OF_WEEK)
        val offset = (firstDow - Calendar.MONDAY + 7) % 7
        offset to maxDay
    }

    val monthWorkoutsCount = monthSessionsByDay.values.sumOf { it.size }
    val monthSetsCount = monthSessionsByDay.values.flatten().sumOf { setsBySession[it.id]?.size ?: 0 }
    val monthTonnage = monthSessionsByDay.values.flatten().sumOf { sess ->
        (setsBySession[sess.id].orEmpty()).sumOf { (it.weightKg * it.reps).toDouble() }
    }.toFloat()

    // unslop-anything-ignore unvirtualized-list
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.page),
        verticalArrangement = Arrangement.spacedBy(Space.inset)
    ) {
        // Переключатель месяца
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = Corners.card,
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(modifier = Modifier.padding(Space.inset)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (currentMonth == 0) {
                                currentMonth = 11
                                currentYear -= 1
                            } else {
                                currentMonth -= 1
                            }
                            selectedDay = null
                        },
                        modifier = Modifier.size(GymSize.touch)
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Предыдущий месяц")
                    }

                    Text(monthTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)

                    IconButton(
                        onClick = {
                            if (currentMonth == 11) {
                                currentMonth = 0
                                currentYear += 1
                            } else {
                                currentMonth += 1
                            }
                            selectedDay = null
                        },
                        modifier = Modifier.size(GymSize.touch)
                    ) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Следующий месяц")
                    }
                }

                Spacer(modifier = Modifier.height(Space.small))

                // Заголовок дней недели
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { wd ->
                        Text(
                            text = wd,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = GymText.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(Space.tight))

                val (offset, maxDay) = daysInMonth
                val totalCells = offset + maxDay
                val rows = (totalCells + 6) / 7

                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Space.tight)
                    ) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - offset + 1
                            if (dayNum in 1..maxDay) {
                                val hasWorkout = monthSessionsByDay.containsKey(dayNum)
                                val isSelected = selectedDay == dayNum
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(Space.fine)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                hasWorkout -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            } else Modifier
                                        )
                                        .clickable {
                                            selectedDay = if (isSelected) null else dayNum
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$dayNum",
                                        fontSize = GymText.label,
                                        fontWeight = if (hasWorkout) FontWeight.Bold else FontWeight.Normal,
                                        color = if (hasWorkout) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
        }

        // Итоги месяца
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = Corners.card,
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Text(
                text = "За месяц: $monthWorkoutsCount трен. · $monthSetsCount подх. · ${formatWeight(monthTonnage)} ${strings.kgUnit}",
                modifier = Modifier.padding(Space.page),
                fontWeight = FontWeight.SemiBold,
                fontSize = GymText.label
            )
        }

        // Детали выбранного дня
        val selectedList = selectedDay?.let { monthSessionsByDay[it].orEmpty() }.orEmpty()
        if (selectedDay != null) {
            if (selectedList.isEmpty()) {
                Text(
                    text = "В этот день тренировок не было",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = GymText.label
                )
            } else {
                selectedList.forEach { sess ->
                    val sSets = setsBySession[sess.id].orEmpty()
                    val ton = sSets.sumOf { (it.weightKg * it.reps).toDouble() }.toFloat()
                    Surface(
                        shape = Corners.control,
                        color = SurfaceVariantDark,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(Space.page)) {
                            Text(
                                text = sess.title.ifBlank { strings.defaultWorkoutTitle },
                                fontWeight = FontWeight.Bold,
                                fontSize = GymText.body
                            )
                            Spacer(modifier = Modifier.height(Space.fine))
                            Text(
                                text = "Подходов: ${sSets.size} · Тоннаж: ${formatWeight(ton)} ${strings.kgUnit}",
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun isWarmupSet(set: WorkoutSet): Boolean {
    val intensity = set.intensityStatus.lowercase()
    val tags = set.tags.lowercase()
    return intensity.contains("размин") ||
        intensity.contains("розмин") ||
        intensity.contains("გახურ") ||
        tags.contains("размин") ||
        tags.contains("розмин") ||
        tags.contains("გახურ")
}

private fun calcEpley1Rm(weight: Float, reps: Int): Float {
    if (reps <= 1) return weight
    return weight * (1f + reps / 30f)
}

private fun formatWeight(value: Float): String {
    val rounded = (value * 10f).roundToInt() / 10f
    return if (rounded % 1f == 0f) rounded.toInt().toString() else "%.1f".format(Locale.US, rounded)
}
