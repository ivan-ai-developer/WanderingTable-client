package ru.gohasoft.wanderingtable.remoteui.publisher

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.gohasoft.wanderingtable.remoteui.content.newsRegistry
import ru.gohasoft.wanderingtable.remoteui.content.saturdayCard
import ru.gohasoft.wanderingtable.remoteui.content.summerTournament

class NewsCatalogTest {
    private val root = File(".").absoluteFile.normalize()
    private val catalog = NewsCatalog(newsRegistry)

    @Test
    fun generatedRegistrySupportsNameRelativeOrAbsolutePathAndBothSeparators() {
        val summer = catalog.select("SummerTournament.kt", root)
        assertSame(summerTournament, summer.news)
        assertEquals("summer-tournament", summer.id)
        assertEquals(summer, catalog.select(summer.path, root))
        assertEquals(summer, catalog.select(root.resolve(summer.path).path, root))
        assertEquals(summer, catalog.select("content\\SummerTournament.kt", root))
        assertSame(saturdayCard, catalog.select("SaturdayCard.kt", root).news)
    }

    @Test
    fun explicitIdSurvivesRenameAndNonLatinName() {
        val news = summerTournament.copy(cardDocumentId = "summer-tournament")
        val renamed = NewsCatalog(mapOf("Лето.kt" to news))
        assertEquals("summer-tournament", renamed.select("Лето.kt", root).id)
    }

    @Test
    fun duplicateNamesRequirePathEvenWhenIdsDiffer() {
        val catalog = NewsCatalog(
            mapOf(
                "first/Cup.kt" to saturdayCard,
                "second/Cup.kt" to summerTournament.copy(cardDocumentId = "second-cup"),
            ),
        )
        val error = assertThrows(IllegalArgumentException::class.java) { catalog.select("Cup.kt", root) }
        assertTrue(error.message.orEmpty().contains("first/Cup.kt"))
        assertTrue(error.message.orEmpty().contains("second/Cup.kt"))
        assertEquals("second-cup", catalog.select("second/Cup.kt", root).id)
    }

    @Test
    fun conflictingExplicitAndDerivedIdsReportBothFiles() {
        val catalog = NewsCatalog(
            mapOf(
                "ClubCup.kt" to saturdayCard,
                "Other.kt" to summerTournament.copy(cardDocumentId = "club-cup"),
            ),
        )
        val error = assertThrows(IllegalArgumentException::class.java) { catalog.select("ClubCup.kt", root) }
        for (detail in listOf("ClubCup.kt", "Other.kt", "club-cup")) {
            assertTrue(error.message.orEmpty().contains(detail))
        }
    }

    @Test
    fun rejectsMissingSourcesAndIdsOutsideServerContract() {
        for (name in listOf("", "Missing.kt", "Tournament.kt", "../SummerTournament.kt")) {
            assertThrows(IllegalArgumentException::class.java) { catalog.select(name, root) }
        }
        for (id in listOf("Invalid", "2-cup", "a".repeat(65), "path/part", "")) {
            val invalid = NewsCatalog(mapOf("Cup.kt" to saturdayCard.copy(cardDocumentId = id)))
            assertThrows(IllegalArgumentException::class.java) { invalid.select("Cup.kt", root) }
        }
        val acronym = NewsCatalog(mapOf("RPGNight.kt" to saturdayCard))
        assertEquals("rpg-night", acronym.select("RPGNight.kt", root).id)
    }
}
