package com.findback.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchTest {
    private val items = seedItems()
    private val reports = seedReports()
    private fun item(id: String) = items.first { it.id == id }
    private fun report(id: String) = reports.first { it.id == id }

    @Test
    fun lostKeysMatchTheKeysInCabinetA() {
        val s = reportMatch(report("BM-005"), item("FB-026"))
        println("BM-005 ↔ FB-026: ${s.score}% ${s.reasons}")
        assertTrue(s.score >= 70)
    }

    @Test
    fun keysDoNotMatchAWallet() {
        val s = reportMatch(report("BM-005"), item("FB-031"))
        println("BM-005 ↔ FB-031: ${s.score}%")
        assertTrue(s.score < MATCH_THRESHOLD)
    }

    @Test
    fun claimantDescriptionWithoutDiacriticsStillMatches() {
        val m = matchScore(item("FB-026"), "co 3 chia, moc khoa mau xanh, mot chia co cham son do", "Sảnh A")
        println("không dấu: ${m.score}% ${m.matched}")
        assertTrue(m.score >= 70)
    }

    @Test
    fun wrongGuessStaysBelowHandoverThreshold() {
        val m = matchScore(item("FB-026"), "chìa khóa xe máy màu đen", "Căng tin")
        println("đoán sai: ${m.score}%")
        assertTrue(m.score < 40)
    }

    @Test
    fun categoryIsGuessedFromName() {
        assertEquals(Category.KEY, guessCategory("Chùm chìa khóa"))
        assertEquals(Category.WALLET, guessCategory("Ví da nâu"))
        assertEquals(Category.CARD, guessCategory("Thẻ sinh viên"))
    }
}
