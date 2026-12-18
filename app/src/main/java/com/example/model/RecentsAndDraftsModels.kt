package com.example.model

import android.net.Uri
import java.io.Serializable

data class RecentItem(
    val id: String,
    val fileName: String,
    val filePath: String,
    val timestamp: Long,
    val divisionMethod: String,
    val pageCount: Int,
    val sheetCount: Int,
    val fileSizeFormatted: String
)

data class SavedPageDraft(
    val id: String,
    val sourceName: String,
    val originalPageIndex: Int,
    val imageFileName: String, // Filename inside drafts cache folder
    val rotationDegrees: Int = 0,
    val isBlank: Boolean = false,
    val cropRect: CropRect? = null,
    val pdfFilePath: String? = null,
    val pdfPageWidthPt: Int = 595,
    val pdfPageHeightPt: Int = 842,
    val textEdits: List<PdfEditableTextBlock> = emptyList(),
    val speakerNotes: String = "",
    val comments: List<PageComment> = emptyList()
)

data class DraftItem(
    val id: String,
    val title: String,
    val lastModified: Long,
    val pageCount: Int,
    val sheetCount: Int,
    val divisionMethod: String,
    val config: SheetConfig,
    val pages: List<SavedPageDraft>,
    val thumbnailFileName: String? = null
)
