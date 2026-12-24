package com.kalos.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kalos.app.core.data.repository.FoodRepositoryImpl
import com.kalos.app.core.data.repository.ProgramRepositoryImpl
import com.kalos.app.core.data.repository.WorkoutRepositoryImpl
import com.kalos.app.core.data.seed.DatabaseSeeder
import com.kalos.app.core.database.KalosDatabase
import com.kalos.app.core.database.entity.MealEntryEntity
import com.kalos.app.core.database.entity.ProgramWorkoutEntity
import com.kalos.app.core.database.entity.TrainingProgramEntity
import com.kalos.app.core.database.entity.WorkoutLogEntity
import com.kalos.app.core.database.entity.WorkoutTemplateEntity
import com.kalos.app.core.domain.model.Food
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Des mois d'usage : rien ne disparaît des listes, rien ne revient tout seul. */
@RunWith(AndroidJUnit4::class)
class LongHistoryTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: KalosDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, KalosDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun everyDayBeyondTheSixtiethIsKept(): Unit = runBlocking {
        val workouts = WorkoutRepositoryImpl(db, db.workoutTemplateDao(), db.workoutLogDao(), db.exerciseDao())
        (0L until 61L).map { LocalDate.of(2026, 1, 1).plusDays(it).toString() }.forEach { day ->
            db.workoutLogDao().insertLog(WorkoutLogEntity(date = day, startedAt = 1))
            db.mealEntryDao().insertEntry(MealEntryEntity(date = day, mealType = "LUNCH"))
            workouts.logBodyWeight(day, 80f)
        }

        assertEquals(
            listOf(61, 61, 61),
            listOf(workouts.getTrainedDates().first().size, db.mealEntryDao().getLoggedDates().first().size, workouts.getBodyWeightHistory().first().size),
        )
    }

    @Test
    fun deletedProgramsDoNotComeBackAtTheNextStart(): Unit = runBlocking {
        val prefs = context.getSharedPreferences("kalos_seed", Context.MODE_PRIVATE)
        val before = prefs.getBoolean("programs_seeded", false)
        try {
            prefs.edit().remove("programs_seeded").commit()
            val seeder = DatabaseSeeder(context, db.foodDao(), db.exerciseDao(), db.programDao(), db)
            seeder.seedIfEmpty()
            val seeded = db.programDao().getAll().first()
            assertTrue("témoin : des programmes sont fournis", seeded.isNotEmpty())
            seeded.forEach { db.programDao().delete(it) }

            seeder.seedIfEmpty()

            assertEquals(0, db.programDao().count())
        } finally {
            prefs.edit().putBoolean("programs_seeded", before).commit()
        }
    }

    @Test
    fun aProgramCountsTheDaysActuallyPlanned(): Unit = runBlocking {
        val programs = ProgramRepositoryImpl(db, db.programDao(), db.workoutTemplateDao())
        val template = db.workoutTemplateDao().upsert(WorkoutTemplateEntity(name = "Full body"))
        val id = db.programDao().upsert(TrainingProgramEntity(name = "Force", daysPerWeek = 0))
        listOf(1, 3, 5).forEach { db.programDao().upsertWorkout(ProgramWorkoutEntity(programId = id, templateId = template, dayOfWeek = it)) }

        assertEquals(3, programs.getById(id)?.daysPerWeek)
    }

    @Test
    fun aBrandIsFoundWithoutItsAccent(): Unit = runBlocking {
        val foods = FoodRepositoryImpl(db, db.foodDao(), db.mealTemplateDao())
        fun food(name: String, brand: String) = Food(name = name, brand = brand, kcalPer100g = 1f, proteinPer100g = 0f, carbsPer100g = 0f, fatPer100g = 0f, isCustom = true)
        foods.save(food("Barre chocolat", "Nestlé"))
        foods.save(food("Nestlé maison", "Nestlé"))
        foods.save(food("Riz", ""))

        assertEquals(setOf("Barre chocolat", "Nestlé maison"), foods.search("nestle", "", false).first().map { it.name }.toSet())
        assertEquals("sans doublon", 2, foods.search("Nestlé", "", true).first().size)
        assertEquals(0, foods.search("nestle", "Boissons", false).first().size)
    }
}
