package com.patrickzedler.grocy.apps.android.play

import com.patrickzedler.grocy.core.assistant.AssistantException
import kotlin.test.Test
import kotlin.test.assertEquals

class GrocyAppFunctionsTest {

    @Test
    fun anUnknownNameIsAMissingElement() {
        assertEquals(
            AppFunctionError.NOT_FOUND,
            AssistantException.NotFound("product", "Butter").appFunctionError(),
        )
    }

    @Test
    fun whatTheUserHasToSayMorePreciselyIsAnInvalidArgument() {
        val errors = listOf(
            AssistantException.Ambiguous("product", "juice", listOf("Apple juice")),
            AssistantException.InvalidAmount(0.0),
            AssistantException.Rejected("Not enough in stock", Exception()),
        )

        assertEquals(
            List(errors.size) { AppFunctionError.INVALID_ARGUMENT },
            errors.map { it.appFunctionError() },
        )
    }

    @Test
    fun aMissingLoginNeedsTheUserInTheApp() {
        assertEquals(
            AppFunctionError.LOGIN_REQUIRED,
            AssistantException.NotLoggedIn().appFunctionError(),
        )
    }

    @Test
    fun anUnreachableServerIsUnavailable() {
        assertEquals(
            AppFunctionError.UNAVAILABLE,
            AssistantException.Offline(Exception()).appFunctionError(),
        )
    }
}
