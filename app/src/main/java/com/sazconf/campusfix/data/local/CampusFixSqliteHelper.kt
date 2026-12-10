package com.sazconf.campusfix.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Direct Android SQLite helper storing cached complaint categories and per-user offline drafts
 * (no Room, compliant with CampusFix SRS Section 9.3, Section 13, OI-07, and Section 18.1).
 */
class CampusFixSqliteHelper(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(SQL_CREATE_CACHED_CATEGORIES)
        db.execSQL(SQL_CREATE_COMPLAINT_DRAFTS)
        db.execSQL(SQL_CREATE_DRAFTS_USER_INDEX)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_COMPLAINT_DRAFTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CACHED_CATEGORIES")
        onCreate(db)
    }

    companion object {
        const val DATABASE_NAME = "campusfix_local.db"
        const val DATABASE_VERSION = 1

        const val TABLE_CACHED_CATEGORIES = "cached_complaint_categories"
        const val COL_CAT_ID = "id"
        const val COL_CAT_NAME = "name"
        const val COL_CAT_DESCRIPTION = "description"

        const val TABLE_COMPLAINT_DRAFTS = "complaint_drafts"
        const val COL_DRAFT_ID = "id"
        const val COL_DRAFT_USER_ID = "user_id"
        const val COL_DRAFT_CATEGORY_ID = "category_id"
        const val COL_DRAFT_CATEGORY_NAME = "category_name"
        const val COL_DRAFT_TITLE = "title"
        const val COL_DRAFT_DESCRIPTION = "description"
        const val COL_DRAFT_LOCATION = "location"
        const val COL_DRAFT_PHOTO_URI = "photo_uri"
        const val COL_DRAFT_CREATED_AT = "created_at"
        const val COL_DRAFT_UPDATED_AT = "updated_at"

        private const val SQL_CREATE_CACHED_CATEGORIES = """
            CREATE TABLE $TABLE_CACHED_CATEGORIES (
                $COL_CAT_ID INTEGER PRIMARY KEY,
                $COL_CAT_NAME TEXT NOT NULL,
                $COL_CAT_DESCRIPTION TEXT NOT NULL
            )
        """

        private const val SQL_CREATE_COMPLAINT_DRAFTS = """
            CREATE TABLE $TABLE_COMPLAINT_DRAFTS (
                $COL_DRAFT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_DRAFT_USER_ID INTEGER NOT NULL,
                $COL_DRAFT_CATEGORY_ID INTEGER NOT NULL,
                $COL_DRAFT_CATEGORY_NAME TEXT,
                $COL_DRAFT_TITLE TEXT NOT NULL,
                $COL_DRAFT_DESCRIPTION TEXT NOT NULL,
                $COL_DRAFT_LOCATION TEXT NOT NULL,
                $COL_DRAFT_PHOTO_URI TEXT,
                $COL_DRAFT_CREATED_AT INTEGER NOT NULL,
                $COL_DRAFT_UPDATED_AT INTEGER NOT NULL
            )
        """

        private const val SQL_CREATE_DRAFTS_USER_INDEX = """
            CREATE INDEX idx_complaint_drafts_user_id
            ON $TABLE_COMPLAINT_DRAFTS ($COL_DRAFT_USER_ID, $COL_DRAFT_UPDATED_AT DESC)
        """
    }
}
