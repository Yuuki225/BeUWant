package com.beuwant.app.data.repository

import com.beuwant.app.data.local.dao.CategoryDao
import com.beuwant.app.data.local.entity.Category

class CategoryRepository(private val dao: CategoryDao) {
    val categories = dao.observeAll()

    suspend fun addCustom(name: String, colorHex: String): Long =
        dao.insert(Category(name = name.trim().take(24), color = colorHex, icon = "custom", isDefault = false))
}
