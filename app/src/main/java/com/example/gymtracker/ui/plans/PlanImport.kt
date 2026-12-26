package com.example.gymtracker.ui.plans

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.gymtracker.data.model.*
import com.example.gymtracker.plan.*
import com.example.gymtracker.ui.GymViewModel
import com.example.gymtracker.ui.i18n.*
import com.example.gymtracker.ui.theme.*
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID

@Composable
internal fun tr(ru: String, uk: String, ka: String) = when (LocalAppStrings.current) {
    StringsUk -> uk
    StringsKa -> ka
    else -> ru
}

@Composable
internal fun Action(label: String, enabled: Boolean = true, primary: Boolean = false, click: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = if (primary) GymSize.primary else GymSize.touch)
    if (primary) Button(click,modifier,enabled,shape=Corners.card) { Text(label) }
    else OutlinedButton(click,modifier,enabled,shape=Corners.control) { Text(label) }
}

@Composable
internal fun Panel(body: @Composable ColumnScope.() -> Unit) {
    Surface(shape=Corners.card, color=MaterialTheme.colorScheme.surface, modifier=Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Space.page), verticalArrangement=Arrangement.spacedBy(Space.small),content=body)
    }
}

@Composable
internal fun Accent(text: String) {
    Text(text, style=MaterialTheme.typography.titleMedium, color=MaterialTheme.colorScheme.primary)
}

@Composable
internal fun ImportAction(vm: GymViewModel, library: Boolean = false) {
    val plans by vm.planRows.collectAsState()
    val today = java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US).format(java.util.Date())
    val due = remember(plans,today) { plans.filter { it.session == null }.firstOrNull {
        JSONObject(it.json).optString("date") == today
    } }
    if (!library && due != null) {
        TextButton(onClick={ vm.planPage.value="library" }) {
            Text(tr("Сегодня","Сьогодні","დღეს")+" · "+JSONObject(due.json).optString("name"))
        }
    }
    Action(if (library) tr("Планы и импорт","Плани та імпорт","გეგმები და იმპორტი") else
        tr("Импортировать план","Імпортувати план","გეგმის იმპორტი")) {
        if (library) vm.planPage.value="library" else vm.openImport()
    }
}

@Composable
fun PlanHost(vm: GymViewModel) {
    val page by vm.planPage.collectAsState()
    if (page.isEmpty()) return
    val error by vm.planError.collectAsState()
    val busy by vm.planBusy.collectAsState()
    val session by vm.activeSession.collectAsState()
    val rows by vm.planRows.collectAsState()
    val doc = remember(rows,session) { session?.let { vm.document(it) } }
    fun close() {
        if (!busy) { vm.planPage.value=""; vm.planError.value=false }
    }
    Dialog(onDismissRequest={ close() },properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(color=MaterialTheme.colorScheme.background,modifier=Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal=Space.page),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Row(Modifier.widthIn(max=GymSize.readable).fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text(when(page) {
                        "library" -> tr("Мои планы","Мої плани","ჩემი გეგმები")
                        "import" -> tr("Импорт плана","Імпорт плану","გეგმის იმპორტი")
                        "group" -> tr("Суперсет","Суперсет","სუპერსეტი")
                        else -> session?.title.orEmpty()
                    },Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,maxLines=2)
                    TextButton(onClick={close()}) { Text(tr("Закрыть","Закрити","დახურვა")) }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (error) Text(tr("Проверь данные и повтори","Перевір дані й повтори","შეამოწმეთ მონაცემები"),color=MaterialTheme.colorScheme.error)
                Box(Modifier.widthIn(max=GymSize.readable).fillMaxWidth().weight(1f)) {
                    key(page) {
                        when (page) {
                            "library" -> Library(vm,rows.filter { it.session == null },session == null && !busy)
                            "import" -> ImportPage(vm,session == null && !busy)
                            "preview" -> {
                                val p = remember { JSONObject(vm.planInput.value) }
                                LazyColumn(verticalArrangement=Arrangement.spacedBy(Space.inset)) {
                                    item { Summary(p) }
                                    itemsIndexed(p.objects("blocks")) { _,block -> Panel { BlockPreview(block) } }
                                    item { Action(tr("Начать","Почати","დაწყება"),session==null && !busy,true) {vm.acceptPlans(listOf(p),true)} }
                                }
                            }
                            "group" -> if (doc != null) BuildGroup(vm,doc)
                            else -> if (doc != null && session != null) RunBlock(vm,doc,session!!,page.removePrefix("run:"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Library(vm: GymViewModel, rows: List<PlanRow>, ready: Boolean) {
    var deleting by remember { mutableStateOf<String?>(null) }
    LazyColumn(verticalArrangement=Arrangement.spacedBy(Space.inset),contentPadding=PaddingValues(vertical=Space.page)) {
        item { ImportAction(vm) }
        itemsIndexed(rows.sortedBy { JSONObject(it.json).optString("date","9999") },key={_,r->r.key}) { _,row ->
            val p = remember(row) { JSONObject(row.json) }
            Panel {
                Summary(p)
                Action(tr("Начать","Почати","დაწყება"),ready,true) { vm.acceptPlans(listOf(p),true) }
                Row {
                    TextButton({ vm.planInput.value=row.json; vm.planPage.value="preview" }) {
                        Text(tr("Посмотреть","Переглянути","ნახვა"))
                    }
                    TextButton({deleting=row.key}) { Text(tr("Удалить","Видалити","წაშლა")) }
                }
            }
        }
    }
    deleting?.let { id ->
        AlertDialog(onDismissRequest={deleting=null},title={Text(tr("Удалить сохранённый план?","Видалити збережений план?","წავშალოთ გეგმა?"))},
            confirmButton={TextButton({vm.removePlan(id); deleting=null}) { Text(tr("Удалить","Видалити","წაშლა")) }},
            dismissButton={TextButton({deleting=null}) { Text(LocalAppStrings.current.cancelBtn) }})
    }
}

@Composable
private fun Summary(p: JSONObject) {
    Accent(p.getString("name"))
    val count = p.objects("blocks").sumOf { it.rounds() * it.members().size }
    val minutes = listOf("durationMin","durationMax").filter { p.has(it) }.map { p.getInt(it) }.distinct().joinToString("–")
    Text(listOfNotNull(p.optString("date").ifBlank { null }, if (minutes.isNotEmpty()) "$minutes min" else null,
        tr("Подходы","Підходи","სეტები")+" · $count", if (p.has("restSeconds")) "⏱ ${p.getInt("restSeconds")} s" else null).joinToString("   "))
    if (p.optString("notes").isNotBlank()) Text(p.getString("notes"))
}

@Composable
private fun ImportPage(vm: GymViewModel, ready: Boolean) {
    val text by vm.planInput.collectAsState()
    val exercises by vm.exercises.collectAsState()
    val variants by vm.allVariations.collectAsState()
    val busy by vm.planBusy.collectAsState()
    val context = LocalContext.current
    val file = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::readPlan) }
    var parsed by remember(text) { mutableStateOf<List<JSONObject>>(emptyList()) }
    var invalid by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    if (parsed.isEmpty()) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical=Space.page),verticalArrangement=Arrangement.spacedBy(Space.inset)) {
            Text(tr("Вставь JSON одного дня или недели. До подтверждения база не изменится.",
                "Встав JSON дня або тижня. До підтвердження база не зміниться.",
                "ჩასვით დღის ან კვირის JSON. დადასტურებამდე ბაზა არ შეიცვლება."))
            Action(tr("Вставить из буфера","Вставити з буфера","ჩასმა")) {
                val clip = context.getSystemService(android.content.ClipboardManager::class.java).primaryClip
                vm.openImport(clip?.getItemAt(0)?.text?.toString().orEmpty().take(PlanFormat.LIMIT+1))
                invalid = false
            }
            Action(tr("Открыть файл","Відкрити файл","ფაილის გახსნა")) { file.launch(arrayOf("*/*")) }
            OutlinedTextField(text,{vm.planInput.value=it.take(PlanFormat.LIMIT+1); invalid=false},Modifier.fillMaxWidth(),
                label={Text("GymHelper JSON v1")},minLines=4,maxLines=9)
            if (invalid) Text(tr("Неверный формат GymHelper v1. Проверь JSON, диапазоны и количество дней.",
                "Перевір формат JSON, діапазони та кількість днів.","შეამოწმეთ JSON, დიაპაზონები და დღეების რაოდენობა."),color=MaterialTheme.colorScheme.error)
            Action(tr("Проверить план","Перевірити план","გეგმის შემოწმება"),text.isNotBlank() && exercises.isNotEmpty(),true) {
                try {
                    parsed = PlanFormat.parse(text).onEach { p ->
                        p.refs().forEach { PlanFormat.match(it,exercises,variants,p.optString("catalogId")==vm.catalogId) }
                    }
                    invalid=false
                } catch (_: Exception) { invalid=true }
            }
        }
        return
    }
    val complete = remember(revision,parsed) { parsed.all { p -> p.refs().all {
        (it.has("_exercise") || it.has("_createGroup")) && (it.has("_variation") || it.has("_newVariation"))
    } } }
    LazyColumn(verticalArrangement=Arrangement.spacedBy(Space.inset),contentPadding=PaddingValues(vertical=Space.page)) {
        item { TextButton({parsed=emptyList()}) { Text(tr("Изменить JSON","Змінити JSON","JSON-ის შეცვლა")) } }
        parsed.forEach { p ->
            item { Panel { Summary(p) } }
            itemsIndexed(p.objects("blocks")) { _,block ->
                Panel { BlockPreview(block,vm,revision) { revision++ } }
            }
            item { Action(tr("Запустить этот день","Почати цей день","ამ დღის დაწყება"),ready && (complete || p.refs().all { (it.has("_exercise") || it.has("_createGroup")) && (it.has("_variation") || it.has("_newVariation")) })) {vm.acceptPlans(listOf(p),true)} }
        }
        item { Action(tr("Сохранить планы","Зберегти плани","გეგმების შენახვა")+" · "+parsed.size,complete && !busy,true) {
            vm.acceptPlans(parsed,false)
        } }
    }
}

@Composable
internal fun BlockPreview(block: JSONObject, vm: GymViewModel? = null, revision: Int = 0, changed: () -> Unit = {}) {
    if (block.has("rounds")) {
        Accent(block.optString("name").ifBlank { tr("Суперсет","Суперсет","სუპერსეტი") }+" · ×"+block.rounds())
        if (block.has("notes")) Text(block.getString("notes"))
    }
    block.members().forEach { e ->
        e.options().forEachIndexed { index, ref ->
            Text((if (index==0) "" else tr("Или ","Або ","ან "))+ref.label(),style=MaterialTheme.typography.titleMedium)
            if (vm != null) ResolveRef(vm,ref,revision,changed)
            if (ref.has("notes")) Text(ref.getString("notes"))
        }
        repeat(if (e.has("sets")) e.objects("sets").size else 1) { i ->
            val target = e.objects("sets").getOrNull(i) ?: e
            Text(listOf("${i+1}   "+e.targets(i).joinToString("  →  ") { it.goal() },kindName(target),target.optString("notes")).filter { it.isNotBlank() }.joinToString(" · "))
            target.optJSONObject("alternative")?.let { Text(it.optString("condition")+" · "+it.goal()) }
        }
    }
}

@Composable
private fun ResolveRef(vm: GymViewModel,ref: JSONObject,revision: Int,changed: ()->Unit) {
    val catalog by vm.exercises.collectAsState()
    val variants by vm.allVariations.collectAsState()
    val groups by vm.muscleGroups.collectAsState()
    var expand by remember(ref) { mutableStateOf(false) }
    val id = remember(revision,ref) { ref.optLong("_exercise",-1) }
    val current = catalog.find { it.id==id }
    val group = groups.find { it.id==ref.optLong("_createGroup",-1) }
    val variant = variants.find { it.id==ref.optLong("_variation",-1) }
    val resolved = (current!=null || group!=null) && (ref.has("_variation") || ref.has("_newVariation"))
    val label = listOfNotNull(current?.name,group?.let { "+ "+it.name },variant?.name,
        if (ref.has("_newVariation")) "+ "+ref.optString("variation") else null).joinToString(" · ")
    TextButton({expand=!expand}) {
        Text(if (resolved) "✓ $label" else tr("Выбрать соответствие","Вибрати відповідність","შესაბამისობის არჩევა"))
    }
    if (expand) {
        var query by remember { mutableStateOf("") }
        OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,label={Text(LocalAppStrings.current.searchPlaceholder)})
        fun choose(ex: Long?, groupId: Long?) {
            ref.put("_exercise",ex).put("_createGroup",groupId)
            ref.remove("_newVariation")
            ref.remove("_variation")
            if (ref.optString("variation").isBlank() && ref.isNull("variationId")) ref.put("_variation",0)
            changed()
        }
        catalog.filter { it.name.contains(query,true) }.take(12).forEach { ex ->
            TextButton({ choose(ex.id,null) }) { Text("${ex.name} · #${ex.id}") }
        }
        Text(tr("Создать в группе","Створити у групі","ჯგუფში შექმნა"))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            groups.forEach { g -> TextButton({choose(null,g.id)}) { Text("+ "+g.name) } }
        }
        if (group!=null || current!=null) {
            fun pick(v: Long?) {
                ref.put("_variation",v)
                if (v==null) ref.put("_newVariation",true) else ref.remove("_newVariation")
                expand=false
                changed()
            }
            Accent(label)
            TextButton({pick(0L)}) { Text(tr("Без варианта","Без варіанта","ვარიანტის გარეშე")) }
            variants.filter { it.exerciseId==id }.forEach { v -> TextButton({pick(v.id)}) { Text(v.name) } }
            if (ref.optString("variation").isNotBlank()) TextButton({pick(null)}) { Text("+ "+ref.getString("variation")) }
        }
    }
}
