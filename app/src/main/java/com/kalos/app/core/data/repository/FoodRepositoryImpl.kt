package com.kalos.app.core.data.repository

import kotlinx.coroutines.flow.combine
import androidx.room.withTransaction
import com.kalos.app.core.data.mapper.toDomain
import com.kalos.app.core.data.mapper.toEntity
import com.kalos.app.core.data.util.normalizeForSearch
import com.kalos.app.core.database.KalosDatabase
import com.kalos.app.core.database.dao.FoodDao
import com.kalos.app.core.database.dao.MealTemplateDao
import com.kalos.app.core.domain.model.Food
import com.kalos.app.core.domain.repository.FoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class FoodRepositoryImpl @Inject constructor(
    private val database: KalosDatabase,
    private val dao: FoodDao,
    private val mealTemplateDao: MealTemplateDao,
) : FoodRepository {
    override fun search(query: String, category: String, onlyCustom: Boolean): Flow<List<Food>> {
        val q = query.normalizeForSearch()
        // SQLite compares brands accents included, so "nestle" missed "Nestlé": only custom foods have one, read here.
        return combine(dao.search(q, category, if (onlyCustom) 1 else 0), dao.getCustomFoods()) { found, customs ->
            val byBrand = if (q.isEmpty()) emptyList()
            else customs.filter { q in it.brand.normalizeForSearch() && (category.isEmpty() || it.category == category) }
            (found + byBrand).distinctBy { it.id }.map { it.toDomain() }
        }
    }
    override fun getDistinctCategories(): Flow<List<String>> = dao.getDistinctCategories()
    override fun getFavorites(): Flow<List<Food>> = dao.getFavorites().map { list -> list.map { it.toDomain() } }
    override fun getRecent(): Flow<List<Food>> = dao.getRecent().map { list -> list.map { it.toDomain() } }
    override fun getCustomFoods(): Flow<List<Food>> = dao.getCustomFoods().map { list -> list.map { it.toDomain() } }
    override suspend fun getById(id: Long): Food? = dao.getById(id)?.toDomain()
    override suspend fun save(food: Food): Long {
        val entity = food.toEntity()
        return if (entity.id > 0L) { dao.update(entity); entity.id } else dao.upsert(entity)
    }
    override suspend fun archiveOrDelete(id: Long) {
        // Transaction so the usage count + delete is atomic — without it, a concurrent
        // addItemToMeal between the count and the delete could trigger an FK RESTRICT
        // violation. Count references from BOTH meal items and meal templates: a food used
        // only inside a favourite meal must be archived, not hard-deleted (RESTRICT would crash).
        database.withTransaction {
            val referenced = dao.countUsage(id) > 0 || mealTemplateDao.countFoodUsage(id) > 0
            if (!referenced) {
                dao.getById(id)?.let { dao.delete(it) }
            } else {
                dao.setArchived(id, true)
            }
        }
    }
    override suspend fun findDuplicate(name: String): Food? =
        dao.findByNormalizedName(name.trim().normalizeForSearch())?.toDomain()

    override suspend fun findByBarcode(barcode: String): Food? =
        dao.findByBarcode(barcode.trim())?.toDomain()
}
