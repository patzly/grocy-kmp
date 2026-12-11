package com.patrickzedler.grocy.core.data.settings

import com.patrickzedler.grocy.core.testing.FakeSettingsStore
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class ClientCertificateCheckTest {

    private val availableAliases = mutableSetOf<String>()

    private fun TestScope.scope() = backgroundScope + UnconfinedTestDispatcher(testScheduler)

    private fun TestScope.check(
        repository: CertificateRepository,
        isAvailable: (suspend (String) -> Boolean)? = { it in availableAliases },
    ) = ClientCertificateCheck(repository, isAvailable, scope())

    @Test
    fun aChosenCertificateMissingOnThisDeviceIsMissing() = runTest {
        val repository = CertificateRepository(FakeSettingsStore(), scope())
        repository.setClientAlias("phone")

        val check = check(repository)

        assertTrue(check.missing.value)
    }

    @Test
    fun anAvailableCertificateIsNotMissing() = runTest {
        availableAliases += "phone"
        val repository = CertificateRepository(FakeSettingsStore(), scope())
        repository.setClientAlias("phone")

        val check = check(repository)

        assertFalse(check.missing.value)
    }

    @Test
    fun withoutAClientCertificateNothingIsMissing() = runTest {
        val repository = CertificateRepository(FakeSettingsStore(), scope())

        val check = check(repository)

        assertFalse(check.missing.value)
    }

    @Test
    fun choosingTheSameCertificateAgainEndsTheWarningOnTheNextCheck() = runTest {
        val repository = CertificateRepository(FakeSettingsStore(), scope())
        repository.setClientAlias("phone")
        val check = check(repository)

        availableAliases += "phone"
        repository.setClientAlias("phone")
        check.recheck()

        assertFalse(check.missing.value)
    }

    @Test
    fun removingTheCertificateEndsTheWarning() = runTest {
        val repository = CertificateRepository(FakeSettingsStore(), scope())
        repository.setClientAlias("phone")
        val check = check(repository)

        repository.setClientAlias(null)

        assertFalse(check.missing.value)
    }

    @Test
    fun platformsThatKeepCertificatesThemselvesMissNothing() = runTest {
        val repository = CertificateRepository(FakeSettingsStore(), scope())
        repository.setClientAlias("phone")

        val check = check(repository, isAvailable = null)

        assertFalse(check.missing.value)
    }
}
