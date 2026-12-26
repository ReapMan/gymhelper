package com.example.gymtracker

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gymtracker.data.database.GymDatabaseHelper
import com.example.gymtracker.data.backup.GymBackupManager
import com.example.gymtracker.data.model.*
import com.example.gymtracker.plan.*
import kotlinx.coroutines.runBlocking
import org.json.*
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlanDatabaseTest {
    @Test fun rollbackAndRestore() = runBlocking<Unit> {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "fixture-" + java.util.UUID.randomUUID() + ".db"
        val helper = GymDatabaseHelper(ctx,name)
        try {
            val catalog = helper.getAllExercisesSync()
            val ex = catalog.first()
            val sid = helper.createSession("Fixture", 100,200,"notes")
            val set = WorkoutSet(sessionId=sid,exerciseId=ex.id,setNumber=1,weightKg=42.5f,reps=10)
            val id = helper.insertSet(set)
            val original = helper.getAllSets()
            val old = JSONObject(GymBackupManager.createFullBackupJson(helper,null))
            old.remove("planDocuments")
            old.put("formatVersion",2)
            assertFalse(helper.restoreDatabaseFromBackup("""{"format":"gymhelper","version":1}"""))
            assertEquals(original,helper.getAllSets())
            val corrupt = JSONObject(old.toString())
            corrupt.getJSONArray("sets").getJSONObject(0).put("exerciseId", -999)
            assertFalse(helper.restoreDatabaseFromBackup(corrupt.toString()))
            assertEquals(original,helper.getAllSets())
            assertTrue(helper.restoreDatabaseFromBackup(old.toString()))
            assertEquals(id,helper.getAllSets().single().id)
            val plan = PlanFormat.parse("""{"format":"gymhelper","version":1,"name":"X","blocks":[{"name":"X","sets":[{"weight":10,"reps":10}]}]}""").single()
            plan.refs().single().put("_exercise",ex.id).put("_variation",0)
            helper.importPlans(listOf(plan.toString()),false)
            helper.importPlans(listOf(plan.toString()),true)
            val run=helper.planRows.value.first { it.session!=null }
            val session=run.session!!
            val entry=set.copy(sessionId=session)
            val key=plan.objects("blocks").first().stageKey(0)
            val bad=Batch(key,listOf(entry,entry.copy(exerciseId=-1L)))
            assertTrue(runCatching {helper.commitRound(session,run.json,run.json,listOf(bad))}.isFailure)
            assertEquals(original,helper.getAllSets())
            helper.commitRound(session,run.json,run.json,listOf(Batch(key,listOf(entry,entry.copy(weightKg=9f)))))
            assertTrue(runCatching {helper.commitRound(session,run.json,run.json,listOf(bad))}.isFailure)
            val backup=GymBackupManager.createFullBackupJson(helper,null)
            val saved=helper.getAllSets()
            assertEquals(3,saved.size)
            assertTrue(helper.restoreDatabaseFromBackup(backup))
            assertEquals(saved,helper.getAllSets())
            assertEquals(2,helper.planRows.value.size)
            assertTrue(JSONObject(helper.planRows.value.first { it.session==session }.json).done(key))
        } finally {
            helper.close()
            ctx.deleteDatabase(name)
            Unit
        }
    }
}
