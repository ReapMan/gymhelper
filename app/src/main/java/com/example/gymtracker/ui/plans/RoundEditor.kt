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
internal fun EntryFields(row: JSONObject, update: () -> Unit) {
    val strings=LocalAppStrings.current
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(Space.small)) {
        listOf("weight","reps").forEach { field ->
            val weight=field=="weight"
            val raw=row.optString(field)
            OutlinedTextField(raw, { v ->
                row.put(field,v.take(9))
                update()
            },Modifier.weight(1f),singleLine=true,
                isError=raw.isNotEmpty() && if (weight) row.weightValue()==null else row.repValue()==null,
                label={Text(if (weight) strings.weightLabel else strings.repsLabel)},
                keyboardOptions=KeyboardOptions(keyboardType=if (weight) KeyboardType.Decimal else KeyboardType.Number))
        }
    }
}

@Composable
internal fun RoundEditor(data: JSONObject, vm: GymViewModel) {
    val rows=data.objects("entries")
    val feelings by vm.availableFeelings.collectAsState()
    fun save(items: List<JSONObject> = rows) { vm.saveDraft(data.put("entries",JSONArray(items))) }
    rows.forEachIndexed { index,row ->
        val member=row.getInt("member")
        val drop=row.optInt("stage")>0
        val omitted = data.optJSONObject("omitted") ?: JSONObject()
        val field = member.toString()
        if (drop && omitted.has(field)) return@forEachIndexed
        Panel {
            if (!drop) Accent(row.getString("name"))
            else Text("↳ "+LocalAppStrings.current.tagDrop+" "+row.optInt("stage"))
            if (!drop && rows.any { it.getInt("member")!=member }) {
                TextButton({
                    if (omitted.has(field)) omitted.remove(field) else omitted.put(field,"")
                    data.put("omitted",omitted)
                    save()
                }) { Text(if (omitted.has(field)) tr("Вернуть","Повернути","დაბრუნება") else tr("Пропустить","Пропустити","გამოტოვება")) }
                if (omitted.has(field)) {
                    OutlinedTextField(omitted.optString(field),{omitted.put(field,it);save()},
                        label={Text(tr("Причина","Причина","მიზეზი"))})
                    return@Panel
                }
            }
            if (row.optString("goal").isNotBlank()) Text(tr("План","План","გეგმა")+" · "+row.optString("goal"))
            if (row.optString("note").isNotBlank()) Text(row.optString("note"))
            EntryFields(row) {save()}
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(Space.small)) {
                FilterChip(row.optBoolean("failure"),{row.put("failure",!row.optBoolean("failure"));save()},{Text(LocalAppStrings.current.tagFailure)})
                feelings.forEach { f ->
                    FilterChip(row.optString("feeling")==f,{row.put("feeling",if(row.optString("feeling")==f) "" else f); save()},{Text(f)})
                }
            }
            OutlinedTextField(row.optString("comment"),{row.put("comment",it.take(1000));save()},Modifier.fillMaxWidth(),
                label={Text(LocalAppStrings.current.workoutNotesPlaceholder)})
            if (rows.getOrNull(index+1)?.optInt("member")!=member) {
                if (drop) TextButton({save(rows.filterIndexed { n,_ -> n!=index })}) {
                    Text(tr("Убрать сброс","Прибрати скидання","საფეხურის წაშლა"))
                }
                TextButton({
                    val next=JSONObject().put("member",member).put("name",row.getString("name")).put("exercise",row.getLong("exercise"))
                        .put("variation",row.optLong("variation")).put("stage",row.optInt("stage")+1)
                    save(rows.toMutableList().apply { add(index+1,next) })
                }) {Text(tr("+ Сброс веса","+ Скидання ваги","+ წონის შემცირება"))}
            }
        }
    }
}

@Composable
internal fun DropFields(drops: List<JSONObject>, change: (List<JSONObject>)->Unit) {
    drops.forEachIndexed { i,row ->
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("↳ "+LocalAppStrings.current.tagDrop+" "+(i+1),Modifier.weight(1f))
            TextButton({change(drops.filterIndexed { j,_-> i!=j })}) { Text("×") }
        }
        EntryFields(row) {change(drops.map { it.copyDoc() })}
    }
    TextButton({change(drops+JSONObject())}) {Text(tr("+ Сброс веса","+ Скидання ваги","+ წონის შემცირება"))}
}
