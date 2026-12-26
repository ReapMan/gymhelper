package com.example.gymtracker.plan

import com.example.gymtracker.data.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Locale

data class PlanRow(val key: String, val session: Long?, val json: String)
data class Batch(val key: String, val sets: List<WorkoutSet>, val skip: String? = null, val rest: Long? = null)
fun JSONObject.objects(name: String): List<JSONObject> {
    val a = optJSONArray(name) ?: return emptyList()
    return List(a.length()) { a.getJSONObject(it) }
}
fun JSONObject.copyDoc() = JSONObject(toString())
fun JSONObject.members() = if (optString("type") == "superset") objects("exercises") else listOf(this)
fun JSONObject.options() = listOf(this) + objects("alternatives")
fun JSONObject.refs() = objects("blocks").flatMap { b -> b.members().flatMap { it.options() } }
fun JSONObject.rounds() = if (has("rounds")) getInt("rounds") else objects("sets").size
fun JSONObject.targets(round: Int): List<JSONObject> {
    val t = objects("sets").getOrNull(round) ?: this
    return if (t.has("stages")) t.objects("stages") else listOf(t)
}
fun JSONObject.stageKey(round: Int) = getString("_key") + ":" + round
fun JSONObject.done(key: String) = optJSONObject("_results")?.has(key) == true
fun JSONObject.rest(default: Long) = optLong("restSeconds", default)
fun JSONObject.label(): String = listOf(optString("name"),optString("variation")).filter { it.isNotBlank() }.joinToString(" · ")
fun JSONObject.range(field: String): List<Double> {
    if (isNull(field) || opt(field) == "failure") return emptyList()
    val value = get(field)
    val raw = if (value is JSONArray) {
        require(value.length() == 2)
        listOf(value.get(0),value.get(1))
    } else listOf(value)
    val nums = raw.map {
        require(it is Number)
        it.toDouble().also { n ->
            require(if (field == "weight") n in 0.0..5000.0 else n in 1.0..10000.0 && n % 1 == 0.0)
        }
    }
    require(nums.first() <= nums.last())
    return nums
}
fun JSONObject.suggestWeight(last: Float?): Float? {
    val bounds = range("weight")
    if (bounds.isEmpty()) return last
    return last?.takeIf { it in bounds.first().toFloat()..bounds.last().toFloat() } ?: bounds.first().toFloat()
}
fun JSONObject.suggestReps() = range("reps").lastOrNull()?.toInt()
fun JSONObject.goal(): String {
    fun label(field: String) = range(field).joinToString("–") { it.toString().removeSuffix(".0") }.ifBlank {
        if (opt(field) == "failure") "MAX" else "?"
    }
    return label("weight") + " × " + label("reps")
}

object PlanFormat {
    const val LIMIT = 512 * 1024
    private fun JSONObject.intIn(field: String, bounds: IntRange) {
        val n = get(field)
        require(n is Number && n.toDouble() == n.toInt().toDouble() && n.toInt() in bounds) { field }
    }
    private fun JSONObject.common() {
        if (has("restSeconds")) intIn("restSeconds", 0..86400)
        for (f in listOf("name","notes","variation","condition","reason","weightNote")) {
            if (has(f)) require(get(f) is String && getString(f).length <= 2000) { f }
        }
        require(keys().asSequence().none { it.startsWith("_") })
    }
    private fun checkRef(e: JSONObject) {
        e.common()
        require(e.optString("name").isNotBlank()) { "name" }
        for (field in listOf("exerciseId","variationId")) if (!e.isNull(field)) {
            val n = e.get(field)
            require(n is Number && n.toLong() > 0 && n.toDouble() == n.toLong().toDouble()) { field }
        }
    }
    private fun target(t: JSONObject, depth: Int = 0) {
        t.common()
        require(depth <= 2)
        if (t.has("stages")) {
            require(depth == 0 && t.optString("type") == "dropset" && t.getJSONArray("stages").length() in 2..30)
            t.objects("stages").forEach { target(it,1) }
        } else {
            require(t.optString("type","working") in listOf("exercise","working","warmup","approach","feeder","failure"))
            t.range("weight")
            require(t.opt("reps") == "failure" || t.range("reps").isNotEmpty()) { "reps" }
            if (t.has("alternative")) target(t.getJSONObject("alternative"),depth+1)
        }
    }
    fun parse(input: String): List<JSONObject> {
        require(input.length <= LIMIT)
        val raw = input.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        require(raw.startsWith("{") && raw.endsWith("}"))
        var depth = 0
        var quoted = false
        var escape = false
        for ((i,c) in raw.withIndex()) {
            if (escape) { escape = false; continue }
            if (quoted && c == '\\') escape = true
            else if (c == '"') quoted = !quoted
            else if (!quoted && c in "[{") require(++depth <= 24)
            else if (!quoted && c in "]}") require(--depth > 0 || i == raw.lastIndex)
        }
        require(!quoted && depth == 0)
        val root = JSONObject(raw)
        require(root.optString("format") == "gymhelper" && root.opt("version") == 1) { "gymhelper v1" }
        val plans = if (root.has("workouts")) root.objects("workouts") else listOf(root)
        require(plans.size in 1..7) { "workouts" }
        var total = 0
        plans.forEach { p ->
            p.common()
            require(p.optString("name").isNotBlank() && p.objects("blocks").size in 1..100)
            if (p.has("date")) {
                val date = p.getString("date")
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
                require(date.length == 10 && fmt.format(fmt.parse(date)!!) == date)
            }
            for (f in listOf("durationMin","durationMax")) if (p.has(f)) p.intIn(f,1..1440)
            require(p.optInt("durationMin",1) <= p.optInt("durationMax",1440))
            p.put("format","gymhelper").put("version",1)
            if (root.has("catalogId")) p.put("catalogId",root.getString("catalogId"))
            p.objects("blocks").forEach { b ->
                b.common()
                val multi = b.optString("type") == "superset"
                if (multi) {
                    b.intIn("rounds",1..100)
                    require(b.members().size in 2..20)
                } else require(b.optString("type","exercise") == "exercise" && !b.has("rounds"))
                b.members().forEach { e ->
                    checkRef(e)
                    if (e.has("alternatives")) require(e.getJSONArray("alternatives").length() in 1..12)
                    e.objects("alternatives").forEach { checkRef(it) }
                    if (e.has("sets")) {
                        val sets = e.objects("sets")
                        require(sets.size in 1..100 && (!multi || sets.size == b.rounds()))
                        sets.forEach { target(it) }
                    } else {
                        require(multi)
                        target(e)
                    }
                    total += b.rounds()
                    require(total <= 1500)
                }
                b.put("_key",UUID.randomUUID().toString())
            }
        }
        return plans
    }

    fun match(ref: JSONObject, catalog: List<Exercise>, variations: List<ExerciseVariation>, trusted: Boolean) {
        fun normalized(value: String) = value.trim().lowercase().replace('ё','е')
        val name = normalized(ref.getString("name"))
        val byId = catalog.find { it.id == ref.optLong("exerciseId",-1) }
        val match = when {
            byId != null && (trusted || normalized(byId.name)==name) -> byId
            else -> catalog.singleOrNull { normalized(it.name)==name }
        } ?: return
        ref.put("_exercise",match.id)
        val choices = variations.filter { it.exerciseId == match.id }
        val variant = ref.optString("variation")
        val v = choices.find { it.id == ref.optLong("variationId",-1) && (trusted || normalized(it.name)==normalized(variant)) }
            ?: choices.singleOrNull { normalized(it.name)==normalized(variant) }
        if (v != null) ref.put("_variation",v.id)
        else if (variant.isBlank() && ref.isNull("variationId")) ref.put("_variation",0)
    }
    fun validateStored(doc: JSONObject) {
        require(doc.getString("name").isNotBlank())
        doc.objects("blocks").forEach { b ->
            require(b.getString("_key").isNotBlank() && b.rounds() in 1..100)
            b.members().forEach { e ->
                require(e.getString("name").isNotBlank())
                if (e.has("sets")) {
                    require(e.objects("sets").size == b.rounds())
                    e.objects("sets").forEach { target(it) }
                } else if (!e.optBoolean("_free")) {
                    e.range("reps"); e.range("weight")
                }
            }
        }
    }
}
