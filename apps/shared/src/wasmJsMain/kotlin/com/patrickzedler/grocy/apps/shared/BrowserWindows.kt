@file:OptIn(ExperimentalWasmJsInterop::class)

package com.patrickzedler.grocy.apps.shared

/**
 * Shows the page of the `grocy://` link a new tab of the app was opened with ([openInNewTab]);
 * the address then returns to the plain one, so a reload does not open it again.
 */
fun openLinkOfAddress(requests: WindowRequests) {
    takeLinkOfAddress(OPEN_PARAMETER)?.toString()?.let(requests::openDeepLink)
}

/** Opens the app in a new browser tab that shows the page of [link], see [openLinkOfAddress]. */
fun openInNewTab(link: String) {
    openAppInNewTab(OPEN_PARAMETER, link)
}

private const val OPEN_PARAMETER = "open"

@JsFun(
    """(parameter) => {
        const url = new URL(location.href);
        const link = url.searchParams.get(parameter);
        if (link === null) return null;
        url.searchParams.delete(parameter);
        history.replaceState(history.state, '', url);
        return link;
    }""",
)
private external fun takeLinkOfAddress(parameter: String): JsString?

@JsFun(
    """(parameter, link) => {
        const url = new URL(location.pathname, location.origin);
        url.searchParams.set(parameter, link);
        window.open(url, '_blank', 'noopener');
    }""",
)
private external fun openAppInNewTab(parameter: String, link: String)
