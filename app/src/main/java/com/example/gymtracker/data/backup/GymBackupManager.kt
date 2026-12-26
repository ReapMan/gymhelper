package com.example.gymtracker.data.backup

import android.content.Context
import com.example.gymtracker.data.dao.GymDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object GymBackupManager {
    private val writeLock = kotlinx.coroutines.sync.Mutex()

    suspend fun createFullBackupJson(gymDao: GymDao, context: Context? = null): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("version", 1)
        root.put("formatVersion", 3)
        val plans = JSONArray()
        for (row in gymDao.planRows.value) {
            plans.put(JSONObject().put("key",row.key).put("sessionId",row.session).put("payload",JSONObject(row.json)))
        }
        root.put("planDocuments",plans)
        root.put("app", "GymHelper")
        root.put("timestamp", System.currentTimeMillis())

        // 1. Muscle groups
        val groupsArray = JSONArray()
        for (g in gymDao.getAllMuscleGroupsSync()) {
            val obj = JSONObject()
            obj.put("id", g.id)
            obj.put("name", g.name)
            groupsArray.put(obj)
        }
        root.put("muscleGroups", groupsArray)

        // 2. Exercises
        val exercisesArray = JSONArray()
        for (e in gymDao.getAllExercisesSync()) {
            val obj = JSONObject()
            obj.put("id", e.id)
            obj.put("name", e.name)
            obj.put("muscleGroupId", e.muscleGroupId)
            obj.put("notes", e.notes)
            obj.put("icon", e.icon)
            exercisesArray.put(obj)
        }
        root.put("exercises", exercisesArray)

        // 3. Variations (Фишки)
        val variationsArray = JSONArray()
        for (v in gymDao.getAllVariations()) {
            val obj = JSONObject()
            obj.put("id", v.id)
            obj.put("exerciseId", v.exerciseId)
            obj.put("name", v.name)
            variationsArray.put(obj)
        }
        root.put("variations", variationsArray)

        // 4. Folders
        val foldersArray = JSONArray()
        for (f in gymDao.getAllFoldersSync()) {
            val obj = JSONObject()
            obj.put("id", f.id)
            obj.put("name", f.name)
            obj.put("description", f.description)
            foldersArray.put(obj)
        }
        root.put("folders", foldersArray)

        // 5. Templates
        val templatesArray = JSONArray()
        for (t in gymDao.getAllTemplatesSync()) {
            val obj = JSONObject()
            obj.put("id", t.id)
            if (t.folderId != null) obj.put("folderId", t.folderId) else obj.put("folderId", JSONObject.NULL)
            obj.put("name", t.name)
            obj.put("description", t.description)
            templatesArray.put(obj)
        }
        root.put("templates", templatesArray)

        // 6. Template items
        val templateItemsArray = JSONArray()
        for (ti in gymDao.getAllTemplateItemsSync()) {
            val obj = JSONObject()
            obj.put("id", ti.id)
            obj.put("templateId", ti.templateId)
            obj.put("exerciseId", ti.exerciseId)
            if (ti.variationId != null) obj.put("variationId", ti.variationId) else obj.put("variationId", JSONObject.NULL)
            obj.put("targetSets", ti.targetSets)
            obj.put("orderIndex", ti.orderIndex)
            templateItemsArray.put(obj)
        }
        root.put("templateItems", templateItemsArray)

        // 7. Sessions
        val sessionsArray = JSONArray()
        for (s in gymDao.getAllSessionsSync()) {
            val obj = JSONObject()
            obj.put("id", s.id)
            obj.put("title", s.title)
            obj.put("startTime", s.startTime)
            if (s.endTime != null) obj.put("endTime", s.endTime) else obj.put("endTime", JSONObject.NULL)
            obj.put("notes", s.notes)
            sessionsArray.put(obj)
        }
        root.put("sessions", sessionsArray)

        // 8. Sets
        val setsArray = JSONArray()
        for (ws in gymDao.getAllSets()) {
            val obj = JSONObject()
            obj.put("id", ws.id)
            obj.put("sessionId", ws.sessionId)
            obj.put("exerciseId", ws.exerciseId)
            if (ws.variationId != null) obj.put("variationId", ws.variationId) else obj.put("variationId", JSONObject.NULL)
            obj.put("setNumber", ws.setNumber)
            obj.put("weightKg", ws.weightKg)
            obj.put("reps", ws.reps)
            obj.put("tags", ws.tags)
            obj.put("intensityStatus", ws.intensityStatus)
            obj.put("notes", ws.notes)
            obj.put("isCompleted", ws.isCompleted)
            obj.put("timestamp", ws.timestamp)
            setsArray.put(obj)
        }
        root.put("sets", setsArray)

        // 9. App settings (optional for backward compatibility)
        if (context != null) {
            val themePrefs = context.getSharedPreferences("gym_theme_prefs", Context.MODE_PRIVATE)
            val appPrefs = context.getSharedPreferences("gym_app_prefs", Context.MODE_PRIVATE)
            val settingsObj = JSONObject()
            themePrefs.getString("theme_color_id", null)?.let { settingsObj.put("theme_color_id", it) }
            appPrefs.getString("app_language_code", null)?.let { settingsObj.put("app_language_code", it) }
            if (appPrefs.contains("workout_notification_enabled")) {
                settingsObj.put("workout_notification_enabled", appPrefs.getBoolean("workout_notification_enabled", true))
            }
            if (appPrefs.contains("is_set_tags_enabled")) {
                settingsObj.put("is_set_tags_enabled", appPrefs.getBoolean("is_set_tags_enabled", true))
            }
            appPrefs.getString("available_feelings_csv", null)?.let { settingsObj.put("available_feelings_csv", it) }
            appPrefs.getString("available_tags_csv", null)?.let { settingsObj.put("available_tags_csv", it) }
            appPrefs.getString("quick_weight_steps_variant", null)?.let { settingsObj.put("quick_weight_steps_variant", it) }
            appPrefs.getString("rest_timer_mode", null)?.let { settingsObj.put("rest_timer_mode", it) }
            if (appPrefs.contains("default_rest_seconds")) {
                settingsObj.put("default_rest_seconds", appPrefs.getLong("default_rest_seconds", 60L))
            }
            root.put("settings", settingsObj)
        }

        root.toString(2)
    }

    fun restoreSettingsFromBackupJson(context: Context, jsonString: String) {
        val settingsObj = runCatching { JSONObject(jsonString).optJSONObject("settings") }.getOrNull() ?: return
        val themePrefs = context.getSharedPreferences("gym_theme_prefs", Context.MODE_PRIVATE).edit()
        val appPrefs = context.getSharedPreferences("gym_app_prefs", Context.MODE_PRIVATE).edit()

        if (settingsObj.has("theme_color_id")) {
            themePrefs.putString("theme_color_id", settingsObj.getString("theme_color_id"))
        }
        if (settingsObj.has("app_language_code")) {
            appPrefs.putString("app_language_code", settingsObj.getString("app_language_code"))
        }
        if (settingsObj.has("workout_notification_enabled")) {
            appPrefs.putBoolean("workout_notification_enabled", settingsObj.getBoolean("workout_notification_enabled"))
        }
        if (settingsObj.has("is_set_tags_enabled")) {
            appPrefs.putBoolean("is_set_tags_enabled", settingsObj.getBoolean("is_set_tags_enabled"))
        }
        if (settingsObj.has("available_feelings_csv")) {
            appPrefs.putString("available_feelings_csv", settingsObj.getString("available_feelings_csv"))
        }
        if (settingsObj.has("available_tags_csv")) {
            appPrefs.putString("available_tags_csv", settingsObj.getString("available_tags_csv"))
        }
        if (settingsObj.has("quick_weight_steps_variant")) {
            appPrefs.putString("quick_weight_steps_variant", settingsObj.getString("quick_weight_steps_variant"))
        }
        if (settingsObj.has("rest_timer_mode")) {
            appPrefs.putString("rest_timer_mode", settingsObj.getString("rest_timer_mode"))
        }
        if (settingsObj.has("default_rest_seconds")) {
            appPrefs.putLong("default_rest_seconds", settingsObj.getLong("default_rest_seconds"))
        }

        themePrefs.apply()
        appPrefs.apply()
    }

    suspend fun saveAutoBackup(context: Context, gymDao: GymDao) = withContext(Dispatchers.IO) {
        writeLock.lock()
        try {
            val json = createFullBackupJson(gymDao, context)
            val file = File(context.filesDir, "gym_backup_auto.json")
            val atomic = android.util.AtomicFile(file)
            val out = atomic.startWrite()
            try {
                out.write(json.toByteArray(Charsets.UTF_8))
                atomic.finishWrite(out)
            } catch (e: Exception) {
                atomic.failWrite(out)
                throw e
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("GymBackup", "Local backup failed", e)
        } finally {
            writeLock.unlock()
        }
    }
}
