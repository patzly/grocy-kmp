package com.patrickzedler.grocy.core.data.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * Whether the chosen client certificate is missing on this device, e.g. after the settings moved
 * to a new phone, where the certificate and the permission to use it must be chosen again, or
 * after it was removed from the device.
 *
 * @param isAvailable whether this app may use the key of an alias; null where the platform keeps
 *   client certificates itself (browsers), so nothing is ever missing.
 */
class ClientCertificateCheck(
    certificates: CertificateRepository,
    private val isAvailable: (suspend (alias: String) -> Boolean)?,
    scope: CoroutineScope,
) {
    private val checks = MutableStateFlow(0)

    /** False until checked, a warning must not flash at app start. */
    val missing: StateFlow<Boolean> = combine(
        certificates.settings.filterNotNull().map { it.clientAlias }.distinctUntilChanged(),
        checks,
    ) { alias, _ ->
        alias != null && isAvailable?.invoke(alias) == false
    }.stateIn(scope, SharingStarted.Eagerly, false)

    /** Checks again, e.g. when the app returns from choosing the certificate anew. */
    fun recheck() {
        checks.update { it + 1 }
    }
}
