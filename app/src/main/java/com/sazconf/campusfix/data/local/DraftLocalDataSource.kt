package com.sazconf.campusfix.data.local

import android.content.ContentValues
import android.database.Cursor
import com.sazconf.campusfix.domain.model.ComplaintDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface DraftLocalDataSource {
    suspend fun insert(draft: ComplaintDraft): ComplaintDraft
    suspend fun getAllByUser(userId: Int): List<ComplaintDraft>
    suspend fun searchByUser(userId: Int, keyword: String): List<ComplaintDraft>
    suspend fun getByIdForUser(userId: Int, draftId: Long): ComplaintDraft?
    suspend fun updateForUser(draft: ComplaintDraft): Boolean
    suspend fun deleteForUser(userId: Int, draftId: Long): Boolean
    suspend fun getAllReferencedPhotoPaths(): Set<String> = emptySet()
}

class SqliteDraftLocalDataSource(
    private val sqliteHelper: CampusFixSqliteHelper
) : DraftLocalDataSource {

    override suspend fun insert(draft: ComplaintDraft): ComplaintDraft = withContext(Dispatchers.IO) {
        val db = sqliteHelper.writableDatabase
        val values = ContentValues().apply {
            put(CampusFixSqliteHelper.COL_DRAFT_USER_ID, draft.userId)
            put(CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID, draft.categoryId)
            put(CampusFixSqliteHelper.COL_DRAFT_CATEGORY_NAME, draft.categoryName)
            put(CampusFixSqliteHelper.COL_DRAFT_TITLE, draft.title)
            put(CampusFixSqliteHelper.COL_DRAFT_DESCRIPTION, draft.description)
            put(CampusFixSqliteHelper.COL_DRAFT_LOCATION, draft.location)
            put(CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI, draft.photoUri)
            put(CampusFixSqliteHelper.COL_DRAFT_CREATED_AT, draft.createdAt)
            put(CampusFixSqliteHelper.COL_DRAFT_UPDATED_AT, draft.updatedAt)
        }
        val insertedId = db.insertOrThrow(CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS, null, values)
        draft.copy(id = insertedId)
    }

    override suspend fun getAllByUser(userId: Int): List<ComplaintDraft> = withContext(Dispatchers.IO) {
        val db = sqliteHelper.readableDatabase
        val sql = """
            SELECT d.${CampusFixSqliteHelper.COL_DRAFT_ID},
                   d.${CampusFixSqliteHelper.COL_DRAFT_USER_ID},
                   d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID},
                   COALESCE(NULLIF(d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_NAME}, ''), c.${CampusFixSqliteHelper.COL_CAT_NAME}) AS resolved_category_name,
                   d.${CampusFixSqliteHelper.COL_DRAFT_TITLE},
                   d.${CampusFixSqliteHelper.COL_DRAFT_DESCRIPTION},
                   d.${CampusFixSqliteHelper.COL_DRAFT_LOCATION},
                   d.${CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI},
                   d.${CampusFixSqliteHelper.COL_DRAFT_CREATED_AT},
                   d.${CampusFixSqliteHelper.COL_DRAFT_UPDATED_AT}
            FROM ${CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS} d
            LEFT JOIN ${CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES} c
              ON c.${CampusFixSqliteHelper.COL_CAT_ID} = d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID}
            WHERE d.${CampusFixSqliteHelper.COL_DRAFT_USER_ID} = ?
            ORDER BY d.${CampusFixSqliteHelper.COL_DRAFT_UPDATED_AT} DESC, d.${CampusFixSqliteHelper.COL_DRAFT_ID} DESC
        """.trimIndent()

        val drafts = mutableListOf<ComplaintDraft>()
        db.rawQuery(sql, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                drafts.add(cursor.toDraft())
            }
        }
        drafts
    }

    override suspend fun searchByUser(userId: Int, keyword: String): List<ComplaintDraft> = withContext(Dispatchers.IO) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) {
            return@withContext getAllByUser(userId)
        }

        val escaped = trimmed
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
        val like = "%$escaped%"

        val db = sqliteHelper.readableDatabase
        val sql = """
            SELECT d.${CampusFixSqliteHelper.COL_DRAFT_ID},
                   d.${CampusFixSqliteHelper.COL_DRAFT_USER_ID},
                   d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID},
                   COALESCE(NULLIF(d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_NAME}, ''), c.${CampusFixSqliteHelper.COL_CAT_NAME}) AS resolved_category_name,
                   d.${CampusFixSqliteHelper.COL_DRAFT_TITLE},
                   d.${CampusFixSqliteHelper.COL_DRAFT_DESCRIPTION},
                   d.${CampusFixSqliteHelper.COL_DRAFT_LOCATION},
                   d.${CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI},
                   d.${CampusFixSqliteHelper.COL_DRAFT_CREATED_AT},
                   d.${CampusFixSqliteHelper.COL_DRAFT_UPDATED_AT}
            FROM ${CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS} d
            LEFT JOIN ${CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES} c
              ON c.${CampusFixSqliteHelper.COL_CAT_ID} = d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID}
            WHERE d.${CampusFixSqliteHelper.COL_DRAFT_USER_ID} = ?
              AND (
                    d.${CampusFixSqliteHelper.COL_DRAFT_TITLE} LIKE ? ESCAPE '\'
                 OR d.${CampusFixSqliteHelper.COL_DRAFT_DESCRIPTION} LIKE ? ESCAPE '\'
                 OR d.${CampusFixSqliteHelper.COL_DRAFT_LOCATION} LIKE ? ESCAPE '\'
                 OR COALESCE(d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_NAME}, c.${CampusFixSqliteHelper.COL_CAT_NAME}, '') LIKE ? ESCAPE '\'
              )
            ORDER BY d.${CampusFixSqliteHelper.COL_DRAFT_UPDATED_AT} DESC, d.${CampusFixSqliteHelper.COL_DRAFT_ID} DESC
        """.trimIndent()

        val drafts = mutableListOf<ComplaintDraft>()
        db.rawQuery(sql, arrayOf(userId.toString(), like, like, like, like)).use { cursor ->
            while (cursor.moveToNext()) {
                drafts.add(cursor.toDraft())
            }
        }
        drafts
    }

    override suspend fun getByIdForUser(userId: Int, draftId: Long): ComplaintDraft? = withContext(Dispatchers.IO) {
        val db = sqliteHelper.readableDatabase
        val sql = """
            SELECT d.${CampusFixSqliteHelper.COL_DRAFT_ID},
                   d.${CampusFixSqliteHelper.COL_DRAFT_USER_ID},
                   d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID},
                   COALESCE(NULLIF(d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_NAME}, ''), c.${CampusFixSqliteHelper.COL_CAT_NAME}) AS resolved_category_name,
                   d.${CampusFixSqliteHelper.COL_DRAFT_TITLE},
                   d.${CampusFixSqliteHelper.COL_DRAFT_DESCRIPTION},
                   d.${CampusFixSqliteHelper.COL_DRAFT_LOCATION},
                   d.${CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI},
                   d.${CampusFixSqliteHelper.COL_DRAFT_CREATED_AT},
                   d.${CampusFixSqliteHelper.COL_DRAFT_UPDATED_AT}
            FROM ${CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS} d
            LEFT JOIN ${CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES} c
              ON c.${CampusFixSqliteHelper.COL_CAT_ID} = d.${CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID}
            WHERE d.${CampusFixSqliteHelper.COL_DRAFT_ID} = ?
              AND d.${CampusFixSqliteHelper.COL_DRAFT_USER_ID} = ?
            LIMIT 1
        """.trimIndent()

        db.rawQuery(sql, arrayOf(draftId.toString(), userId.toString())).use { cursor ->
            if (!cursor.moveToFirst()) return@withContext null
            cursor.toDraft()
        }
    }

    override suspend fun updateForUser(draft: ComplaintDraft): Boolean = withContext(Dispatchers.IO) {
        val db = sqliteHelper.writableDatabase
        val values = ContentValues().apply {
            put(CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID, draft.categoryId)
            put(CampusFixSqliteHelper.COL_DRAFT_CATEGORY_NAME, draft.categoryName)
            put(CampusFixSqliteHelper.COL_DRAFT_TITLE, draft.title)
            put(CampusFixSqliteHelper.COL_DRAFT_DESCRIPTION, draft.description)
            put(CampusFixSqliteHelper.COL_DRAFT_LOCATION, draft.location)
            put(CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI, draft.photoUri)
            put(CampusFixSqliteHelper.COL_DRAFT_UPDATED_AT, draft.updatedAt)
        }
        val rowsUpdated = db.update(
            CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS,
            values,
            "${CampusFixSqliteHelper.COL_DRAFT_ID} = ? AND ${CampusFixSqliteHelper.COL_DRAFT_USER_ID} = ?",
            arrayOf(draft.id.toString(), draft.userId.toString())
        )
        rowsUpdated > 0
    }

    override suspend fun deleteForUser(userId: Int, draftId: Long): Boolean = withContext(Dispatchers.IO) {
        val db = sqliteHelper.writableDatabase
        val rowsDeleted = db.delete(
            CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS,
            "${CampusFixSqliteHelper.COL_DRAFT_ID} = ? AND ${CampusFixSqliteHelper.COL_DRAFT_USER_ID} = ?",
            arrayOf(draftId.toString(), userId.toString())
        )
        rowsDeleted > 0
    }

    override suspend fun getAllReferencedPhotoPaths(): Set<String> = withContext(Dispatchers.IO) {
        val db = sqliteHelper.readableDatabase
        val paths = mutableSetOf<String>()
        val sql = """
            SELECT DISTINCT ${CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI}
            FROM ${CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS}
            WHERE ${CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI} IS NOT NULL
              AND ${CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI} != ''
        """.trimIndent()
        db.rawQuery(sql, null).use { cursor ->
            while (cursor.moveToNext()) {
                val path = cursor.getString(0)
                if (!path.isNullOrBlank()) {
                    paths.add(path)
                }
            }
        }
        paths
    }

    private fun Cursor.toDraft(): ComplaintDraft {
        val catNameIdx = getColumnIndexOrThrow("resolved_category_name")
        val photoIdx = getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_PHOTO_URI)
        return ComplaintDraft(
            id = getLong(getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_ID)),
            userId = getInt(getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_USER_ID)),
            categoryId = getInt(getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_CATEGORY_ID)),
            categoryName = if (isNull(catNameIdx)) null else getString(catNameIdx),
            title = getString(getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_TITLE)),
            description = getString(getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_DESCRIPTION)),
            location = getString(getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_LOCATION)),
            photoUri = if (isNull(photoIdx)) null else getString(photoIdx),
            createdAt = getLong(getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_CREATED_AT)),
            updatedAt = getLong(getColumnIndexOrThrow(CampusFixSqliteHelper.COL_DRAFT_UPDATED_AT))
        )
    }
}
