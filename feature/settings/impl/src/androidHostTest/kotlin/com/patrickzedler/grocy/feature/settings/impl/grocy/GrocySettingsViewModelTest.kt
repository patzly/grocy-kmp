package com.patrickzedler.grocy.feature.settings.impl.grocy

import com.patrickzedler.grocy.core.model.server.ServerConfig
import com.patrickzedler.grocy.core.testing.FakeGrocyServer
import com.patrickzedler.grocy.core.testing.RepositoryTestEnvironment
import io.ktor.http.HttpMethod
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

class GrocySettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val environment = RepositoryTestEnvironment(dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        environment.close()
        Dispatchers.resetMain()
    }

    @Test
    fun showsTheEagerConfigurationInItsFirstFrame() {
        // The app scope's flow itself, so switched off features are hidden right away
        val config = MutableStateFlow<ServerConfig?>(ServerConfig(stock = false))

        val viewModel = GrocySettingsViewModel(config, environment.repository)

        assertSame(config, viewModel.serverConfig)
    }

    @Test
    fun unknownLoggedInUserIsDownloadedForChangePassword() = runTest(dispatcher) {
        val viewModel = GrocySettingsViewModel(MutableStateFlow(null), environment.repository)

        advanceUntilIdle()

        assertEquals(1, viewModel.currentUserId.value)
    }

    @Test
    fun knownLoggedInUserIsNotDownloadedAgain() = runTest(dispatcher) {
        environment.repository.refreshCurrentUser()
        advanceUntilIdle()
        val before = environment.server.requestsTo(FakeGrocyServer.USER_PATH, HttpMethod.Get).size

        val viewModel = GrocySettingsViewModel(MutableStateFlow(null), environment.repository)
        advanceUntilIdle()

        assertEquals(1, viewModel.currentUserId.value)
        val after = environment.server.requestsTo(FakeGrocyServer.USER_PATH, HttpMethod.Get).size
        assertEquals(before, after)
    }
}
