package com.example.gymtracker.ui.screens
import com.example.gymtracker.ui.theme.GymText
import com.example.gymtracker.ui.theme.Corners
import com.example.gymtracker.ui.theme.Space
import com.example.gymtracker.ui.theme.GymSize

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Label

import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.CircularProgressIndicator
import com.example.gymtracker.R
import com.example.gymtracker.data.cloud.CloudUploadResult
import com.example.gymtracker.ui.QuickWeightStepVariant
import com.example.gymtracker.ui.RestTimerMode
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gymtracker.ui.GymViewModel
import com.example.gymtracker.ui.i18n.AppLanguage
import com.example.gymtracker.ui.i18n.LocalAppStrings
import com.example.gymtracker.ui.theme.AppThemeColor
import com.example.gymtracker.ui.theme.BackgroundDark
import com.example.gymtracker.ui.theme.BorderDark
import com.example.gymtracker.ui.theme.PrimaryNeon
import com.example.gymtracker.ui.theme.SecondaryAccent
import com.example.gymtracker.ui.theme.SurfaceDark
import com.example.gymtracker.ui.theme.SurfaceVariantDark
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MenuSubScreen {
    ROOT,
    EXERCISES_DATABASE,
    PROGRESS,
    AI_EXPORT,
    BACKUP_RESTORE,
    SETTINGS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MenuScreen(
    viewModel: GymViewModel,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var subScreen by remember { mutableStateOf(MenuSubScreen.ROOT) }

    if (subScreen != MenuSubScreen.ROOT) {
        BackHandler {
            subScreen = MenuSubScreen.ROOT
        }
    }

    when (subScreen) {
        MenuSubScreen.ROOT -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Space.page),
                verticalArrangement = Arrangement.spacedBy(Space.inset)
            ) {
                Text(
                    text = strings.menuTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(Space.tight))

                // КНОПКА «БАЗА УПРАЖНЕНИЙ»
                Card(
                    onClick = { subScreen = MenuSubScreen.EXERCISES_DATABASE },
                    modifier = Modifier.fillMaxWidth(),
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
                                Icons.AutoMirrored.Filled.List,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.page))
                            Column {
                                Text(strings.exerciseDatabase, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(strings.exerciseDatabaseDesc, fontSize = GymText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.width(Space.small))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // КНОПКА «ПРОГРЕСС»
                Card(
                    onClick = { subScreen = MenuSubScreen.PROGRESS },
                    modifier = Modifier.fillMaxWidth(),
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
                                Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.page))
                            Column {
                                Text(strings.progressTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(strings.progressDesc, fontSize = GymText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.width(Space.small))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // КНОПКА «ЭКСПОРТ ДЛЯ ИИ» (AI DATA EXPORT)
                Card(
                    onClick = { subScreen = MenuSubScreen.AI_EXPORT },
                    modifier = Modifier.fillMaxWidth(),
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
                                Icons.Default.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.page))
                            Column {
                                Text(strings.aiExportTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(strings.aiExportDesc, fontSize = GymText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.width(Space.small))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // КНОПКА «РЕЗЕРВНОЕ КОПИРОВАНИЕ»
                Card(
                    onClick = { subScreen = MenuSubScreen.BACKUP_RESTORE },
                    modifier = Modifier.fillMaxWidth(),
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
                                Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.page))
                            Column {
                                Text(strings.backupRestoreTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(strings.backupRestoreDesc, fontSize = GymText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.width(Space.small))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // КНОПКА «НАСТРОЙКИ»
                Card(
                    onClick = { subScreen = MenuSubScreen.SETTINGS },
                    modifier = Modifier.fillMaxWidth(),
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
                                Icons.Default.Settings,
                                contentDescription = null,
                                tint = SecondaryAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.page))
                            Column {
                                Text(strings.settingsTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(strings.settingsDesc, fontSize = GymText.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(modifier = Modifier.width(Space.small))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // КАРТОЧКА «О ПРИЛОЖЕНИИ»
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Space.page, vertical = Space.inset),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.creatorsLabel,
                            fontSize = GymText.label,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "${strings.appVersionLabel.substringBeforeLast(" ")} ${com.example.gymtracker.BuildConfig.VERSION_NAME}",
                            fontSize = GymText.caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        MenuSubScreen.EXERCISES_DATABASE -> {
            Column(modifier = modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Space.small, vertical = Space.tight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { subScreen = MenuSubScreen.ROOT }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
                    }
                    Text(strings.exerciseDatabase, fontWeight = FontWeight.Bold, fontSize = GymText.heading)
                }
                ExercisesScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
            }
        }

        MenuSubScreen.PROGRESS -> {
            ProgressScreen(
                viewModel = viewModel,
                onBack = { subScreen = MenuSubScreen.ROOT },
                modifier = modifier
            )
        }

        MenuSubScreen.AI_EXPORT -> {
            AiExportView(
                viewModel = viewModel,
                onBack = { subScreen = MenuSubScreen.ROOT },
                modifier = modifier
            )
        }

        MenuSubScreen.BACKUP_RESTORE -> {
            BackupRestoreView(
                viewModel = viewModel,
                onBack = { subScreen = MenuSubScreen.ROOT },
                modifier = modifier
            )
        }

        MenuSubScreen.SETTINGS -> {
            val currentThemeColor by viewModel.themeColor.collectAsState()
            val currentLanguage by viewModel.appLanguage.collectAsState()
            val isWorkoutNotificationEnabled by viewModel.isWorkoutNotificationEnabled.collectAsState()
            val isSetTagsEnabled by viewModel.isSetTagsEnabled.collectAsState()
            val availableFeelings by viewModel.availableFeelings.collectAsState()
            val availableTags by viewModel.availableTags.collectAsState()
            val quickWeightStepsVariant by viewModel.quickWeightStepsVariant.collectAsState()
            val restTimerMode by viewModel.restTimerMode.collectAsState()
            val defaultRestSeconds by viewModel.defaultRestSeconds.collectAsState()

            var showAddFeelingDialog by remember { mutableStateOf(false) }
            var newFeelingText by remember { mutableStateOf("") }

            var showAddTagDialog by remember { mutableStateOf(false) }
            var newTagText by remember { mutableStateOf("") }

            Column(
                modifier = modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(Space.page),
                verticalArrangement = Arrangement.spacedBy(Space.page)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { subScreen = MenuSubScreen.ROOT }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
                    }
                    Spacer(modifier = Modifier.width(Space.small))
                    Text(strings.settingsTitle, fontWeight = FontWeight.Bold, fontSize = GymText.title)
                }

                // КАРТОЧКА: ВЫБОР ЯЗЫКА ПРИЛОЖЕНИЯ
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.page),
                        verticalArrangement = Arrangement.spacedBy(Space.page)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.inset))
                            Column {
                                Text(strings.languageSettingTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(
                                    strings.languageSettingDesc,
                                    fontSize = GymText.caption,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(Space.small)) {
                            AppLanguage.entries.forEach { lang ->
                                val isSelected = currentLanguage == lang
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(Corners.control)
                                        .clickable { viewModel.setAppLanguage(lang) },
                                    color = if (isSelected) SurfaceVariantDark else SurfaceDark,
                                    shape = Corners.control,
                                    border = if (isSelected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, BorderDark)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Space.page, vertical = Space.inset),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                                            Text(lang.flag, fontSize = GymText.title)
                                            Spacer(modifier = Modifier.width(Space.inset))
                                            Column {
                                                Text(
                                                    text = lang.nativeName,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = GymText.label,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (lang.displayName != lang.nativeName) {
                                                    Text(
                                                        text = lang.displayName,
                                                        fontSize = GymText.caption,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // КАРТОЧКА: УВЕДОМЛЕНИЕ АКТИВНОЙ ТРЕНИРОВКИ В ШТОРКЕ
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.page),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = Space.inset)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.inset))
                            Column {
                                Text(strings.notificationSettingTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Spacer(modifier = Modifier.height(Space.fine))
                                Text(
                                    strings.notificationSettingDesc,
                                    fontSize = GymText.caption,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = isWorkoutNotificationEnabled,
                            onCheckedChange = { viewModel.setWorkoutNotificationEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                // КАРТОЧКА: РЕЖИМ ОТДЫХА (СЕКУНДОМЕР / ТАЙМЕР)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.page),
                        verticalArrangement = Arrangement.spacedBy(Space.page)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.inset))
                            Column {
                                Text(strings.restModeTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(
                                    strings.restModeDesc,
                                    fontSize = GymText.caption,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(Space.small)) {
                            // Опция 1: Секундомер
                            val isStopwatch = restTimerMode == RestTimerMode.STOPWATCH
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(Corners.control)
                                    .clickable { viewModel.setRestTimerMode(RestTimerMode.STOPWATCH) },
                                color = if (isStopwatch) SurfaceVariantDark else SurfaceDark,
                                shape = Corners.control,
                                border = if (isStopwatch) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, BorderDark)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Space.page, vertical = Space.inset),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.restModeStopwatch,
                                            fontWeight = if (isStopwatch) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = GymText.label,
                                            color = if (isStopwatch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = strings.stopwatchInfo,
                                            fontSize = GymText.caption,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isStopwatch) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Опция 2: Таймер с обратным отсчетом
                            val isCountdown = restTimerMode == RestTimerMode.COUNTDOWN
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(Corners.control)
                                    .clickable { viewModel.setRestTimerMode(RestTimerMode.COUNTDOWN) },
                                color = if (isCountdown) SurfaceVariantDark else SurfaceDark,
                                shape = Corners.control,
                                border = if (isCountdown) {
                                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    BorderStroke(1.dp, BorderDark)
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Space.page, vertical = Space.inset),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.restModeCountdown,
                                            fontWeight = if (isCountdown) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = GymText.label,
                                            color = if (isCountdown) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = strings.countdownInfo,
                                            fontSize = GymText.caption,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isCountdown) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Если выбран режим таймера: настройка времени по умолчанию
                        if (restTimerMode == RestTimerMode.COUNTDOWN) {
                            val context = LocalContext.current
                            if (android.os.Build.VERSION.SDK_INT >= 31 &&
                                !context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()) {
                                androidx.compose.material3.TextButton(onClick = {
                                    val intent = android.content.Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        android.net.Uri.parse("package:" + context.packageName))
                                    try { context.startActivity(intent) } catch (_: android.content.ActivityNotFoundException) {
                                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS))
                                    }
                                }) { Text(strings.exactAlarm) }
                            }
                            Spacer(modifier = Modifier.height(Space.tight))
                            Text(
                                text = strings.defaultRestTimeTitle,
                                fontSize = GymText.label,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Быстрые чипы пресетов времени
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(Space.tight)
                            ) {
                                listOf(30L, 60L, 90L, 120L, 180L).forEach { sec ->
                                    val isCurrent = defaultRestSeconds == sec
                                    Surface(
                                        onClick = { viewModel.setDefaultRestSeconds(sec) },
                                        shape = Corners.chip,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                                else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isCurrent) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier.weight(1f).height(36.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Text(
                                                text = if (sec >= 60 && sec % 60 == 0L) "${sec / 60}м" else "${sec}с",
                                                fontSize = GymText.caption,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            // Степпер тонкой настройки
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                FilledTonalIconButton(
                                    onClick = { viewModel.setDefaultRestSeconds((defaultRestSeconds - 15L).coerceAtLeast(15L)) }
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "-15 сек")
                                }

                                Text(
                                    text = "%02d:%02d (%d сек)".format(defaultRestSeconds / 60, defaultRestSeconds % 60, defaultRestSeconds),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                FilledTonalIconButton(
                                    onClick = { viewModel.setDefaultRestSeconds(defaultRestSeconds + 15L) }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "+15 сек")
                                }
                            }
                        }
                    }
                }

                // КАРТОЧКА: ШАГИ БЫСТРОГО ВЕСА
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.page),
                        verticalArrangement = Arrangement.spacedBy(Space.page)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.inset))
                            Column {
                                Text(strings.quickWeightStepsTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(
                                    strings.quickWeightStepsDesc,
                                    fontSize = GymText.caption,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(Space.small)) {
                            QuickWeightStepVariant.entries.forEach { variant ->
                                val isSelected = quickWeightStepsVariant == variant
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(Corners.control)
                                        .clickable { viewModel.setQuickWeightStepsVariant(variant) },
                                    color = if (isSelected) SurfaceVariantDark else SurfaceDark,
                                    shape = Corners.control,
                                    border = if (isSelected) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, BorderDark)
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Space.page, vertical = Space.inset),
                                        verticalArrangement = Arrangement.spacedBy(Space.small)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = variant.title,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = GymText.label,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = if (variant == QuickWeightStepVariant.STANDARD) "Стандартный набор для базовых штанг и тренажеров"
                                                           else "Точный набор с микрошагом 0.3 кг и для гантелей",
                                                    fontSize = GymText.caption,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        // Превью кнопок
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(Space.tight)
                                        ) {
                                            variant.steps.forEach { step ->
                                                val formatted = if (step % 1f == 0f) step.toInt().toString() else "%.1f".format(java.util.Locale.US, step)
                                                val label = if (step > 0) "+$formatted" else formatted
                                                val isPlus = step > 0
                                                Surface(
                                                    shape = Corners.chip,
                                                    color = if (isPlus) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                            else MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier.weight(1f).height(28.dp)
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier.fillMaxSize()
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            fontSize = GymText.caption,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (isPlus) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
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
                }

                // КАРТОЧКА: ТЕГИ И ОЩУЩЕНИЯ В ПОДХОДАХ
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.page),
                        verticalArrangement = Arrangement.spacedBy(Space.page)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = Space.inset)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Label,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(Space.inset))
                                Column {
                                    Text("Теги и ощущения", fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                    Spacer(modifier = Modifier.height(Space.fine))
                                    Text(
                                        "Показывать кнопки тегов и типа сета при записи подходов",
                                        fontSize = GymText.caption,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = isSetTagsEnabled,
                                onCheckedChange = { viewModel.setTagsEnabled(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        if (isSetTagsEnabled) {
                            // Блок: Ощущения / Тип сета
                            Column(verticalArrangement = Arrangement.spacedBy(Space.tight)) {
                                Text(
                                    text = "Ощущения / Тип сета:",
                                    fontSize = GymText.label,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.tight),
                                    verticalArrangement = Arrangement.spacedBy(Space.tight)
                                ) {
                                    availableFeelings.forEach { feeling ->
                                        FilterChip(
                                            selected = true,
                                            onClick = { },
                                            label = { Text(feeling, fontSize = GymText.caption) },
                                            trailingIcon = {
                                                if (availableFeelings.size > 1) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Удалить",
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clickable { viewModel.removeFeeling(feeling) }
                                                    )
                                                }
                                            },
                                            shape = Corners.chip
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier.clickable {
                                            newFeelingText = ""
                                            showAddFeelingDialog = true
                                        },
                                        shape = Corners.chip,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = Space.inset, vertical = Space.tight),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(Space.tight))
                                            Text("Добавить", fontSize = GymText.caption, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }

                            // Блок: Теги подхода
                            Column(verticalArrangement = Arrangement.spacedBy(Space.tight)) {
                                Text(
                                    text = "Теги подхода:",
                                    fontSize = GymText.label,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(Space.tight),
                                    verticalArrangement = Arrangement.spacedBy(Space.tight)
                                ) {
                                    availableTags.forEach { tag ->
                                        FilterChip(
                                            selected = true,
                                            onClick = { },
                                            label = { Text(tag, fontSize = GymText.caption) },
                                            trailingIcon = {
                                                if (availableTags.size > 1) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Удалить",
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clickable { viewModel.removeTag(tag) }
                                                    )
                                                }
                                            },
                                            shape = Corners.chip
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier.clickable {
                                            newTagText = ""
                                            showAddTagDialog = true
                                        },
                                        shape = Corners.chip,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = Space.inset, vertical = Space.tight),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.width(Space.tight))
                                            Text("Добавить", fontSize = GymText.caption, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }

                            TextButton(
                                onClick = {
                                    viewModel.resetFeelingsToDefault()
                                    viewModel.resetTagsToDefault()
                                },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Сбросить по умолчанию", fontSize = GymText.caption, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    }
                }

                // КАРТОЧКА: ВЫБОР ЦВЕТОВОЙ СХЕМЫ
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.card,
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Space.page),
                        verticalArrangement = Arrangement.spacedBy(Space.page)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(Space.inset))
                            Column {
                                Text(strings.colorSchemeTitle, fontWeight = FontWeight.Bold, fontSize = GymText.body)
                                Text(
                                    strings.colorSchemeDesc,
                                    fontSize = GymText.caption,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(Space.small)) {
                            AppThemeColor.entries.forEach { themeOption ->
                                val isSelected = currentThemeColor == themeOption
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(Corners.control)
                                        .clickable { viewModel.setThemeColor(themeOption) },
                                    color = if (isSelected) SurfaceVariantDark else SurfaceDark,
                                    shape = Corners.control,
                                    border = if (isSelected) {
                                        BorderStroke(1.5.dp, themeOption.primary)
                                    } else {
                                        BorderStroke(1.dp, BorderDark)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = Space.page, vertical = Space.inset),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(themeOption.primary)
                                                    .border(
                                                        2.dp,
                                                        if (isSelected) Color.White.copy(alpha = 0.9f) else Color.Transparent,
                                                        CircleShape
                                                    )
                                            )
                                            Spacer(modifier = Modifier.width(Space.inset))
                                            Text(
                                                text = themeOption.title,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = GymText.label,
                                                color = if (isSelected) themeOption.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = themeOption.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showAddFeelingDialog) {
                    AlertDialog(
                        onDismissRequest = { showAddFeelingDialog = false },
                        title = { Text("Новое ощущение / тип сета") },
                        text = {
                            OutlinedTextField(
                                value = newFeelingText,
                                onValueChange = { newFeelingText = it },
                                label = { Text("Название (например: Памп)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                if (newFeelingText.isNotBlank()) {
                                    viewModel.addFeeling(newFeelingText.trim())
                                    showAddFeelingDialog = false
                                }
                            }) {
                                Text(strings.saveBtn)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAddFeelingDialog = false }) {
                                Text(strings.cancelBtn)
                            }
                        }
                    )
                }

                if (showAddTagDialog) {
                    AlertDialog(
                        onDismissRequest = { showAddTagDialog = false },
                        title = { Text("Новый тег подхода") },
                        text = {
                            OutlinedTextField(
                                value = newTagText,
                                onValueChange = { newTagText = it },
                                label = { Text("Название тега (например: Резина)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                if (newTagText.isNotBlank()) {
                                    viewModel.addTag(newTagText.trim())
                                    showAddTagDialog = false
                                }
                            }) {
                                Text(strings.saveBtn)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAddTagDialog = false }) {
                                Text(strings.cancelBtn)
                            }
                        }
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// ПОДЭКРАН: ЭКСПОРТ ДЛЯ ИИ
// -------------------------------------------------------------------------------------------------
@Composable
private fun AiExportView(
    viewModel: GymViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val completedSessions by viewModel.completedSessions.collectAsState()
    val allExercises by viewModel.exercises.collectAsState()

    var selectedFormat by remember { mutableStateOf("Markdown") }
    var exportText by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }

    LaunchedEffect(selectedFormat, completedSessions, allExercises) {
        isGenerating = true
        exportText = if (selectedFormat == "Markdown") {
            viewModel.exportHistoryMarkdown()
        } else {
            viewModel.exportHistoryJson()
        }
        isGenerating = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Space.page),
        verticalArrangement = Arrangement.spacedBy(Space.page)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
            }
            Spacer(modifier = Modifier.width(Space.small))
            Text(strings.aiExportTitle, fontWeight = FontWeight.Bold, fontSize = GymText.title)
        }

        // Переключатель формата
        Row(horizontalArrangement = Arrangement.spacedBy(Space.small)) {
            FilterChip(
                selected = selectedFormat == "Markdown",
                onClick = { selectedFormat = "Markdown" },
                label = { Text("Markdown (для ChatGPT / Claude)") }
            )
            FilterChip(
                selected = selectedFormat == "JSON",
                onClick = { selectedFormat = "JSON" },
                label = { Text("JSON (сырые данные)") }
            )
        }

        // Превью данных
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = Corners.control,
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(Space.inset)
            ) {
                Text(
                    text = if (isGenerating) "Генерация выгрузки..." else exportText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = GymText.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                )
            }
        }

        // Кнопки действий: Копировать и Поделиться
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Space.inset)
        ) {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(exportText))
                    Toast.makeText(context, "Выгрузка скопирована в буфер!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.weight(1f),
                shape = Corners.control
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(Space.tight))
                Text("Скопировать")
            }

            OutlinedButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "GymHelper AI Data Export")
                        putExtra(Intent.EXTRA_TEXT, exportText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Поделиться экспортом"))
                },
                modifier = Modifier.weight(1f),
                shape = Corners.control
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(Space.tight))
                Text("Поделиться")
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// ПОДЭКРАН: РЕЗЕРВНОЕ КОПИРОВАНИЕ
// -------------------------------------------------------------------------------------------------
@Composable
private fun BackupRestoreView(
    viewModel: GymViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val cloudUser by viewModel.cloudUser.collectAsState()
    val cloudLastBackupTime by viewModel.cloudLastBackupTime.collectAsState()
    val cloudLastBackupMeta by viewModel.cloudLastBackupMeta.collectAsState()
    val cloudBackupHistory by viewModel.cloudBackupHistory.collectAsState()
    val hasPendingCloudBackup by viewModel.hasPendingCloudBackup.collectAsState()
    val isCloudSyncing by viewModel.isCloudSyncing.collectAsState()

    var blockedCloudInfo by remember { mutableStateOf<CloudUploadResult.BlockedByRicherCloud?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshCloudState()
    }

    var showSuccessDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf("") }
    var showConfirmRestoreDialog by remember { mutableStateOf(false) }
    var jsonToRestore by remember { mutableStateOf("") }

    // Launcher для сохранения JSON в файл через системный файловый менеджер
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ok = viewModel.exportBackupToUri(uri)
                if (ok) {
                    successMessage = "Резервная копия успешно экспортирована в файл!"
                    showSuccessDialog = true
                } else {
                    Toast.makeText(context, "Ошибка записи бэкапа", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Launcher для чтения JSON из файла
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val reader = BufferedReader(InputStreamReader(inputStream))
                val json = reader.readText()
                reader.close()
                jsonToRestore = json
                showConfirmRestoreDialog = true
            } catch (e: Exception) {
                Toast.makeText(context, "Ошибка чтения файла: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Space.page),
        verticalArrangement = Arrangement.spacedBy(Space.page)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
            }
            Spacer(modifier = Modifier.width(Space.small))
            Text(strings.backupRestoreTitle, fontWeight = FontWeight.Bold, fontSize = GymText.title)
        }

        // Карточка: Облачный бэкап (Google / Firebase)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = Corners.card,
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Space.page),
                verticalArrangement = Arrangement.spacedBy(Space.inset)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(Space.inset))
                    Text("Облачный бэкап (Google / Firebase)", fontWeight = FontWeight.Bold, fontSize = GymText.body)
                }

                if (cloudUser == null) {
                    Text(
                        text = "Войдите через Google, чтобы автоматически сохранять копию базы после каждой завершённой тренировки и восстанавливать её на любом устройстве.",
                        fontSize = GymText.label,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            scope.launch {
                                val res = viewModel.signInWithGoogle(
                                    context,
                                    context.getString(R.string.default_web_client_id)
                                )
                                res.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        "Ошибка входа: ${err.localizedMessage ?: err.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        enabled = !isCloudSyncing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = GymSize.touch),
                        shape = Corners.control
                    ) {
                        if (isCloudSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(Space.small))
                        }
                        Text("Войти через Google")
                    }
                } else {
                    val user = cloudUser!!
                    Column(verticalArrangement = Arrangement.spacedBy(Space.fine)) {
                        Text(
                            text = user.displayName?.takeIf { it.isNotBlank() } ?: (user.email ?: "Google-аккаунт"),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = GymText.label,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!user.email.isNullOrBlank()) {
                            Text(
                                text = user.email,
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(Space.tight))
                        val statusText = if (cloudLastBackupTime != null && cloudLastBackupTime!! > 0L) {
                            val formatted = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                                .format(Date(cloudLastBackupTime!!))
                            val metaSuffix = cloudLastBackupMeta?.takeIf { it.sessionsCount > 0 }?.let {
                                " · ${it.sessionsCount} трен., ${it.setsCount} подх."
                            } ?: ""
                            "Последний бэкап: $formatted$metaSuffix"
                        } else {
                            "В облаке пока нет резервной копии"
                        }
                        Text(
                            text = statusText,
                            fontSize = GymText.caption,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (hasPendingCloudBackup) {
                            Spacer(modifier = Modifier.height(Space.fine))
                            Text(
                                text = "Есть несинхронизированные изменения — отправятся при появлении сети",
                                fontSize = GymText.caption,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                when (val res = viewModel.backupToCloud(forceOverwrite = false)) {
                                    is CloudUploadResult.Success -> {
                                        successMessage = "Резервная копия сохранена в облако!"
                                        showSuccessDialog = true
                                    }
                                    is CloudUploadResult.BlockedByRicherCloud -> {
                                        blockedCloudInfo = res
                                    }
                                    is CloudUploadResult.Failure -> {
                                        Toast.makeText(
                                            context,
                                            "Ошибка облачного бэкапа: ${res.error.localizedMessage ?: res.error.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        },
                        enabled = !isCloudSyncing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = GymSize.touch),
                        shape = Corners.control
                    ) {
                        if (isCloudSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(Space.small))
                        Text("Сохранить в облако сейчас")
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = viewModel.downloadCloudBackupJson()
                                res.onSuccess { json ->
                                    jsonToRestore = json
                                    showConfirmRestoreDialog = true
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        "Ошибка загрузки из облака: ${err.localizedMessage ?: err.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        enabled = !isCloudSyncing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = GymSize.touch),
                        shape = Corners.control
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(Space.small))
                        Text("Восстановить из облака")
                    }

                    if (cloudBackupHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(Space.tight))
                        Text(
                            text = "История облачных снимков (${cloudBackupHistory.size}):",
                            fontSize = GymText.caption,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val snapDateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
                        cloudBackupHistory.forEach { snap ->
                            Surface(
                                shape = Corners.control,
                                color = SurfaceVariantDark,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = Space.inset, vertical = Space.small),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = snapDateFormat.format(Date(snap.updatedAt)),
                                            fontSize = GymText.label,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${snap.sessionsCount} трен. · ${snap.setsCount} подх.",
                                            fontSize = GymText.caption,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            scope.launch {
                                                val res = viewModel.downloadCloudBackupJson(snap.id)
                                                res.onSuccess { json ->
                                                    jsonToRestore = json
                                                    showConfirmRestoreDialog = true
                                                }.onFailure { err ->
                                                    Toast.makeText(
                                                        context,
                                                        "Ошибка загрузки снимка: ${err.localizedMessage ?: err.message}",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        },
                                        enabled = !isCloudSyncing,
                                        modifier = Modifier.heightIn(min = GymSize.touch)
                                    ) {
                                        Text("Откатить")
                                    }
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = { viewModel.signOutCloud() },
                        enabled = !isCloudSyncing,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Выйти из аккаунта")
                    }
                }
            }
        }

        // Карточка: Полный бэкап в JSON
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = Corners.card,
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Space.page),
                verticalArrangement = Arrangement.spacedBy(Space.inset)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(Space.inset))
                    Text("Экспорт всей базы (Snapshot)", fontWeight = FontWeight.Bold, fontSize = GymText.body)
                }

                Text(
                    text = "Сохраняет тренировки, все подходы, программы, упражнения и пользовательские фишки в один JSON файл.",
                    fontSize = GymText.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        val fileName = "gym_backup_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.json"
                        exportLauncher.launch(fileName)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.control
                ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(Space.small))
                    Text("Сохранить бэкап в файл (JSON)")
                }
            }
        }

        // Карточка: Восстановление из JSON
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = Corners.card,
            colors = CardDefaults.cardColors(containerColor = SurfaceDark)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Space.page),
                verticalArrangement = Arrangement.spacedBy(Space.inset)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(Space.inset))
                    Text("Восстановление из JSON", fontWeight = FontWeight.Bold, fontSize = GymText.body)
                }

                Text(
                    text = "Импортирует данные и настройки из резервной копии. Текущие локальные данные на устройстве будут заменены.",
                    fontSize = GymText.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = Corners.control
                ) {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(Space.small))
                    Text("Выбрать JSON-файл")
                }
            }
        }
    }

    if (blockedCloudInfo != null) {
        val info = blockedCloudInfo!!
        AlertDialog(
            onDismissRequest = { blockedCloudInfo = null },
            title = { Text("В облаке больше данных", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "В облаке сохранено ${info.cloudSessions} трен. (${info.cloudSets} подх.), " +
                        "а на этом устройстве сейчас ${info.localSessions} трен. (${info.localSets} подх.). " +
                        "Перезаписать облачную копию?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        blockedCloudInfo = null
                        scope.launch {
                            when (val res = viewModel.backupToCloud(forceOverwrite = true)) {
                                is CloudUploadResult.Success -> {
                                    successMessage = "Резервная копия сохранена в облако!"
                                    showSuccessDialog = true
                                }
                                is CloudUploadResult.Failure -> {
                                    Toast.makeText(
                                        context,
                                        "Ошибка облачного бэкапа: ${res.error.localizedMessage ?: res.error.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                else -> {}
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Перезаписать")
                }
            },
            dismissButton = {
                TextButton(onClick = { blockedCloudInfo = null }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showConfirmRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmRestoreDialog = false },
            title = { Text("Подтверждение восстановления", fontWeight = FontWeight.Bold) },
            text = { Text("Текущие тренировки и настройки на этом устройстве будут заменены данными из выбранного бэкапа. Продолжить?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val res = viewModel.restoreBackupFromJson(jsonToRestore)
                            showConfirmRestoreDialog = false
                            if (res.isSuccess) {
                                successMessage = res.getOrNull() ?: "База данных успешно восстановлена!"
                                showSuccessDialog = true
                            } else {
                                Toast.makeText(context, "Ошибка: ${res.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                ) {
                    Text("Восстановить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmRestoreDialog = false }) { Text("Отмена") }
            }
        )
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryNeon, modifier = Modifier.size(36.dp)) },
            title = { Text("Успешно!", fontWeight = FontWeight.Bold) },
            text = { Text(successMessage) },
            confirmButton = {
                Button(onClick = { showSuccessDialog = false }) { Text("OK") }
            }
        )
    }
}
