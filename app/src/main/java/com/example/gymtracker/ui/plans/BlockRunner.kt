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
fun PlanRoadmap(vm: GymViewModel, session: WorkoutSession) {
    val rows by vm.planRows.collectAsState()
    val draft by vm.recording.collectAsState()
    val performing by vm.isPerformingSet.collectAsState()
    val busy by vm.planBusy.collectAsState()
    val doc = remember(rows,session) { vm.document(session) }
    val blocks = doc.objects("blocks")
    val active = if (draft.isBlank()) null else JSONObject(draft).optString("block")
    val catalog by vm.exercises.collectAsState()
    Column(verticalArrangement=Arrangement.spacedBy(Space.small),modifier=Modifier.padding(bottom=Space.inset)) {
        if (doc.optString("notes").isNotBlank()) Text(doc.getString("notes"))
        blocks.forEach { block ->
            val key = block.getString("_key")
            val count = (0 until block.rounds()).count { doc.done(block.stageKey(it)) }
            val passed = (0 until block.rounds()).count {
                doc.optJSONObject("_results")?.optJSONObject(block.stageKey(it))?.has("skip")==true
            }
            val names = block.members().joinToString("  +  ") { ref ->
                catalog.find { it.id==ref.optLong("_exercise") }?.name ?: ref.label()
            }
            Panel {
                if (block.has("rounds")) Accent(tr("Суперсет","Суперсет","სუპერსეტი")+block.optString("name").let { if (it.isBlank()) "" else " · "+it })
                Text(names,style=MaterialTheme.typography.titleMedium)
                val label = when {
                    active==key -> tr("Продолжить","Продовжити","გაგრძელება")
                    count == block.rounds() && passed>0 -> tr("Пропусков","Пропущено","გამოტოვებული")+" · "+passed
                    count == block.rounds() -> "✓"
                    else -> tr("Открыть","Відкрити","გახსნა")
                }
                Action("$label   $count / ${block.rounds()}", !busy && (active==key || active==null && !performing),
                    active==key || count==0 && blocks.firstOrNull()==block) { vm.planPage.value="run:$key" }
                if (block.optBoolean("_manual")) {
                    TextButton(onClick={
                        val next = doc.copyDoc().put("blocks",JSONArray(blocks.filterNot { it==block }))
                        block.members().forEach { ref -> catalog.find { it.id==ref.optLong("_exercise") }?.let(vm::addExerciseToPlan) }
                        vm.editBlocks(next)
                    },enabled=active==null && !busy) { Text(tr("Разъединить","Роз’єднати","გაყოფა")) }
                }
            }
        }
        Action(tr("+ Суперсет","+ Суперсет","+ სუპერსეტი"),active==null && !busy && !performing) { vm.planPage.value="group" }
        if (blocks.isNotEmpty() && vm.workoutPlan.collectAsState().value.isNotEmpty()) {
            Text(tr("Упражнения и записи","Вправи й записи","ვარჯიშები და ჩანაწერები"),
                style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(top=Space.small))
        }
    }
}

@Composable
internal fun BuildGroup(vm: GymViewModel,doc: JSONObject) {
    val catalog by vm.exercises.collectAsState()
    val variants by vm.allVariations.collectAsState()
    val plan by vm.workoutPlan.collectAsState()
    val selected = remember { mutableStateListOf<Exercise>() }
    val ids = remember { mutableStateMapOf<Long,Long>() }
    var rounds by remember { mutableStateOf("3") }
    var query by remember { mutableStateOf("") }
    val choices = (plan+catalog).distinctBy { it.id }.filter { it !in selected && it.name.contains(query,true) }
    LazyColumn(verticalArrangement=Arrangement.spacedBy(Space.small),contentPadding=PaddingValues(vertical=Space.page)) {
        item { Text(tr("Выбери упражнения в порядке выполнения. Результаты вводятся в конце круга.",
            "Обери вправи по черзі. Результати вводяться наприкінці кола.","აირჩიეთ ვარჯიშები რიგით. შედეგები შეიყვანეთ წრის ბოლოს.")) }
        itemsIndexed(selected,key={_,e->e.id}) { i,e ->
            Panel {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text("${i+1} · ${e.name}",Modifier.weight(1f))
                    TextButton({selected.add(i-1,selected.removeAt(i))},enabled=i>0) { Text("↑") }
                    TextButton({selected.remove(e)}) { Text("×") }
                }
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    variants.filter { it.exerciseId==e.id }.forEach { v ->
                        FilterChip(ids[e.id]==v.id,{ids[e.id]=if(ids[e.id]==v.id) 0 else v.id},{Text(v.name)})
                    }
                }
            }
        }
        item {
            Column(verticalArrangement=Arrangement.spacedBy(Space.small)) {
            OutlinedTextField(rounds,{rounds=it.filter(Char::isDigit).take(3)},label={Text(tr("Круги","Кола","წრეები"))},
                modifier=Modifier.fillMaxWidth(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
            Action(tr("Объединить","Об’єднати","გაერთიანება"),selected.size>=2 && (rounds.toIntOrNull() ?: 0) in 1..100,true) {
                val b = JSONObject().put("type","superset").put("_manual",true).put("_key",UUID.randomUUID().toString())
                    .put("rounds",rounds.toInt()).put("exercises",JSONArray(selected.map { e -> exerciseRef(e,variants.find { it.id==ids[e.id] }) }))
                val copy = doc.copyDoc()
                copy.getJSONArray("blocks").put(b)
                vm.editBlocks(copy)
            }
            OutlinedTextField(query,{query=it},label={Text(LocalAppStrings.current.searchPlaceholder)},modifier=Modifier.fillMaxWidth())
        }
        }
        itemsIndexed(choices) { _,e -> TextButton({selected.add(e)},Modifier.fillMaxWidth()) { Text("+  "+e.name) } }
    }
}

@Composable
internal fun RestLine(vm: GymViewModel) {
    val elapsed by vm.restSeconds.collectAsState()
    val target by vm.targetRestSeconds.collectAsState()
    val mode by vm.restTimerMode.collectAsState()
    val time = if (mode == com.example.gymtracker.ui.RestTimerMode.COUNTDOWN) target-elapsed else elapsed
    Accent("⏱  "+(if (time<0) "+" else "")+"%02d:%02d".format(kotlin.math.abs(time)/60,kotlin.math.abs(time)%60))
}

@Composable
internal fun RunBlock(vm: GymViewModel, doc: JSONObject,session: WorkoutSession,key: String) {
    val block = doc.objects("blocks").find { it.optString("_key")==key } ?: return
    val current by vm.recording.collectAsState()
    val busy by vm.planBusy.collectAsState()
    val all by vm.exercises.collectAsState()
    val variants by vm.allVariations.collectAsState()
    val sets by vm.activeSessionSets.collectAsState()
    val data = remember(current) { current.takeIf { it.isNotBlank() }?.let { JSONObject(it) } }
    val round = (0 until block.rounds()).firstOrNull { !doc.done(block.stageKey(it)) } ?: block.rounds()
    val stageKey = block.stageKey(round)
    val multi = block.has("rounds")
    val entries = block.members()
    val selected = remember(key) { mutableStateMapOf<Int,Int>() }
    val alt = remember(stageKey) { mutableStateMapOf<Int,Boolean>() }
    var reason by remember(stageKey) { mutableStateOf("") }
    var skipping by remember(stageKey) { mutableStateOf(false) }
    var more by remember(stageKey) { mutableStateOf(false) }
    val previous = remember(stageKey) { mutableStateMapOf<String,WorkoutSet?>() }
    val picking = entries.mapIndexed { i,e ->
        val idx = selected[i] ?: data?.optJSONObject("choices")?.optInt("$key:$i",0) ?: doc.optJSONObject("_choices")?.optInt("$key:$i",0) ?: 0
        e.options().getOrElse(idx) { e }
    }
    fun targets(i: Int) = entries[i].targets(minOf(round,block.rounds()-1)).map {
        if (alt[i]==true || data?.optJSONObject("alternates")?.optBoolean(i.toString())==true) it.optJSONObject("alternative") ?: it else it
    }
    val rest = entries.first().objects("sets").getOrNull(round)?.optLong("restSeconds",-1)?.takeIf { it>=0 }
        ?: block.rest(doc.rest(-1)).takeIf { it>=0 }
    val lastKey = picking.joinToString { "${it.optLong("_exercise")}:${it.optLong("_variation")}" }
    var loaded by remember(lastKey,stageKey) { mutableStateOf(false) }
    LaunchedEffect(lastKey,stageKey) {
        picking.forEachIndexed { i,ref ->
            val id=ref.optLong("_exercise")
            val v=ref.optLong("_variation").takeIf { it>0 }
            previous["$i"] = sets.lastOrNull { it.exerciseId==id && it.variationId==v } ?: vm.previousFor(id,v)
        }
        loaded=true
    }
    val valid = picking.all { ref ->
        all.any { it.id==ref.optLong("_exercise") } && (ref.optLong("_variation")==0L ||
            variants.any { it.exerciseId==ref.optLong("_exercise") && it.id==ref.optLong("_variation") })
    }
    val doing = data?.optString("phase")=="perform"
    val editing = data?.optString("phase")=="record"
    val result = doc.optJSONObject("_results")
    val scroll = rememberScrollState()
    LaunchedEffect(stageKey,editing) { scroll.scrollTo(0) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(vertical=Space.small),
            verticalArrangement=Arrangement.spacedBy(Space.inset)) {
            if (!doing && (editing || round>0)) RestLine(vm)
            if (multi) Accent(block.optString("name").ifBlank { tr("Суперсет","Суперсет","სუპერსეტი") })
            if (multi && block.has("notes")) Text(block.getString("notes"))
            if (round < block.rounds() || data!=null || more) {
                Text((if (multi) tr("Круг","Коло","წრე") else tr("Подход","Підхід","სეტი"))+
                    "  ${minOf(round+1,block.rounds())} / ${block.rounds()}",style=MaterialTheme.typography.titleLarge)
                if (editing && data != null) {
                    RoundEditor(data,vm)
                } else {
                    entries.forEachIndexed { i,e ->
                        val ref = picking[i]
                        Panel {
                            Accent("${i+1} · "+ref.label())
                            if (e.options().size>1 && !doing) e.options().forEachIndexed { j,option ->
                                FilterChip(ref===option,{selected[i]=j},{Text(option.label())})
                            }
                            if (ref.has("notes")) Text(ref.getString("notes"))
                            val target = e.objects("sets").getOrNull(minOf(round,block.rounds()-1))
                            if (target?.has("stages")==true) Text(target.optString("notes"))
                            if (!e.optBoolean("_free")) {
                                targets(i).forEachIndexed { j,t ->
                                    Text((if (j>0) "↳  " else "")+t.goal(),style=MaterialTheme.typography.headlineSmall)
                                    val info = listOf(kindName(t),t.optString("weightNote"),t.optString("notes")).filter { it.isNotBlank() }
                                    if (info.isNotEmpty()) Text(info.joinToString(" · "))
                                }
                                target?.optJSONObject("alternative")?.let { option ->
                                    if (!doing) FilterChip(alt[i]==true,{alt[i]=alt[i]!=true},{Text(option.optString("condition")+" · "+option.goal())})
                                }
                            }
                            previous["$i"]?.let { Text(tr("Последний","Останній","ბოლო")+"  ${it.weightKg} × ${it.reps}") }
                        }
                    }
                    if (!valid) Text(tr("Упражнение или вариант удалены","Вправу або варіант видалено","ვარჯიში ან ვარიანტი წაშლილია"))
                    if (rest!=null) Text(tr("Отдых","Відпочинок","დასვენება")+" · "+rest+" s")
                    if (!doing && round<block.rounds()) {
                        TextButton({skipping=!skipping}) {Text(tr("Пропустить","Пропустити","გამოტოვება"))}
                        if (skipping) {
                            OutlinedTextField(reason,{reason=it},label={Text(tr("Причина (необязательно)","Причина (за бажанням)","მიზეზი (სურვილისამებრ)"))})
                            Action(tr("Подтвердить пропуск","Підтвердити пропуск","გამოტოვება"),!busy) {
                                vm.recordBatch(stageKey,emptyList(),reason.trim())
                            }
                        }
                    }
                }
            } else Accent(tr("Блок завершён","Блок завершено","ბლოკი დასრულდა"))
            if (round>0) repeat(minOf(round,block.rounds())) { r ->
                result?.optJSONObject(block.stageKey(r))?.let { item ->
                    val ids=item.getJSONArray("setIds")
                    val actual=(0 until ids.length()).mapNotNull { n -> sets.find { it.id==ids.optLong(n) } }
                    Text("${r+1} · "+if (item.has("skip")) "— "+item.optString("skip") else
                        actual.joinToString("  ·  ") { "${it.weightKg} × ${it.reps}" })
                }
            }
            if (data!=null) TextButton({vm.cancelEntry()},enabled=!busy) {Text(LocalAppStrings.current.cancelBtn)}
        }
        when {
            editing && data!=null -> {
                val rows = data.objects("entries")
                val omitted = data.optJSONObject("omitted")
                val completed = rows.filter { omitted?.has(it.getInt("member").toString())!=true }
                Action(LocalAppStrings.current.saveBtn,!busy && completed.isNotEmpty() && completed.all { it.validEntry() },true) {
                    val facts = completed.map { row -> row.asSet(session.id,data.getLong("time"),
                        rows.count { it.optInt("member")==row.optInt("member") }>1) }
                    val choices = data.getJSONObject("choices")
                    omitted?.let { choices.put(data.getString("key")+":omitted",it) }
                    choices.put(data.getString("key")+":alternatives",data.optJSONObject("alternates") ?: JSONObject())
                    vm.recordBatch(data.getString("key"),facts,choices=choices)
                }
            }
            doing && data!=null -> Action(if (multi) tr("Закончить круг","Закінчити коло","წრის დასრულება") else LocalAppStrings.current.finishSet,!busy,true) {
                vm.endRound(data,rest)
            }
            round>=block.rounds() && !more -> {
                Action(tr("+ Дополнительный подход","+ Додатковий підхід","+ დამატებითი სეტი"),!busy) { more=true }
                Action(LocalAppStrings.current.toRoadmap,primary=true) {vm.planPage.value=""}
            }
            else -> Action(if (multi) tr("Начать круг","Почати коло","წრის დაწყება") else LocalAppStrings.current.startSet,
                valid && loaded && !busy,true) {
                val list=JSONArray()
                val choices=doc.optJSONObject("_choices")?.copyDoc() ?: JSONObject()
                picking.forEachIndexed { i,ref ->
                    choices.put("$key:$i",entries[i].options().indexOf(ref))
                    targets(i).forEachIndexed { j,t -> list.put(makeEntry(t,previous["$i"],ref,j).put("member",i)) }
                }
                vm.beginRound(JSONObject().put("key",if (more) "$key:extra:"+UUID.randomUUID() else stageKey)
                    .put("choices",choices).put("alternates",JSONObject().apply { alt.forEach { (i,v) -> put(i.toString(),v) } }).put("block",key).put("entries",list))
                more=false
            }
        }
    }
}

@Composable
internal fun kindName(t: JSONObject) = when(t.optString("type")) {
    "warmup" -> LocalAppStrings.current.tagWarmup
    "approach","feeder" -> tr("Подводка","Підвідний","მოსამზადებელი")
    "working" -> tr("Рабочий","Робочий","სამუშაო")
    else -> ""
}

@Composable
fun PlanHistory(vm: GymViewModel, id: Long, sets: List<WorkoutSet>) {
    val rows by vm.planRows.collectAsState()
    val doc = remember(rows,id) { rows.find { it.session==id }?.let { JSONObject(it.json) } } ?: return
    if (doc.objects("blocks").isEmpty()) return
    var show by remember { mutableStateOf(false) }
    TextButton({show=!show}) { Text(tr("План и факт","План і факт","გეგმა და შედეგი")) }
    if (!show) return
    val results=doc.optJSONObject("_results")
    doc.objects("blocks").forEach { b ->
        Panel {
            Accent(b.members().joinToString(" + ") { it.label() })
            repeat(b.rounds()) { round ->
                val item=results?.optJSONObject(b.stageKey(round))
                val omitted = doc.optJSONObject("_choices")?.optJSONObject(b.stageKey(round)+":omitted")
                omitted?.keys()?.forEach { member ->
                    Text("— "+b.members()[member.toInt()].label()+" · "+omitted.optString(member))
                }
                val goal=b.members().joinToString(" + ") { e -> if(e.optBoolean("_free")) "—" else e.targets(round).joinToString(" → ") { it.goal() } }
                val ids=item?.optJSONArray("setIds")
                val actual=if (ids==null) "" else (0 until ids.length()).mapNotNull { n -> sets.find { it.id==ids.optLong(n) } }
                    .joinToString(" · ") { "${it.weightKg} × ${it.reps}" }
                Text("${round+1}.  $goal")
                Text(when {
                    item==null -> "—"
                    item.has("skip") -> tr("Пропуск","Пропуск","გამოტოვება")+" "+item.optString("skip")
                    else -> actual.ifBlank { "—" }
                },color=MaterialTheme.colorScheme.primary)
            }
        }
    }
}
