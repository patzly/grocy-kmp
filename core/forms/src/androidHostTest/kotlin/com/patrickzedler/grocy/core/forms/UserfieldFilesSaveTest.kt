package com.patrickzedler.grocy.core.forms

import com.patrickzedler.grocy.core.model.masterdata.Userfield
import com.patrickzedler.grocy.core.model.masterdata.UserfieldType
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class UserfieldFilesSaveTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)
    private val field = Userfield(1, "products", "manual", "Manual", UserfieldType.FILE)

    @AfterTest
    fun tearDown() {
        environment.close()
    }

    private fun requests() = environment.server.requests
        .map { "${it.method.value} ${it.url.encodedPath}" }

    @Test
    fun aChosenFileIsUploadedBeforeTheSaveAndTheOldOneDeletedAfter() = runTest(dispatcher) {
        val input = UserfieldInput(field, "eDEucGRm_V2FycmFudHkucGRm", filesEditable = true)
        input.fileChange = UserfieldFileChange.Replace(
            UserfieldFile("x2.pdf", "Bill.pdf"),
            byteArrayOf(1),
        )

        val beforeSave = listOf(input).savingFiles(environment.repository) { requests() }

        assertEquals(listOf("PUT /api/files/userfiles/eDIucGRm"), beforeSave)
        assertEquals(
            beforeSave + "DELETE /api/files/userfiles/eDEucGRm",
            requests(),
        )
        assertEquals("eDIucGRm_QmlsbC5wZGY=", input.savedValue)
        assertNull(input.fileChange)
    }

    @Test
    fun aDeletedFileGoesOnlyAfterTheSave() = runTest(dispatcher) {
        val input = UserfieldInput(field, "eDEucGRm_V2FycmFudHkucGRm", filesEditable = true)
        input.fileChange = UserfieldFileChange.Delete

        val beforeSave = listOf(input).savingFiles(environment.repository) { requests() }

        assertEquals(emptyList(), beforeSave)
        assertEquals(listOf("DELETE /api/files/userfiles/eDEucGRm"), requests())
        assertEquals("", input.savedValue)
    }

    @Test
    fun untouchedFilesAreLeftAlone() = runTest(dispatcher) {
        val input = UserfieldInput(field, "eDEucGRm_V2FycmFudHkucGRm", filesEditable = true)

        listOf(input).savingFiles(environment.repository) {}

        assertEquals(emptyList(), requests())
    }
}
