package com.patrickzedler.grocy.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class CacheFileNameTest {

    @Test
    fun aPlainNameStaysAsItIs() {
        assertEquals("Manual dishwasher.pdf", cacheFileNameOf("Manual dishwasher.pdf"))
    }

    @Test
    fun directoriesAreDropped() {
        assertEquals("passwd", cacheFileNameOf("../../etc/passwd"))
        assertEquals("evil.pdf", cacheFileNameOf("..\\..\\evil.pdf"))
    }

    @Test
    fun nothingBecomesHiddenOrEmpty() {
        assertEquals("bashrc", cacheFileNameOf(".bashrc"))
        assertEquals("file", cacheFileNameOf(".."))
        assertEquals("file", cacheFileNameOf(""))
    }

    @Test
    fun charactersFileSystemsRejectAreRemoved() {
        assertEquals("ab.pdf", cacheFileNameOf("a\u0000<b>?.pdf"))
    }
}
