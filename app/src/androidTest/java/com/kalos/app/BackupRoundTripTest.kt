package com.kalos.app

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.kalos.app.core.data.DietaryPreferencesStore
import com.kalos.app.core.data.OnlineLookupStore
import com.kalos.app.core.data.ThemePreferenceStore
import com.kalos.app.core.data.repository.WaterRepositoryImpl
import com.kalos.app.core.database.KalosDatabase
import com.kalos.app.core.database.entity.ExerciseEntity
import com.kalos.app.core.database.entity.FoodEntity
import com.kalos.app.core.database.entity.MealEntryEntity
import com.kalos.app.core.domain.model.DietaryFilter
import com.kalos.app.core.export.BackupExporter
import com.kalos.app.core.export.BackupImporter
import com.kalos.app.core.export.KalosBackup
import com.kalos.app.core.notification.IntelligentReminderScheduler
import com.kalos.app.core.notification.ReminderScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Sauvegarde de bout en bout : ce qui est exporté revient à l'import, réglages compris. */
@RunWith(AndroidJUnit4::class)
class BackupRoundTripTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val file = File(context.cacheDir, "sauvegarde-test.json")

    // L'import écrit dans les vrais réglages de l'app : on les remet après chaque test.
    private val settings = listOf("dietary_prefs", "water_prefs", "kalos_theme", "kalos_prefs", "kalos_smart_reminders", "kalos_online")
        .map { context.getSharedPreferences(it, Context.MODE_PRIVATE) }
    private lateinit var settingsBefore: List<Map<String, *>>

    private lateinit var db: KalosDatabase
    private lateinit var filters: DietaryPreferencesStore
    private lateinit var water: WaterRepositoryImpl
    private lateinit var reminders: ReminderScheduler
    private lateinit var importer: BackupImporter
    private lateinit var exporter: BackupExporter

    @Before
    fun setUp() {
        settingsBefore = settings.map { it.all.toMap() }
        settings.forEach { it.edit().clear().commit() }
        db = Room.inMemoryDatabaseBuilder(context, KalosDatabase::class.java).allowMainThreadQueries().build()
        filters = DietaryPreferencesStore(context)
        water = WaterRepositoryImpl(db, db.waterIntakeDao(), context)
        reminders = ReminderScheduler(context)
        val theme = ThemePreferenceStore(context)
        val smart = IntelligentReminderScheduler(context)
        val online = OnlineLookupStore(context)
        importer = BackupImporter(
            db, db.importDao(), db.foodDao(), db.exerciseDao(), filters, water, theme, online, reminders, smart, context,
        )
        exporter = BackupExporter(db.exportDao(), filters, water, theme, online, reminders, smart, context)
    }

    @After
    fun tearDown() {
        IntelligentReminderScheduler(context).cancel()
        settings.zip(settingsBefore) { prefs, before -> prefs.restore(before) }
        db.close()
        file.delete()
    }

    private fun SharedPreferences.restore(before: Map<String, *>) {
        val editor = edit().clear()
        before.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is String -> editor.putString(key, value)
                else -> error("Type de réglage non prévu : $key")
            }
        }
        editor.commit()
    }

    private fun completeBackupText() = InstrumentationRegistry.getInstrumentation().context.assets
        .open("sauvegarde-complete.json").use { it.readBytes().toString(Charsets.UTF_8) }

    private fun completeBackup(): KalosBackup = Json.decodeFromString(completeBackupText())

    /** Catalogue d'un autre téléphone : mêmes exercices, numéros différents. */
    private suspend fun insertCatalog(backup: KalosBackup) {
        db.foodDao().insertAll(listOf(1L, 2L, 3L).map {
            FoodEntity(id = it, name = "Aliment $it", kcalPer100g = 52f, proteinPer100g = 0f, carbsPer100g = 14f, fatPer100g = 0f)
        })
        db.exerciseDao().insertAll(backup.exerciseSeedIds.map { (id, seedId) ->
            ExerciseEntity(id = id + 1000, name = seedId, primaryMuscle = "Dos", seedId = seedId)
        })
    }

    /** Valeurs par chemin ; les numéros, réattribués à l'import, sont remplacés par des noms. */
    private fun flatten(root: JsonObject): Map<String, String> {
        fun names(list: String) = root.getValue(list).jsonArray.associate {
            it.jsonObject.getValue("id").jsonPrimitive.content to it.jsonObject.getValue("name").jsonPrimitive.content
        }
        val exercises = root.getValue("exerciseSeedIds").jsonObject.mapValues { it.value.jsonPrimitive.content }
        val references = mapOf(
            "foodId" to names("customFoods"), "templateId" to names("workoutTemplates"),
            "exerciseId" to exercises, "favoriteExerciseIds" to exercises,
        )
        val out = sortedMapOf<String, String>()
        fun visit(path: String, key: String, element: JsonElement) {
            when (element) {
                is JsonObject -> element.forEach { (k, v) ->
                    if (k !in setOf("id", "exportedAt", "appVersion", "exerciseSeedIds")) visit("$path.$k", k, v)
                }
                is JsonArray -> element.forEachIndexed { i, v -> visit("$path[$i]", key, v) }
                is JsonPrimitive -> out[path] = references[key]?.get(element.content) ?: element.toString()
            }
        }
        visit("", "", root)
        return out
    }

    @Test
    fun everythingExportedComesBack(): Unit = runBlocking {
        insertCatalog(completeBackup())
        db.foodDao().updateLastUsed(3, 5)
        file.writeText(completeBackupText())

        importer.import(importer.readAndValidate(Uri.fromFile(file)).getOrThrow()).getOrThrow()
        exporter.export(Uri.fromFile(file)).getOrThrow()

        val before = flatten(Json.parseToJsonElement(completeBackupText()).jsonObject)
        val after = flatten(Json.parseToJsonElement(file.readText()).jsonObject)
        val gaps = (before.keys + after.keys).filter { before[it] != after[it] }
            .map { "$it : ${before[it]} -> ${after[it]}" }
        assertTrue("${gaps.size} écarts :\n" + gaps.joinToString("\n"), gaps.isEmpty())
        assertEquals("objectif d'eau montré à l'écran", 2500, water.observeGoalMl().value)
    }

    @Test
    fun exportOverALongerFileStaysReadable(): Unit = runBlocking {
        // Vrai fournisseur de documents : c'est lui qui, depuis Android 10, ne vide pas le fichier de lui-même.
        assumeTrue(Build.VERSION.SDK_INT >= 29)
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "kalos-test-${System.nanoTime()}.json")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
        })!!
        try {
            resolver.openOutputStream(uri)!!.use { it.write(ByteArray(100_000) { 'x'.code.toByte() }) }

            exporter.export(uri).getOrThrow()

            assertEquals(1, importer.readAndValidate(uri).getOrThrow().exportVersion)
        } finally {
            resolver.delete(uri, null, null)
        }
    }

    @Test
    fun failedImportChangesNothing(): Unit = runBlocking {
        val backup = completeBackup()
        insertCatalog(backup)
        db.mealEntryDao().insertEntry(MealEntryEntity(date = "2026-12-20", mealType = "LUNCH"))
        water.setGoalMl(1800)
        filters.setFilter(DietaryFilter.NO_ALCOHOL, true)
        // Panne en cours d'écriture (disque plein, par exemple), simulée par un déclencheur.
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER panne BEFORE INSERT ON body_weight BEGIN SELECT RAISE(ABORT, 'panne simulée'); END",
        )

        assertTrue(importer.import(backup).isFailure)

        assertEquals(1, db.mealEntryDao().getEntriesForDate("2026-12-20").first().size)
        assertEquals(1800, water.observeGoalMl().value)
        assertEquals(setOf(DietaryFilter.NO_ALCOHOL), filters.activeFilters)
    }

    @Test
    fun backupWithoutSettingsKeepsThoseOfTheDevice(): Unit = runBlocking {
        // Fichier d'avant la 4.4.1 : aucun rappel dedans, mais celui du programme est réglé sur ce téléphone.
        val full = completeBackup()
        val old = full.copy(
            appearance = null, reminders = null, recentFoods = null, favoriteExerciseIds = null, onlineLookup = null,
            trainingPrograms = full.trainingPrograms.map { it.copy(id = it.id + 500, reminder = null) },
        )
        insertCatalog(old)
        db.exerciseDao().setFavorite(1002, true)
        db.foodDao().updateLastUsed(3, 5)
        reminders.setNotifHour(6)
        reminders.setProgramEnabled(501, true)

        importer.import(old).getOrThrow()

        val programs = db.programDao().getAll().first().associate { it.name to it.id }
        assertTrue("rappel du programme actif", reminders.isProgramEnabled(programs.getValue("Force")))
        assertEquals(false, reminders.isProgramEnabled(programs.getValue("Volume")))
        assertEquals(6, reminders.getNotifHour())
        assertEquals(true, db.exerciseDao().getById(1002)?.isFavorite)
        assertEquals(5L, db.foodDao().getById(3)?.lastUsedAt)
    }

    @Test
    fun unreadableFileIsExplainedInFrench() {
        file.writeText("""{"exportVersion": 1, "appVersion": """)

        val message = importer.readAndValidate(Uri.fromFile(file)).exceptionOrNull()?.message

        assertEquals("ce fichier n'est pas une sauvegarde Kalos, ou il est abîmé", message)
    }
}
