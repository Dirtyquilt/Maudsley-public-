package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MaudsleyRepository
import com.example.data.SearchResultItem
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
    fun `app name matches Maudsley Prescribing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Maudsley Prescribing", context.getString(R.string.app_name))
    }

    @Test
    fun `offline Maudsley 15e database loads all 15 chapters and links validly`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MaudsleyRepository(context)
        val db = repo.getDatabase()

        assertEquals(15, db.chapters.size)
        assertEquals(15, db.auditReport.chaptersProcessed)
        assertTrue("Expected >= 150 conditions", db.conditions.size >= 150)
        assertTrue("Expected >= 40 medications", db.medications.size >= 40)
        assertTrue("Expected >= 200 abbreviations", db.abbreviations.size >= 200)

        val condIds = db.conditions.map { it.id }.toSet()
        val medIds = db.medications.map { it.id }.toSet()
        db.conditions.forEach { c ->
            assertTrue("Condition ${c.id} has empty protocols", c.protocolSections.isNotEmpty())
            assertTrue("Condition ${c.id} has empty source excerpts", c.sourceExcerpts.isNotEmpty())
            c.relatedMedicationIds.forEach { assertTrue("Broken med link $it", it in medIds) }
            c.relatedConditionIds.forEach { assertTrue("Broken cond link $it", it in condIds) }
        }
        db.medications.forEach { m ->
            m.relatedConditionIds.forEach { assertTrue("Broken m2c link $it", it in condIds) }
        }
    }

    @Test
    fun `clinical search retrieves ranked matches for abbreviations synonyms and prescribing queries`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MaudsleyRepository(context)
        val db = repo.getDatabase()

        val testQueries = listOf(
            "TRD" to "treatment-resistant depression",
            "EPS" to "extrapyramidal",
            "Schizophrenia" to "schizophrenia",
            "Clozapine augmentation" to "clozapine",
            "Lithium monitoring" to "lithium",
            "Valproate in pregnancy" to "pregnancy",
            "Switching from fluoxetine to an MAOI" to "switching",
            "QT prolongation" to "qt",
            "Rapid tranquillisation" to "tranquillisation",
            "Akathisia" to "akathisia",
            "Serotonin syndrome" to "antidepressants",
            "Prozac" to "fluoxetine",
            "ADHD" to "adhd",
        )

        for ((query, expectedKeyword) in testQueries) {
            val results = repo.search(db, query)
            assertTrue("Expected results for '$query'", results.isNotEmpty())
            val top5Text = results.take(5).joinToString(" ") { item ->
                when (item) {
                    is SearchResultItem.ConditionMatch -> "${item.condition.title} ${item.condition.searchTerms.joinToString(" ")}"
                    is SearchResultItem.MedicationMatch -> "${item.medication.genericName} ${item.medication.brandNames.joinToString(" ")}"
                    is SearchResultItem.AbbreviationMatch -> "${item.abbr} ${item.expansion}"
                }
            }.lowercase()
            assertTrue(
                "Expected '$expectedKeyword' in top 5 for '$query', got: $top5Text",
                top5Text.contains(expectedKeyword),
            )
        }
    }
}
