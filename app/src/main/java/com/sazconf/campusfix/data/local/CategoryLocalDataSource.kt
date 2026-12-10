package com.sazconf.campusfix.data.local

import android.content.ContentValues
import com.sazconf.campusfix.domain.model.ComplaintCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface CategoryLocalDataSource {
    suspend fun getAllCategories(): List<ComplaintCategory>
    suspend fun replaceCategories(categories: List<ComplaintCategory>)
    suspend fun getCategoryById(id: Int): ComplaintCategory?
}

class SqliteCategoryLocalDataSource(
    private val sqliteHelper: CampusFixSqliteHelper
) : CategoryLocalDataSource {

    override suspend fun getAllCategories(): List<ComplaintCategory> = withContext(Dispatchers.IO) {
        val db = sqliteHelper.readableDatabase
        val results = mutableListOf<ComplaintCategory>()
        db.query(
            CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES,
            arrayOf(
                CampusFixSqliteHelper.COL_CAT_ID,
                CampusFixSqliteHelper.COL_CAT_NAME,
                CampusFixSqliteHelper.COL_CAT_DESCRIPTION
            ),
            null,
            null,
            null,
            null,
            "${CampusFixSqliteHelper.COL_CAT_ID} ASC"
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CampusFixSqliteHelper.COL_CAT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(CampusFixSqliteHelper.COL_CAT_NAME)
            val descIdx = cursor.getColumnIndexOrThrow(CampusFixSqliteHelper.COL_CAT_DESCRIPTION)
            while (cursor.moveToNext()) {
                results.add(
                    ComplaintCategory(
                        id = cursor.getInt(idIdx),
                        name = cursor.getString(nameIdx),
                        description = cursor.getString(descIdx)
                    )
                )
            }
        }
        results
    }

    override suspend fun replaceCategories(categories: List<ComplaintCategory>) = withContext(Dispatchers.IO) {
        val db = sqliteHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete(CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES, null, null)
            for (category in categories) {
                val values = ContentValues().apply {
                    put(CampusFixSqliteHelper.COL_CAT_ID, category.id)
                    put(CampusFixSqliteHelper.COL_CAT_NAME, category.name)
                    put(CampusFixSqliteHelper.COL_CAT_DESCRIPTION, category.description)
                }
                db.insertOrThrow(CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES, null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    override suspend fun getCategoryById(id: Int): ComplaintCategory? = withContext(Dispatchers.IO) {
        val db = sqliteHelper.readableDatabase
        db.query(
            CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES,
            arrayOf(
                CampusFixSqliteHelper.COL_CAT_ID,
                CampusFixSqliteHelper.COL_CAT_NAME,
                CampusFixSqliteHelper.COL_CAT_DESCRIPTION
            ),
            "${CampusFixSqliteHelper.COL_CAT_ID} = ?",
            arrayOf(id.toString()),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@withContext null
            ComplaintCategory(
                id = cursor.getInt(cursor.getColumnIndexOrThrow(CampusFixSqliteHelper.COL_CAT_ID)),
                name = cursor.getString(cursor.getColumnIndexOrThrow(CampusFixSqliteHelper.COL_CAT_NAME)),
                description = cursor.getString(cursor.getColumnIndexOrThrow(CampusFixSqliteHelper.COL_CAT_DESCRIPTION))
            )
        }
    }
}
