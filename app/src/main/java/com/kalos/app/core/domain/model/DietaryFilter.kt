package com.kalos.app.core.domain.model

enum class DietaryFilter(
    val label: String,
    val description: String,
) {
    NO_PORK(
        "Sans porc",
        "Exclut porc, bacon, jambon, lardons et charcuteries porcines",
    ),
    NO_ALCOHOL(
        "Sans alcool",
        "Exclut bière, vin, boissons alcoolisées et plats au vin",
    ),
    VEGETARIAN(
        "Végétarien",
        "Exclut viande et poisson",
    ),
    VEGAN(
        "Végan",
        "Exclut tout produit animal (viande, poisson, laitages, œufs)",
    ),
}

// Word boundaries so "vinaigre" does not match "vin".
private val PORK_RE = Regex(
    """\b(porc|jambon|bacon|lardons?|saucisson|andouillette|chipolata|chorizo|mortadelle|prosciutto|cochon|""" +
        """pancetta|coppa|salami|boudin|carbonara|quiche lorraine|rillettes(?! de (thon|saumon|poulet|canard|oie)))\b""",
    RegexOption.IGNORE_CASE,
)
private val ALCOHOL_RE = Regex(
    """(?<!levure de )\b(bières?|bieres?|vin|vins|alcool|champagne|whisky|rhum|vodka|cidre|bourguignon)\b""",
    RegexOption.IGNORE_CASE,
)

// Aliments du catalogue dont la catégorie ne dit pas qu'ils viennent d'un animal (DietaryFilterTest
// relit tout le catalogue).
private val MEAT_DISH_RE = Regex("""^(hamburger|kebab|collagène)""", RegexOption.IGNORE_CASE)
private val ANIMAL_PRODUCT_RE = Regex(
    """^(whey|caséine|gainer|barre (protéinée|de céréales)|miel|pain (d'épices|perdu|au chocolat)|pizza|mayonnaise|""" +
        """sauce béarnaise|pesto|café au lait|kéfir de lait|crêpe|gaufre|pancake|pâtes fraîches|gratin dauphinois|""" +
        """chocolat au lait|glace|madeleine|croissant|biscuit sablé|tarte|riz au lait|éclair)""",
    RegexOption.IGNORE_CASE,
)

private val Food.containsPork get() = "pork" in tags || PORK_RE.containsMatchIn(name)

/** Un aliment perso n'a que ses cases à cocher : sans elles, on ne sait pas, donc il est masqué. */
private val Food.isVegan get() = "vegan" in tags ||
    !isCustom && isVegetarian && category != "Œufs & Laitages" && !ANIMAL_PRODUCT_RE.containsMatchIn(name)

private val Food.isVegetarian: Boolean get() = "vegetarian" in tags || "vegan" in tags ||
    !isCustom && !containsPork && category != "Viandes" && category != "Poissons" && !MEAT_DISH_RE.containsMatchIn(name)

/** Whether [this] food is allowed by every active filter. Explicit user tags take precedence. */
fun Food.passes(filters: Set<DietaryFilter>): Boolean {
    if (filters.isEmpty()) return true
    return when {
        DietaryFilter.NO_PORK in filters && containsPork -> false
        DietaryFilter.NO_ALCOHOL in filters && ("alcohol" in tags || ALCOHOL_RE.containsMatchIn(name)) -> false
        DietaryFilter.VEGETARIAN in filters && !isVegetarian -> false
        DietaryFilter.VEGAN in filters && !isVegan -> false
        else -> true
    }
}
