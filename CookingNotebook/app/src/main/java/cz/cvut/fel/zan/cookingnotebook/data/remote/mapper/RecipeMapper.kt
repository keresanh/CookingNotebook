package cz.cvut.fel.zan.cookingnotebook.data.remote.mapper

import cz.cvut.fel.zan.cookingnotebook.data.remote.dto.RecipeDto
import cz.cvut.fel.zan.cookingnotebook.domain.model.Ingredient
import cz.cvut.fel.zan.cookingnotebook.domain.model.Recipe

/**
 * Converts a RecipeDto object from the API into a domain Recipe model.
 * Cleans recipe text, prepares ingredients and cooking steps.
 */
fun RecipeDto.toDomain(): Recipe {

    val cleanDescription = summary
        .replace(Regex("<[^>]*>"), "")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()
        .take(300)
        .let { if (it.length == 300) "$it…" else it }

   val steps: List<String> = when {
        analyzedInstructions.isNotEmpty() -> {
            analyzedInstructions
                .flatMap { it.steps }
                .sortedBy { it.number }
                .map { it.description.trim() }
                .filter { it.isNotBlank() }
        }
        !instructions.isNullOrBlank() -> {
            instructions
                .split(Regex("\\.\\s+|\\n+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }
        }
        else -> emptyList()
    }

    val ingredients: List<Ingredient> = extendedIngredients.map { dto ->
        val cleanName = dto.name
            .trim()
            .replaceFirstChar { it.uppercase() }

        val cleanedAmount = dto.original
            .replace(dto.name, "", ignoreCase = true)
            .trim()
            .trim(',', '-', ' ')

        val amountText =
            if (dto.amount % 1.0 == 0.0)
                dto.amount.toInt().toString()
            else
                dto.amount.toString()

        val finalAmount = cleanedAmount.ifBlank {
            "$amountText ${dto.unit}".trim()
        }

        Ingredient(
            name = cleanName,
            amount = finalAmount
        )
    }

    val category = dishTypes
        .firstOrNull()
        ?.replaceFirstChar { it.uppercase() }
        ?: ""

    return Recipe(
        id = 0L,
        title = title.ifBlank { "Untitled Recipe" },
        description = cleanDescription,
        imageUrl = image,
        timeMinutes = readyInMinutes,
        calories = 0,
        servings = servings.coerceAtLeast(1),
        difficulty = "",
        category = category,
        ingredients = ingredients,
        steps = steps,
        isFavorite = false
    )
}