package com.kalos.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kalos.app.core.data.repository.ProgramRepositoryImpl
import com.kalos.app.core.database.KalosDatabase
import com.kalos.app.core.database.entity.ProgramWorkoutEntity
import com.kalos.app.core.database.entity.TrainingProgramEntity
import com.kalos.app.core.database.entity.WorkoutTemplateEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgramRepositoryTest {

    private lateinit var db: KalosDatabase
    private lateinit var programs: ProgramRepositoryImpl

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), KalosDatabase::class.java)
            .allowMainThreadQueries().build()
        programs = ProgramRepositoryImpl(db, db.programDao(), db.workoutTemplateDao())
    }

    @After
    fun tearDown() = db.close()

    private suspend fun days(programId: Long) =
        db.programDao().getWorkoutsForProgramOnce(programId).map { it.dayOfWeek to it.templateId }

    @Test
    fun movingAWorkoutFreesItsDayAndReplacesOnlyTheHolderOfTheNewOne(): Unit = runBlocking {
        val fullBody = db.workoutTemplateDao().upsert(WorkoutTemplateEntity(name = "Full body"))
        val legs = db.workoutTemplateDao().upsert(WorkoutTemplateEntity(name = "Jambes"))
        val force = db.programDao().upsert(TrainingProgramEntity(name = "Force"))
        listOf(1 to fullBody, 2 to legs, 3 to fullBody, 5 to fullBody, 6 to legs).forEach { (day, template) ->
            db.programDao().upsertWorkout(ProgramWorkoutEntity(programId = force, templateId = template, dayOfWeek = day))
        }

        programs.linkTemplate(fullBody, force, 2, from = programs.getLinksForTemplate(fullBody).first { it.dayOfWeek == 1 })

        assertEquals(listOf(2 to fullBody, 3 to fullBody, 5 to fullBody, 6 to legs), days(force))
    }

    @Test
    fun savingAProgramKeepsItActiveAndItsCreationDate(): Unit = runBlocking {
        val id = db.programDao().upsert(TrainingProgramEntity(name = "Force", isActive = true, createdAt = 1_000))

        programs.save(programs.getById(id)!!.copy(name = "Force 2"))

        val saved = db.programDao().getById(id)!!
        assertEquals(Triple("Force 2", true, 1_000L), Triple(saved.name, saved.isActive, saved.createdAt))
    }
}
