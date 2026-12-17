package com.midroid.masarifi.data.backup

import com.midroid.masarifi.data.mm.XlsxReader
import java.io.ByteArrayInputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Import limits must stop reading as soon as the cap is crossed, instead of loading the whole file. */
class ImportStreamingLimitsTest {

    private val content = "abcde".toByteArray(Charsets.UTF_8)

    @Test fun backupReadLimitedReadsWithinCap() {
        assertArrayEquals(content, BackupService.readLimited(ByteArrayInputStream(content), 10))
    }

    @Test fun backupReadLimitedReadsAtExactCap() {
        assertArrayEquals(content, BackupService.readLimited(ByteArrayInputStream(content), 5))
    }

    @Test fun backupReadLimitedRefusesOverCap() {
        assertNull(BackupService.readLimited(ByteArrayInputStream(content), 4))
    }

    @Test fun backupReadLimitedRefusesNonPositiveCap() {
        assertNull(BackupService.readLimited(ByteArrayInputStream(content), 0))
    }

    @Test fun xlsxReadLimitedReadsWithinCap() {
        assertArrayEquals(content, XlsxReader.readLimited(ByteArrayInputStream(content), 10L))
    }

    @Test fun xlsxReadLimitedRefusesOverCap() {
        assertNull(XlsxReader.readLimited(ByteArrayInputStream(content), 4L))
    }

    @Test fun xlsxFirstSheetRefusesFileLargerThanCap() {
        // Larger than the 64MB input cap: readLimited refuses it before any full parse.
        val biggerThanCap = ByteArray(64 * 1024 * 1024 + 1)
        try {
            XlsxReader.readFirstSheet(ByteArrayInputStream(biggerThanCap))
            throw AssertionError("expected XlsxException")
        } catch (expected: XlsxReader.XlsxException) {
            assertEquals("File too large", expected.message)
        }
    }

    @Test fun restoreDetectorStillWorksAfterLimitedRead() {
        val json = """{"format":"masarifi-backup","schemaVersion":4,"accounts":[]}"""
        assertEquals(RestoreFileKind.APP_BACKUP, RestoreFileDetector.detect(BackupService.readLimited(ByteArrayInputStream(json.toByteArray()), 1024)!!, null))
    }
}
