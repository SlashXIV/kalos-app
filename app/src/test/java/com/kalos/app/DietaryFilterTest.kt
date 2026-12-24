package com.kalos.app

import com.kalos.app.core.domain.model.DietaryFilter
import com.kalos.app.core.domain.model.Food
import com.kalos.app.core.domain.model.passes
import com.kalos.app.core.data.seed.SeedFood
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DietaryFilterTest {
    private fun food(name: String, category: String = "Divers", tags: List<String> = emptyList()) = Food(
        name = name, category = category, kcalPer100g = 100f, proteinPer100g = 0f,
        carbsPer100g = 0f, fatPer100g = 0f, tags = tags,
    )

    @Test
    fun noPorkExcludesByNameAndTag() {
        val f = setOf(DietaryFilter.NO_PORK)
        assertFalse(food("Jambon blanc", "Viandes").passes(f))
        assertFalse(food("Quiche", tags = listOf("pork")).passes(f))
        assertTrue(food("Poulet rôti", "Viandes").passes(f))
    }

    @Test
    fun noAlcoholDoesNotMatchVinaigre() {
        val f = setOf(DietaryFilter.NO_ALCOHOL)
        assertFalse(food("Vin rouge", "Boissons").passes(f))
        assertFalse(food("Bière blonde", "Boissons").passes(f))
        assertTrue(food("Vinaigre balsamique", "Condiments").passes(f))
    }

    @Test
    fun vegetarianAndVeganUseCategoriesUnlessTagged() {
        assertFalse(food("Saumon", "Poissons").passes(setOf(DietaryFilter.VEGETARIAN)))
        assertTrue(food("Lentilles", "Légumineuses").passes(setOf(DietaryFilter.VEGETARIAN)))
        assertFalse(food("Yaourt nature", "Œufs & Laitages").passes(setOf(DietaryFilter.VEGAN)))
        assertTrue(food("Steak végétal", "Viandes", listOf("vegetarian", "vegan")).passes(setOf(DietaryFilter.VEGAN)))
    }

    @Test
    fun noFilterKeepsEverything() {
        assertTrue(food("Jambon", "Viandes").passes(emptySet()))
    }

    // ── Tout le catalogue : ce que la catégorie seule laissait passer ────────

    private val catalog: List<Food> by lazy {
        Json { ignoreUnknownKeys = true }.decodeFromString<List<SeedFood>>(File("src/main/assets/seed_foods.json").readText().trimStart('\uFEFF'))
            .map { food(it.name, it.category) }
    }

    /** Aliments masqués par [filter] hors des catégories qu'il exclut d'office. */
    private fun hiddenByName(filter: DietaryFilter, vararg categories: String) =
        catalog.filter { it.category !in categories && !it.passes(setOf(filter)) }.map { it.name }.sorted()

    @Test
    fun catalogWithoutPork() = assertEquals(
        listOf(
            "Andouillette grillée", "Bacon (tranches)", "Chipolata grillée", "Chorizo (tranches)", "Jambon blanc (tranches)",
            "Lardons fumés", "Mortadelle", "Poitrine de porc", "Porc (filet)", "Prosciutto", "Quiche lorraine (part)",
            "Sandwich jambon beurre", "Saucisson sec",
        ),
        hiddenByName(DietaryFilter.NO_PORK),
    )

    @Test
    fun catalogWithoutAlcohol() = assertEquals(
        listOf("Bière blonde (5%)", "Bœuf bourguignon", "Vin rouge (13%)"),
        hiddenByName(DietaryFilter.NO_ALCOHOL),
    )

    @Test
    fun vegetarianCatalog() = assertEquals(
        listOf("Collagène (peptides)", "Hamburger maison", "Kebab (pita + viande)", "Quiche lorraine (part)", "Sandwich jambon beurre"),
        hiddenByName(DietaryFilter.VEGETARIAN, "Viandes", "Poissons"),
    )

    @Test
    fun veganCatalog() = assertEquals(
        listOf(
            "Barre de céréales", "Barre protéinée", "Biscuit sablé", "Café au lait", "Caséine (vanille)", "Chocolat au lait",
            "Collagène (peptides)", "Crêpe (farine, œuf, lait)", "Croissant beurre", "Gainer prise de masse", "Gaufre maison",
            "Glace vanille", "Gratin dauphinois", "Hamburger maison", "Kebab (pita + viande)", "Kéfir de lait", "Madeleine",
            "Mayonnaise", "Miel", "Pain au chocolat", "Pain d'épices", "Pain perdu", "Pancake maison", "Pesto vert",
            "Pizza margherita", "Pâtes fraîches (cuites)", "Quiche lorraine (part)", "Riz au lait", "Sandwich jambon beurre",
            "Sauce béarnaise", "Tarte aux pommes (part)", "Whey protéine (chocolat)", "Whey protéine (vanille)", "Éclair au chocolat",
        ).sorted(),
        hiddenByName(DietaryFilter.VEGAN, "Viandes", "Poissons", "Œufs & Laitages"),
    )

    @Test
    fun aCustomFoodIsVegetarianOrVeganOnlyWhenTicked() {
        fun custom(vararg tags: String) = food("Gratin de Mamie", tags = tags.toList()).copy(isCustom = true)
        val vegetarian = setOf(DietaryFilter.VEGETARIAN)
        val vegan = setOf(DietaryFilter.VEGAN)

        assertEquals(listOf(false, true, true), listOf(custom(), custom("vegetarian"), custom("vegan")).map { it.passes(vegetarian) })
        assertEquals(listOf(false, false, true), listOf(custom(), custom("vegetarian"), custom("vegan")).map { it.passes(vegan) })
    }

    @Test
    fun porkByNameSparesFishSpreads() {
        val f = setOf(DietaryFilter.NO_PORK)
        assertFalse(food("Rillettes du Mans").passes(f))
        assertTrue(food("Rillettes de thon", "Poissons").passes(f))
    }
}
