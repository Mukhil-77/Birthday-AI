package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.BirthdayAiProcessor
import com.example.data.ai.ExtractionState
import com.example.data.model.Birthday
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Birthday AI", appName)
    }

    @Test
    fun `test ai processor heuristic extraction with generic names`() = runBlocking {
        val processor = BirthdayAiProcessor()
        val result = processor.processInput("Alice's birthday is 12/05/2005. Bob is 03/08/2006.")

        assertEquals(2, result.items.size)
        assertEquals("Alice", result.items[0].name)
        assertEquals(5, result.items[0].birthMonth)
        assertEquals(12, result.items[0].birthDay)

        assertEquals("Bob", result.items[1].name)
        assertEquals(8, result.items[1].birthMonth)
        assertEquals(3, result.items[1].birthDay)
    }

    @Test
    fun `test complex structured birthday list parsing with generic demo names and missing name`() = runBlocking {
        val processor = BirthdayAiProcessor()
        val input = """
January
• Alice — 08/01/2005
• Bob — 09/01/2006
• Charlie — 22/01/2006

February
• Emma — 02/02/2006
• David — 07/02/2006
• Olivia — 22/02/2006

March
• Noah — 09/03/2006
• Grace — 15/03/2006

May
• Henry — 11/05/2006
• 5/2/2005
        """.trimIndent()

        val result = processor.processInput(input)

        // Total 10 extracted items
        assertEquals(10, result.items.size)

        // 1. Alice
        val alice = result.items[0]
        assertEquals("Alice", alice.name)
        assertEquals(1, alice.birthMonth)
        assertEquals(8, alice.birthDay)
        assertEquals(2005, alice.birthYear)
        assertEquals(ExtractionState.READY, alice.state)

        // 2. Bob
        val bob = result.items[1]
        assertEquals("Bob", bob.name)
        assertEquals(1, bob.birthMonth)
        assertEquals(9, bob.birthDay)
        assertEquals(2006, bob.birthYear)

        // 3. Charlie
        val charlie = result.items[2]
        assertEquals("Charlie", charlie.name)
        assertEquals(1, charlie.birthMonth)
        assertEquals(22, charlie.birthDay)
        assertEquals(2006, charlie.birthYear)

        // 4. Emma
        val emma = result.items[3]
        assertEquals("Emma", emma.name)
        assertEquals(2, emma.birthMonth)
        assertEquals(2, emma.birthDay)

        // 5. David
        val david = result.items[4]
        assertEquals("David", david.name)
        assertEquals(2, david.birthMonth)
        assertEquals(7, david.birthDay)

        // 6. Olivia
        val olivia = result.items[5]
        assertEquals("Olivia", olivia.name)
        assertEquals(2, olivia.birthMonth)
        assertEquals(22, olivia.birthDay)

        // 7. Noah
        val noah = result.items[6]
        assertEquals("Noah", noah.name)
        assertEquals(3, noah.birthMonth)
        assertEquals(9, noah.birthDay)

        // 8. Grace
        val grace = result.items[7]
        assertEquals("Grace", grace.name)
        assertEquals(3, grace.birthMonth)
        assertEquals(15, grace.birthDay)

        // 9. Henry
        val henry = result.items[8]
        assertEquals("Henry", henry.name)
        assertEquals(5, henry.birthMonth)
        assertEquals(11, henry.birthDay)

        // 10. Problem item • 5/2/2005 in May
        val problemItem = result.items[9]
        assertTrue(problemItem.missingName)
        assertTrue(problemItem.isAmbiguousDate)
        assertTrue(problemItem.needsClarification)
        assertEquals("May", problemItem.sectionHeading)
        assertEquals(2, problemItem.entryIndexInSection)
        assertTrue(problemItem.originalSourceText.contains("5/2/2005"))
        assertTrue(problemItem.issues.any { it.contains("no person's name") || it.contains("Missing person name") })
        assertTrue(problemItem.ambiguousOptions.size >= 2)

        // Test resolving unified clarification
        val resolved = processor.resolveUnifiedClarification(
            extracted = problemItem,
            resolvedName = "Henry",
            chosenOption = problemItem.ambiguousOptions[0],
            customMonth = null,
            customDay = null,
            customYear = null
        )

        assertEquals("Henry", resolved.name)
        assertFalse(resolved.missingName)
        assertFalse(resolved.isAmbiguousDate)
        assertFalse(resolved.needsClarification)
        assertEquals(ExtractionState.READY, resolved.state)
    }

    @Test
    fun `test suspicious year detection`() = runBlocking {
        val processor = BirthdayAiProcessor()
        val result = processor.processInput("Alice — 05/03/2204")

        assertEquals(1, result.items.size)
        val item = result.items[0]
        assertEquals("Alice", item.name)
        assertEquals(ExtractionState.NEEDS_CLARIFICATION, item.state)
        assertTrue(item.issues.any { it.contains("2204") && it.contains("outside the supported birthday range") })
    }

    @Test
    fun `test duplicate detection in batch and existing records`() = runBlocking {
        val processor = BirthdayAiProcessor()
        val existingBirthdays = listOf(
            Birthday(
                id = 1,
                name = "David",
                birthMonth = 2,
                birthDay = 7,
                birthYear = 2006,
                relationship = "Friend"
            )
        )

        val input = """
• David — 07/02/2006
• David — 07/02/2006
• Olivia — 22/02/2006
        """.trimIndent()

        val result = processor.processInput(input, existingBirthdays)

        assertEquals(3, result.items.size)
        // First David matches existing database record
        assertTrue(result.items[0].isExistingDuplicate || result.items[0].isInternalDuplicate)
        // Second David is an internal duplicate within the batch
        assertTrue(result.items[1].isInternalDuplicate)
        // Olivia is clean and ready
        assertFalse(result.items[2].isInternalDuplicate)
        assertFalse(result.items[2].isExistingDuplicate)
        assertEquals(ExtractionState.READY, result.items[2].state)
    }
}
