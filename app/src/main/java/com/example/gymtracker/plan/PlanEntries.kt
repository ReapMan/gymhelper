package com.example.gymtracker.plan

import com.example.gymtracker.data.model.*
import org.json.*

fun exerciseRef(e: Exercise, v: ExerciseVariation? = null) = JSONObject()
    .put("name", e.name).put("_exercise", e.id).put("_variation", v?.id ?: 0L)
    .put("variation",v?.name).put("_free",true)

fun makeEntry(t: JSONObject, last: WorkoutSet?, ref: JSONObject, index: Int): JSONObject =
    JSONObject().put("exercise",ref.getLong("_exercise")).put("variation",ref.optLong("_variation"))
        .put("name",ref.label()).put("stage",index)
        .put("weight",t.suggestWeight(last?.weightKg)?.toString()?.removeSuffix(".0").orEmpty())
        .put("reps",t.suggestReps()?.toString() ?: if (t.opt("reps") == "failure") "" else last?.reps?.toString().orEmpty())
        .put("goal",if (t.optBoolean("_free")) "" else t.goal())
        .put("kind",t.optString("type","working"))
        .put("failure",t.opt("reps") == "failure")
        .put("note",t.optString("notes"))

fun JSONObject.weightValue() = optString("weight").replace(',','.').toFloatOrNull()?.takeIf { it in 0f..5000f }
fun JSONObject.repValue() = optString("reps").toIntOrNull()?.takeIf { it in 1..10000 }
fun JSONObject.validEntry() = weightValue() != null && repValue() != null
fun JSONObject.asSet(session: Long, time: Long, drop: Boolean): WorkoutSet {
    val tags = listOfNotNull(
        when (optString("kind")) {
            "warmup" -> "Разминка"
            "feeder","approach" -> "Подводка"
            else -> null
        },
        if (drop) "Дропсет · ${optInt("stage")+1}" else null,
        if (optBoolean("failure")) "Отказ" else null
    )
    return WorkoutSet(sessionId=session, exerciseId=getLong("exercise"),
        variationId=optLong("variation").takeIf { it > 0 },setNumber=0,
        weightKg=requireNotNull(weightValue()),reps=requireNotNull(repValue()),
        tags=tags.joinToString(", "),intensityStatus=optString("feeling"),
        notes=optString("comment"),timestamp=time)
}

fun planExport(catalogId: String, catalog: List<Exercise>, variations: List<ExerciseVariation>,
               rows: List<PlanRow>, sets: List<WorkoutSet>): JSONObject {
    val byId = sets.associateBy { it.id }
    val sessions = JSONArray()
    for (row in rows.filter { it.session != null }) {
        val doc = JSONObject(row.json)
        val results = doc.optJSONObject("_results") ?: JSONObject()
        results.keys().forEach { key ->
            val result = results.getJSONObject(key)
            val ids = result.getJSONArray("setIds")
            val facts = JSONArray()
            for (i in 0 until ids.length()) {
                val set = byId[ids.getLong(i)] ?: continue
                facts.put(JSONObject().put("exerciseId",set.exerciseId).put("variationId",set.variationId)
                    .put("weight",set.weightKg.toDouble()).put("reps",set.reps).put("tags",set.tags)
                    .put("notes",set.notes).put("feeling",set.intensityStatus))
            }
            result.put("actual",facts)
        }
        sessions.put(doc.put("sessionId",row.session))
    }
    val exercises = JSONArray()
    for (exercise in catalog) {
        val options = JSONArray()
        variations.filter { it.exerciseId == exercise.id }.forEach {
            options.put(JSONObject().put("variationId",it.id).put("variation",it.name))
        }
        exercises.put(JSONObject().put("exerciseId",exercise.id).put("name",exercise.name).put("variations",options))
    }
    return JSONObject().put("catalogId",catalogId).put("catalog",exercises).put("planResults",sessions)
        .put("instructions","""После обычного ответа верни отдельный блок JSON GymHelper v1. Копируй catalogId из справочника, не выдумывай exerciseId и variationId. Всегда пиши name и, если нужна, variation. Для новых названий опускай ID. Не копируй поля с подчёркиванием. В planResults ключ результата состоит из _key блока, двоеточия и номера круга или подхода с нуля. actual — факт, skip — причина пропуска, restBefore — секунды отдыха.
Для одного дня: {"format":"gymhelper","version":1,"name":"День","restSeconds":90,"blocks":[{"type":"exercise","name":"Жим","sets":[{"type":"warmup","weight":20,"reps":10},{"weight":40,"reps":[8,12],"alternative":{"weight":35,"reps":10,"condition":"Если тяжело"}},{"type":"dropset","stages":[{"weight":40,"reps":8},{"weight":25,"reps":"failure"}]}]},{"type":"superset","name":"Круг","rounds":3,"exercises":[{"name":"А","weight":[4,5],"reps":[10,12]},{"name":"Б","weight":null,"reps":12}]}]}
Неделя: {"format":"gymhelper","version":1,"workouts":[...до 7 объектов дней...]}. Дата date YYYY-MM-DD, durationMin, durationMax в минутах. notes на любом уровне. В упражнении alternatives — массив объектов name и ID для замены с теми же целями. Каждый подход отдельным объектом. Типы working, warmup, approach, dropset. Вес в кг, число, диапазон или null. Повторы целые, диапазон или failure. restSeconds по подходу, блоку или дню. Не добавляй комментарии внутрь JSON.""")
}
