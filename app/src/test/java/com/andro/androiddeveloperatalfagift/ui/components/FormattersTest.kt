package com.andro.androiddeveloperatalfagift.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattersTest {

    @Test
    fun rating() {
        assertEquals("7.8", Formatters.rating(7.8123))
        assertNull("unrated movies show text, not 0.0", Formatters.rating(0.0))
    }

    @Test
    fun runtime() {
        assertEquals("2h 47m", Formatters.runtime(167))
        assertEquals("45m", Formatters.runtime(45))
        assertNull(Formatters.runtime(null))
    }

    @Test
    fun dates() {
        assertEquals("1 Mar 2024", Formatters.reviewDate("2024-03-01T10:00:00.000Z"))
        assertNull(Formatters.reviewDate("garbage"))
        assertEquals("27 Feb 2024", Formatters.releaseDate("2024-02-27"))
    }

    @Test
    fun avatar() {
        assertEquals("https://gravatar.com/x.jpg", TmdbImages.avatar("/https://gravatar.com/x.jpg"))
        assertNull(TmdbImages.avatar(null))
    }
}
