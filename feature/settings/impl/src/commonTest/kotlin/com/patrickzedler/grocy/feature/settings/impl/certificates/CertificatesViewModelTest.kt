package com.patrickzedler.grocy.feature.settings.impl.certificates

import com.patrickzedler.grocy.core.data.auth.AuthRepository
import com.patrickzedler.grocy.core.data.settings.CertificateRepository
import com.patrickzedler.grocy.core.network.PostQuantumSupport
import com.patrickzedler.grocy.core.testing.FakeCredentialStore
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import com.patrickzedler.grocy.core.testing.FakeSettingsStore
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class CertificatesViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(support: PostQuantumSupport) = CertificatesViewModel(
        repository = CertificateRepository(
            FakeSettingsStore(),
            backgroundScope + UnconfinedTestDispatcher(testScheduler),
        ),
        server = MutableStateFlow(null),
        authRepository = AuthRepository(
            FakeCredentialStore(),
            FakeGrocyServer(requestDispatcher = dispatcher).api,
        ),
        findPostQuantumSupport = { support },
    )

    @Test
    fun whatTheDeviceCanDoIsFoundOutWhenThePageOpens() = runTest(dispatcher) {
        val viewModel = viewModel(PostQuantumSupport.UNSUPPORTED)
        assertNull(viewModel.postQuantumSupport)

        advanceUntilIdle()

        assertEquals(PostQuantumSupport.UNSUPPORTED, viewModel.postQuantumSupport)
    }

    @Test
    fun switchingPostQuantumOnIsStored() = runTest(dispatcher) {
        val viewModel = viewModel(PostQuantumSupport.OPTIONAL)

        viewModel.setPostQuantum(true)
        advanceUntilIdle()

        assertTrue(viewModel.settings.value!!.postQuantum)
    }
}
