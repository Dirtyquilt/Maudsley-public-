package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MaudsleyRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches PsychRx Guide`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PsychRx Guide", context.getString(R.string.app_name))
    }

    @Test
    fun `Phase 1 tracker and index load all 15 chapters with zero extracted clinical topics`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MaudsleyRepository(context)
        val bundle = repo.loadDataBundle()

        assertEquals(1, bundle.tracker.phase)
        assertEquals(15, bundle.tracker.chapters.size)
        assertEquals(234, bundle.coverage.totalItems)
        assertEquals(234, bundle.coverage.todoCount)
        assertEquals(0, bundle.coverage.approvedCount)
        assertTrue(bundle.conditions.size >= 60)
        assertTrue(bundle.drugs.size >= 150)
    }
}
