package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.model.CropRect
import com.example.model.DraftItem
import com.example.model.PageComment
import com.example.model.PdfEditableTextBlock
import com.example.model.RecentItem
import com.example.model.SavedPageDraft
import com.example.model.SheetConfig
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Structured local SQLite database for Page Weaver (WAL mode, parameterized queries, atomic transactions).
 * Replaces main-thread SharedPreferences JSON blobs for Recents, Drafts, Draft Pages, and User Preferences.
 */
class PageWeaverDatabase private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_RECENTS (
                id TEXT PRIMARY KEY NOT NULL,
                file_name TEXT NOT NULL,
                file_path TEXT NOT NULL,
                timestamp INTEGER NOT NULL,
                division_method TEXT NOT NULL,
                page_count INTEGER NOT NULL,
                sheet_count INTEGER NOT NULL,
                file_size_formatted TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_recents_timestamp ON $TABLE_RECENTS(timestamp DESC)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_DRAFTS (
                id TEXT PRIMARY KEY NOT NULL,
                title TEXT NOT NULL,
                last_modified INTEGER NOT NULL,
                page_count INTEGER NOT NULL,
                sheet_count INTEGER NOT NULL,
                division_method TEXT NOT NULL,
                thumbnail_file_name TEXT,
                config_json TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_drafts_modified ON $TABLE_DRAFTS(last_modified DESC)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_DRAFT_PAGES (
                id TEXT NOT NULL,
                draft_id TEXT NOT NULL,
                sort_order INTEGER NOT NULL,
                source_name TEXT NOT NULL,
                original_page_index INTEGER NOT NULL,
                image_file_name TEXT NOT NULL,
                rotation_degrees INTEGER NOT NULL,
                is_blank INTEGER NOT NULL,
                crop_json TEXT,
                pdf_file_path TEXT,
                pdf_page_width_pt INTEGER NOT NULL,
                pdf_page_height_pt INTEGER NOT NULL,
                text_edits_json TEXT,
                speaker_notes TEXT,
                comments_json TEXT,
                PRIMARY KEY (draft_id, id),
                FOREIGN KEY (draft_id) REFERENCES $TABLE_DRAFTS(id) ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_draft_pages_order ON $TABLE_DRAFT_PAGES(draft_id, sort_order ASC)")

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_PREFERENCES (
                pref_key TEXT PRIMARY KEY NOT NULL,
                pref_value TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
        if (oldVersion < 2) {
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFT_PAGES ADD COLUMN speaker_notes TEXT") }.onFailure { com.example.util.AppLogger.d("PageWeaverDatabase", "Operation failed", it) }
            runCatching { db.execSQL("ALTER TABLE $TABLE_DRAFT_PAGES ADD COLUMN comments_json TEXT") }.onFailure { com.example.util.AppLogger.d("PageWeaverDatabase", "Operation failed", it) }
        }
    }

    // ==========================================
    // KEY-VALUE PREFERENCES TABLE (OFF-MAIN-THREAD)
    // ==========================================

    fun getPreferenceString(key: String): String? {
        return readableDatabase.query(
            TABLE_PREFERENCES,
            arrayOf("pref_value"),
            "pref_key = ?",
            arrayOf(key),
            null,
            null,
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    fun putPreferenceString(key: String, value: String) {
        val values = ContentValues().apply {
            put("pref_key", key)
            put("pref_value", value)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(TABLE_PREFERENCES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // ==========================================
    // RECENTS TABLE
    // ==========================================

    fun getAllRecents(): List<RecentItem> {
        val results = mutableListOf<RecentItem>()
        readableDatabase.query(
            TABLE_RECENTS,
            arrayOf("id", "file_name", "file_path", "timestamp", "division_method", "page_count", "sheet_count", "file_size_formatted"),
            null,
            null,
            null,
            null,
            "timestamp DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                results.add(
                    RecentItem(
                        id = cursor.getString(0),
                        fileName = cursor.getString(1),
                        filePath = cursor.getString(2),
                        timestamp = cursor.getLong(3),
                        divisionMethod = cursor.getString(4),
                        pageCount = cursor.getInt(5),
                        sheetCount = cursor.getInt(6),
                        fileSizeFormatted = cursor.getString(7)
                    )
                )
            }
        }
        return results
    }

    fun replaceAllRecents(items: List<RecentItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_RECENTS, null, null)
            items.forEach { item ->
                val cv = ContentValues().apply {
                    put("id", item.id)
                    put("file_name", item.fileName)
                    put("file_path", item.filePath)
                    put("timestamp", item.timestamp)
                    put("division_method", item.divisionMethod)
                    put("page_count", item.pageCount)
                    put("sheet_count", item.sheetCount)
                    put("file_size_formatted", item.fileSizeFormatted)
                }
                db.insertWithOnConflict(TABLE_RECENTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ==========================================
    // DRAFTS & DRAFT_PAGES TABLES
    // ==========================================

    fun getAllDrafts(parseConfig: (JSONObject?) -> SheetConfig): List<DraftItem> {
        val db = readableDatabase
        val pagesByDraft = HashMap<String, MutableList<SavedPageDraft>>()

        db.query(
            TABLE_DRAFT_PAGES,
            arrayOf(
                "id", "draft_id", "source_name", "original_page_index", "image_file_name",
                "rotation_degrees", "is_blank", "crop_json", "pdf_file_path",
                "pdf_page_width_pt", "pdf_page_height_pt", "text_edits_json",
                "speaker_notes", "comments_json"
            ),
            null,
            null,
            null,
            null,
            "draft_id ASC, sort_order ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val draftId = cursor.getString(1)
                val cropJsonStr = cursor.getString(7)
                val cropRect = cropJsonStr?.takeIf { it.isNotBlank() }?.let { raw ->
                    runCatching {
                        val obj = JSONObject(raw)
                        CropRect(
                            left = obj.optDouble("left", 0.0).toFloat(),
                            top = obj.optDouble("top", 0.0).toFloat(),
                            right = obj.optDouble("right", 1.0).toFloat(),
                            bottom = obj.optDouble("bottom", 1.0).toFloat()
                        )
                    }.onFailure { com.example.util.AppLogger.d("PageWeaverDatabase", "Operation failed", it) }.getOrNull()
                }
                val textEditsStr = cursor.getString(11)
                val textEdits = parseTextEditsJson(textEditsStr)
                val speakerNotes = cursor.getString(12) ?: ""
                val comments = parseCommentsJson(cursor.getString(13))
                val savedPage = SavedPageDraft(
                    id = cursor.getString(0),
                    sourceName = cursor.getString(2),
                    originalPageIndex = cursor.getInt(3),
                    imageFileName = cursor.getString(4),
                    rotationDegrees = cursor.getInt(5),
                    isBlank = cursor.getInt(6) != 0,
                    cropRect = cropRect,
                    pdfFilePath = cursor.getString(8)?.takeIf { it.isNotBlank() },
                    pdfPageWidthPt = cursor.getInt(9),
                    pdfPageHeightPt = cursor.getInt(10),
                    textEdits = textEdits,
                    speakerNotes = speakerNotes,
                    comments = comments
                )
                pagesByDraft.getOrPut(draftId) { mutableListOf() }.add(savedPage)
            }
        }

        val drafts = mutableListOf<DraftItem>()
        db.query(
            TABLE_DRAFTS,
            arrayOf("id", "title", "last_modified", "page_count", "sheet_count", "division_method", "thumbnail_file_name", "config_json"),
            null,
            null,
            null,
            null,
            "last_modified DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                val configObj = runCatching { JSONObject(cursor.getString(7)) }.onFailure { com.example.util.AppLogger.d("PageWeaverDatabase", "Operation failed", it) }.getOrNull()
                drafts.add(
                    DraftItem(
                        id = id,
                        title = cursor.getString(1),
                        lastModified = cursor.getLong(2),
                        pageCount = cursor.getInt(3),
                        sheetCount = cursor.getInt(4),
                        divisionMethod = cursor.getString(5),
                        config = parseConfig(configObj),
                        pages = pagesByDraft[id] ?: emptyList(),
                        thumbnailFileName = cursor.getString(6)
                    )
                )
            }
        }
        return drafts
    }

    fun replaceAllDrafts(drafts: List<DraftItem>, serializeConfig: (SheetConfig) -> JSONObject) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_DRAFT_PAGES, null, null)
            db.delete(TABLE_DRAFTS, null, null)
            drafts.forEach { draft ->
                val dCv = ContentValues().apply {
                    put("id", draft.id)
                    put("title", draft.title)
                    put("last_modified", draft.lastModified)
                    put("page_count", draft.pageCount)
                    put("sheet_count", draft.sheetCount)
                    put("division_method", draft.divisionMethod)
                    put("thumbnail_file_name", draft.thumbnailFileName)
                    put("config_json", serializeConfig(draft.config).toString())
                }
                db.insertWithOnConflict(TABLE_DRAFTS, null, dCv, SQLiteDatabase.CONFLICT_REPLACE)

                draft.pages.forEachIndexed { idx, p ->
                    val pCv = ContentValues().apply {
                        put("id", p.id)
                        put("draft_id", draft.id)
                        put("sort_order", idx)
                        put("source_name", p.sourceName)
                        put("original_page_index", p.originalPageIndex)
                        put("image_file_name", p.imageFileName)
                        put("rotation_degrees", p.rotationDegrees)
                        put("is_blank", if (p.isBlank) 1 else 0)
                        put(
                            "crop_json",
                            p.cropRect?.let { cr ->
                                JSONObject().apply {
                                    put("left", cr.left.toDouble())
                                    put("top", cr.top.toDouble())
                                    put("right", cr.right.toDouble())
                                    put("bottom", cr.bottom.toDouble())
                                }.toString()
                            }
                        )
                        put("pdf_file_path", p.pdfFilePath)
                        put("pdf_page_width_pt", p.pdfPageWidthPt)
                        put("pdf_page_height_pt", p.pdfPageHeightPt)
                        put(
                            "text_edits_json",
                            if (p.textEdits.isNotEmpty()) serializeTextEditsJson(p.textEdits) else null
                        )
                        put("speaker_notes", p.speakerNotes.takeIf { it.isNotBlank() })
                        put(
                            "comments_json",
                            if (p.comments.isNotEmpty()) serializeCommentsJson(p.comments) else null
                        )
                    }
                    db.insertWithOnConflict(TABLE_DRAFT_PAGES, null, pCv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun serializeTextEditsJson(edits: List<PdfEditableTextBlock>): String {
        val arr = JSONArray()
        edits.forEach { edit ->
            arr.put(
                JSONObject().apply {
                    put("id", edit.id)
                    put("text", edit.text)
                    put("normalizedLeft", edit.normalizedLeft.toDouble())
                    put("normalizedTop", edit.normalizedTop.toDouble())
                    put("normalizedRight", edit.normalizedRight.toDouble())
                    put("normalizedBottom", edit.normalizedBottom.toDouble())
                    put("fontSizePt", edit.fontSizePt.toDouble())
                    put("isBold", edit.isBold)
                    put("isItalic", edit.isItalic)
                    if (edit.fontName != null) put("fontName", edit.fontName)
                    put("textColorHex", edit.textColorHex)
                    put("backgroundColorHex", edit.backgroundColorHex)
                    put("isSerif", edit.isSerif)
                    put("confidence", edit.confidence.toDouble())
                    put("sourceTag", edit.sourceTag)
                    put("rotationDegrees", com.example.model.normalizeRotationDegrees(edit.rotationDegrees))
                }
            )
        }
        return arr.toString()
    }

    private fun parseTextEditsJson(raw: String?): List<PdfEditableTextBlock> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<PdfEditableTextBlock>()
            for (i in 0 until arr.length()) {
                val eObj = arr.getJSONObject(i)
                list.add(
                    PdfEditableTextBlock(
                        id = eObj.optString("id", UUID.randomUUID().toString()),
                        text = eObj.optString("text", ""),
                        normalizedLeft = eObj.optDouble("normalizedLeft", 0.0).toFloat(),
                        normalizedTop = eObj.optDouble("normalizedTop", 0.0).toFloat(),
                        normalizedRight = eObj.optDouble("normalizedRight", 1.0).toFloat(),
                        normalizedBottom = eObj.optDouble("normalizedBottom", 1.0).toFloat(),
                        fontSizePt = eObj.optDouble("fontSizePt", 12.0).toFloat(),
                        isBold = eObj.optBoolean("isBold", false),
                        isItalic = eObj.optBoolean("isItalic", false),
                        fontName = if (eObj.has("fontName") && !eObj.isNull("fontName")) eObj.optString("fontName") else null,
                        textColorHex = eObj.optString("textColorHex", "#000000"),
                        backgroundColorHex = eObj.optString("backgroundColorHex", "#FFFFFF"),
                        isSerif = eObj.optBoolean("isSerif", false),
                        confidence = eObj.optDouble("confidence", 1.0).toFloat(),
                        sourceTag = eObj.optString("sourceTag", "OCR"),
                        rotationDegrees = com.example.model.normalizeRotationDegrees(eObj.optInt("rotationDegrees", 0))
                    )
                )
            }
            list
        }.onFailure { com.example.util.AppLogger.d("PageWeaverDatabase", "Operation failed", it) }.getOrDefault(emptyList())
    }

    private fun serializeCommentsJson(comments: List<PageComment>): String {
        val arr = JSONArray()
        comments.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("author", c.author)
                    put("text", c.text)
                    put("timestampMs", c.timestampMs)
                    put("isResolved", c.isResolved)
                }
            )
        }
        return arr.toString()
    }

    private fun parseCommentsJson(raw: String?): List<PageComment> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<PageComment>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val text = obj.optString("text", "")
                if (text.isNotBlank()) {
                    list.add(
                        PageComment(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            author = obj.optString("author", "You"),
                            text = text,
                            timestampMs = obj.optLong("timestampMs", System.currentTimeMillis()),
                            isResolved = obj.optBoolean("isResolved", false)
                        )
                    )
                }
            }
            list
        }.onFailure { com.example.util.AppLogger.d("PageWeaverDatabase", "Operation failed", it) }.getOrDefault(emptyList())
    }

    companion object {
        private const val DB_NAME = "pageweaver_studio.db"
        private const val DB_VERSION = 2

        private const val TABLE_RECENTS = "recents"
        private const val TABLE_DRAFTS = "drafts"
        private const val TABLE_DRAFT_PAGES = "draft_pages"
        private const val TABLE_PREFERENCES = "app_preferences"

        @Volatile
        private var instance: PageWeaverDatabase? = null

        fun getInstance(context: Context): PageWeaverDatabase {
            return instance ?: synchronized(this) {
                instance ?: PageWeaverDatabase(context.applicationContext).also { instance = it }
            }
        }
    }
}
