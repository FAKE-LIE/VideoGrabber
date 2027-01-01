package com.videograbber.app.data.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateSignerComparisonTest {

    @Test
    fun emptySignaturesAreNotAccepted() {
        assertNull(AppUpdateSignerComparison.digestSet(emptyList()))
        assertFalse(AppUpdateSignerComparison.matches(null, setOf("a")))
        assertFalse(AppUpdateSignerComparison.matches(setOf("a"), null))
        assertFalse(AppUpdateSignerComparison.matches(emptySet(), emptySet()))
    }

    @Test
    fun comparesSignerSets() {
        val first = AppUpdateSignerComparison.digestSet(listOf("cert-a".toByteArray()))
        val second = AppUpdateSignerComparison.digestSet(listOf("cert-a".toByteArray()))
        val different = AppUpdateSignerComparison.digestSet(listOf("cert-b".toByteArray()))
        assertTrue(AppUpdateSignerComparison.matches(first, second))
        assertFalse(AppUpdateSignerComparison.matches(first, different))
    }
}
