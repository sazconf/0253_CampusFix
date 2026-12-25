package com.sazconf.campusfix.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sazconf.campusfix.domain.model.ComplaintCategory
import com.sazconf.campusfix.domain.model.ComplaintDraft
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CampusFixSqliteInstrumentedTest {

    private lateinit var sqliteHelper: CampusFixSqliteHelper
    private lateinit var categorySource: SqliteCategoryLocalDataSource
    private lateinit var draftSource: SqliteDraftLocalDataSource

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        sqliteHelper = CampusFixSqliteHelper(context)
        sqliteHelper.writableDatabase.delete(CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS, null, null)
        sqliteHelper.writableDatabase.delete(CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES, null, null)
        categorySource = SqliteCategoryLocalDataSource(sqliteHelper)
        draftSource = SqliteDraftLocalDataSource(sqliteHelper)
    }

    @After
    fun tearDown() {
        sqliteHelper.writableDatabase.delete(CampusFixSqliteHelper.TABLE_COMPLAINT_DRAFTS, null, null)
        sqliteHelper.writableDatabase.delete(CampusFixSqliteHelper.TABLE_CACHED_CATEGORIES, null, null)
        sqliteHelper.close()
    }

    @Test
    fun categoryCache_replacesAndQueriesCategoriesAtomically() = runBlocking {
        val initial = listOf(
            ComplaintCategory(1, "Electrical Problems", "Lights and outlets"),
            ComplaintCategory(2, "Plumbing & Water", "Pipes and faucets")
        )
        categorySource.replaceCategories(initial)
        assertEquals(2, categorySource.getAllCategories().size)
        assertEquals("Plumbing & Water", categorySource.getCategoryById(2)?.name)

        val updated = listOf(
            ComplaintCategory(3, "HVAC & AC", "Air conditioning units")
        )
        categorySource.replaceCategories(updated)
        val stored = categorySource.getAllCategories()
        assertEquals(1, stored.size)
        assertEquals(3, stored.first().id)
    }

    @Test
    fun draftDataSource_enforcesPerUserIsolationSearchEscapingAndReferencedPhotos() = runBlocking {
        categorySource.replaceCategories(
            listOf(ComplaintCategory(1, "Electrical Problems", "Lights"))
        )

        val userADraft = draftSource.insert(
            ComplaintDraft(
                userId = 101,
                categoryId = 1,
                categoryName = null,
                title = "50% Dim Classroom_Light",
                description = "Flickers heavily",
                location = "Building A - Room 101",
                photoUri = "/data/user/0/com.sazconf.campusfix.debug/files/draft_photos/a.jpg",
                createdAt = 1000L,
                updatedAt = 2000L
            )
        )
        val userBDraft = draftSource.insert(
            ComplaintDraft(
                userId = 202,
                categoryId = 1,
                categoryName = "Electrical Problems",
                title = "Broken Outlet",
                description = "Sparking socket",
                location = "Building B - Room 202",
                photoUri = null,
                createdAt = 1500L,
                updatedAt = 2500L
            )
        )

        // Category name resolves via LEFT JOIN when category_name column was null
        val loadedA = draftSource.getByIdForUser(userId = 101, draftId = userADraft.id)
        assertNotNull(loadedA)
        assertEquals("Electrical Problems", loadedA?.categoryName)

        // Strict per-user isolation (OI-07)
        assertNull(draftSource.getByIdForUser(userId = 101, draftId = userBDraft.id))
        assertEquals(1, draftSource.getAllByUser(101).size)
        assertEquals(1, draftSource.getAllByUser(202).size)

        // Special SQL LIKE wildcards (% and _) are escaped literally
        assertEquals(1, draftSource.searchByUser(101, "50%").size)
        assertEquals(1, draftSource.searchByUser(101, "Classroom_Light").size)
        assertEquals(0, draftSource.searchByUser(101, "99%").size)

        // Referenced photo paths return only non-null draft photos
        val referenced = draftSource.getAllReferencedPhotoPaths()
        assertEquals(1, referenced.size)
        assertTrue(referenced.contains("/data/user/0/com.sazconf.campusfix.debug/files/draft_photos/a.jpg"))
    }
}
