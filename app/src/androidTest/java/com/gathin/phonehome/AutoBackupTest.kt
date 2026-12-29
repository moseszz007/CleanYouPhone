package com.gathin.phonehome

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.gathin.phonehome.data.AutoBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AutoBackupTest {

    @Test
    fun savesAndLoadsSnapshot() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = AutoBackup.file(context)
        val existed = file.exists()
        val previous = if (existed) file.readText() else null
        try {
            assertTrue(AutoBackup.save(context, "{\"version\":1}"))
            assertEquals("{\"version\":1}", AutoBackup.load(context))
        } finally {
            if (existed && previous != null) file.writeText(previous) else file.delete()
        }
    }

    @Test
    fun missingSnapshotReturnsNull() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = AutoBackup.file(context)
        val existed = file.exists()
        val previous = if (existed) file.readText() else null
        try {
            file.delete()
            assertNull(AutoBackup.load(context))
        } finally {
            if (existed && previous != null) file.writeText(previous)
        }
    }
}
