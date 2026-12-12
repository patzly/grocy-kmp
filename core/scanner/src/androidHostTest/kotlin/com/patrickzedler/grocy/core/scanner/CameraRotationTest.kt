package com.patrickzedler.grocy.core.scanner

import kotlin.test.Test
import kotlin.test.assertEquals

class CameraRotationTest {

    private val preview = mutableListOf<Int>()
    private val analysis = mutableListOf<Int>()
    private val rotation = CameraRotation(
        initial = 1,
        targets = listOf(RotationTarget(preview::add), RotationTarget(analysis::add)),
    )

    @Test
    fun changedRotationReachesAllUseCases() {
        rotation.update(3)

        assertEquals(listOf(3) to listOf(3), preview.toList() to analysis.toList())
    }

    @Test
    fun sameRotationSetsNothing() {
        rotation.update(1)

        assertEquals(emptyList<Int>() to emptyList(), preview.toList() to analysis.toList())
    }
}
