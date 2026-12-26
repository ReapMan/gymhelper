package com.example.gymtracker

import com.example.gymtracker.plan.*
import com.example.gymtracker.data.model.*
import org.json.*
import org.junit.Assert.*
import org.junit.Test

class PlanTest {
    private val raw = javaClass.getResourceAsStream("/week.json")!!.bufferedReader().readText()
    @Test fun week() {
        val plans = PlanFormat.parse(raw)
        assertEquals(2,plans.size)
        plans.forEach(PlanFormat::validateStored)
        assertEquals(30,plans.last().objects("blocks").sumOf { it.members().size * it.rounds() })
        assertEquals(8,plans.last().objects("blocks").sumOf { it.members().size })
        assertEquals(2,plans.last().objects("blocks")[3].targets(4).size)
        assertNull(plans.last().objects("blocks")[3].targets(4).last().suggestReps())
    }
    @Test fun upperRepsAndWeightRule() {
        val t = PlanFormat.parse(raw).first().objects("blocks").first().members().first()
        assertEquals(12,t.suggestReps())
        assertEquals(60f,t.suggestWeight(60f))
        assertEquals(55f,t.suggestWeight(70f))
        assertEquals(55f,t.suggestWeight(null))
        assertNull(JSONObject().suggestWeight(null))
    }
    @Test fun invalidInput() {
        listOf("{}", "{\"app\":\"GymHelper\",\"sets\":[]}",raw+" {}", raw.replace("55,","9999,"),
            raw.replace("\"rounds\": 2","\"rounds\": 0"),raw.replace("\"version\": 1","\"version\": 2"),
            raw.replace("\"blocks\":","\"_results\":{},\"blocks\":")).forEach {
            assertThrows(Exception::class.java) { PlanFormat.parse(it) }
        }
    }
    @Test fun foreignIdsDoNotOverrideNames() {
        val ref=JSONObject().put("name","C").put("exerciseId",1)
        val catalog=listOf(Exercise(1,"A",1),Exercise(2,"C",1))
        PlanFormat.match(ref,catalog,emptyList(),false)
        assertEquals(2L,ref.getLong("_exercise"))
        val ambiguous=JSONObject().put("name","C")
        PlanFormat.match(ambiguous,catalog+Exercise(3,"C",1),emptyList(),false)
        assertFalse(ambiguous.has("_exercise"))
    }
    @Test fun failureRequiresActualReps() {
        val d=makeEntry(JSONObject().put("weight",9).put("reps","failure"),null,exerciseRef(Exercise(1,"A",1)),1)
        assertFalse(d.validEntry())
        d.put("reps","7").put("weight","9,5")
        assertTrue(d.validEntry())
        val result=d.asSet(3,123,true)
        assertEquals(9.5f,result.weightKg)
        assertEquals(7,result.reps)
        assertTrue(result.tags.contains("Дропсет"))
    }
    @Test fun includeUpdatedFactsAndSkips() {
        val results=JSONObject().put("a:0",JSONObject().put("setIds",JSONArray().put(13)))
            .put("a:1",JSONObject().put("setIds",JSONArray()).put("skip","занято"))
        val doc=JSONObject().put("_results",results)
        val set=WorkoutSet(13,1,1,null,1,55f,10)
        val export=planExport("catalog",emptyList(),emptyList(),listOf(PlanRow("run:1",1,doc.toString())),listOf(set))
        val r=export.objects("planResults").single().getJSONObject("_results")
        assertEquals(10,r.getJSONObject("a:0").objects("actual").single().getInt("reps"))
        assertEquals("занято",r.getJSONObject("a:1").getString("skip"))
    }
}
