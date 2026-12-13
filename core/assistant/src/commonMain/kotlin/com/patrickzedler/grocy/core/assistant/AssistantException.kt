package com.patrickzedler.grocy.core.assistant

/** Why an assistant's request could not be done, worded for the assistant, which tells the user. */
sealed class AssistantException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

    /** Nothing of the kind is called [name]. */
    class NotFound(val kind: String, val name: String) :
        AssistantException("No $kind called \"$name\" was found")

    /** Several of the kind match [name], the user has to say which one. */
    class Ambiguous(val kind: String, val name: String, val candidates: List<String>) :
        AssistantException(
            "Several ${kind}s match \"$name\": ${candidates.joinToString()}. " +
                "Ask which one is meant",
        )

    /** The amount is not a positive number. */
    class InvalidAmount(amount: Double) :
        AssistantException("The amount must be greater than 0, not $amount")

    /** The app is not logged in to a Grocy server. */
    class NotLoggedIn : AssistantException("The app is not logged in to a Grocy server")

    /** Stock bookings need the server, which cannot be reached now. */
    class Offline(cause: Throwable) :
        AssistantException("The Grocy server cannot be reached, try again when online", cause)

    /** The server refused it, e.g. consuming more than is in stock; [message] is Grocy's. */
    class Rejected(message: String, cause: Throwable) : AssistantException(message, cause)
}
