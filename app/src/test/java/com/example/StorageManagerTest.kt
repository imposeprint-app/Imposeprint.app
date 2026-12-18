package com.example

import com.example.util.StorageManager
import com.example.util.StorageMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StorageManagerTest {

    @Test
    fun testFormatBytesFormatting() {
        assertEquals("0 KB", StorageMetrics.formatBytes(0L))
        assertEquals("0 KB", StorageMetrics.formatBytes(-50L))
        assertEquals("500 KB", StorageMetrics.formatBytes(500 * 1024L))
        assertEquals("3.5 MB", StorageMetrics.formatBytes((3.5 * 1024 * 1024).toLong()))
        assertEquals("1.25 GB", StorageMetrics.formatBytes((1.25 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun testGetDirectorySizeCalculation() {
        val tempDir = File.createTempFile("storage_test_", "").apply {
            delete()
            mkdirs()
        }
        try {
            val subDir = File(tempDir, "subdir").apply { mkdirs() }
            val file1 = File(tempDir, "file1.txt").apply {
                writeBytes(ByteArray(1024)) // 1 KB
            }
            val file2 = File(subDir, "file2.txt").apply {
                writeBytes(ByteArray(2048)) // 2 KB
            }

            val measuredSize = StorageManager.getDirectorySize(tempDir)
            assertEquals(3072L, measuredSize)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testStorageMetricsAggregation() {
        val metrics = StorageMetrics(
            cacheSizeBytes = 5 * 1024 * 1024L,
            recentsSizeBytes = 10 * 1024 * 1024L,
            draftsSizeBytes = 2 * 1024 * 1024L,
            totalSizeBytes = 17 * 1024 * 1024L,
            cacheFileCount = 8,
            recentsCount = 3,
            draftsCount = 1
        )

        assertEquals("5.0 MB", metrics.cacheFormatted)
        assertEquals("10.0 MB", metrics.recentsFormatted)
        assertEquals("2.0 MB", metrics.draftsFormatted)
        assertEquals("17.0 MB", metrics.totalFormatted)
        assertEquals(8, metrics.cacheFileCount)
        assertEquals(3, metrics.recentsCount)
        assertEquals(1, metrics.draftsCount)
    }
}
