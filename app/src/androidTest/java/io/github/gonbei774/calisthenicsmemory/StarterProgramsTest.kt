package io.github.gonbei774.calisthenicsmemory

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.ResolvedStarter
import io.github.gonbei774.calisthenicsmemory.data.StarterPrograms
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueLibrary
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape
import io.github.gonbei774.calisthenicsmemory.viewmodel.ProgramActions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** A starter is added as ordinary programs, reusing exercises the user has, and nothing is duplicated. */
@RunWith(AndroidJUnit4::class)
class StarterProgramsTest {
    private lateinit var database: AppDatabase
    private lateinit var actions: ProgramActions

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        actions = ProgramActions(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun resolved(id: String, owned: Set<Equipment>? = null): List<ResolvedStarter> {
        val starter = StarterPrograms.all.first { it.id == id }
        return starter.days.mapIndexed { index, day ->
            ResolvedStarter(
                "${id}_$index",
                day.items.map { item ->
                    item.slots.map { slot ->
                        val step: CatalogueStep = StarterPrograms.resolve(slot, owned)
                        step to CatalogueStepText("N ${step.id}", "d", "chain ${step.chainId}")
                    }
                },
            )
        }
    }

    @Test
    fun aSupersetStarterKeepsItsSupersetFirstAndShaped() = runBlocking {
        actions.addStarter(resolved("superset"), "(Copy)")

        val program = database.programDao().getProgramByName("superset_0")!!
        val loops = database.programLoopDao().getLoopsForProgramSync(program.id)
        val members = database.programExerciseDao().getExercisesForProgramSync(program.id)
        assertEquals(1, loops.size)
        assertEquals(0, loops.single().sortOrder)
        val inLoop = members.filter { it.loopId == loops.single().id }
        assertEquals(2, inLoop.size)
        assertTrue(inLoop.all { it.intervalSeconds == 0 && it.sets == 1 })
        assertTrue(isSupersetShape(inLoop.map { it.sets }))
        assertEquals(3, loops.single().rounds)
        // The straight exercises follow the pair in order.
        assertEquals(listOf(1, 2, 3), members.filter { it.loopId == null }.map { it.sortOrder }.sorted())
    }

    @Test
    fun addingTwiceMakesASecondProgramAndNoDuplicateExercises() = runBlocking {
        actions.addStarter(resolved("full_body"), "(Copy)")
        val exercises = database.exerciseDao().getAllExercises().first().size
        actions.addStarter(resolved("full_body"), "(Copy)")

        assertEquals(exercises, database.exerciseDao().getAllExercises().first().size)
        assertTrue(database.programDao().getProgramByName("full_body_0") != null)
        assertTrue(database.programDao().getProgramByName("full_body_0 (Copy)") != null)
    }

    @Test
    fun anExerciseTheUserAlreadyHasIsReusedWithItsTargetsUntouched() = runBlocking {
        val squat = Catalogue.step("squat.full")!!
        val text = CatalogueStepText("N squat.full", "mine", "chain squat")
        val mine = CatalogueLibrary.add(database, squat, text).exerciseId
        database.exerciseDao().getExerciseById(mine)!!.let { database.exerciseDao().updateExercise(it.copy(targetSets = 5, targetValue = 12)) }

        actions.addStarter(resolved("full_body"), "(Copy)")

        val after = database.exerciseDao().getExerciseById(mine)!!
        assertEquals(5, after.targetSets)
        assertEquals(12, after.targetValue)
        assertEquals(1, database.exerciseDao().getAllExercises().first().count { it.catalogId == "squat.full" })
    }

    @Test
    fun pushPullLegsAddsThreeProgramsListedInOrder() = runBlocking {
        assertEquals(3, actions.addStarter(resolved("ppl"), "(Copy)"))

        val ids = listOf("ppl_0", "ppl_1", "ppl_2").map { database.programDao().getProgramByName(it)!!.id }
        // The list shows the newest first, so Push (first) must be the newest.
        assertEquals(ids.sortedDescending(), ids)
    }

    @Test
    fun noEquipmentMeansNoStepThatNeedsAny() = runBlocking {
        StarterPrograms.all.forEach { actions.addStarter(resolved(it.id, emptySet()), "(Copy)") }

        assertTrue(database.exerciseDao().getAllExercises().first().mapNotNull { it.catalogId }.all { Catalogue.step(it)!!.equipment.isEmpty() })
    }
}
