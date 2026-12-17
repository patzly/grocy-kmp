// Serves the privacy policy at grocy.patrickzedler.com/privacy/, whose other paths are the web
// app's Pages project: this worker's route passes /privacy* on to the Pages project of the policy,
// which keeps its pages under the same paths.
export const POLICY_ORIGIN = 'https://grocy-privacy.pages.dev';

export default {
    async fetch(request) {
        if (request.method !== 'GET' && request.method !== 'HEAD') {
            return new Response(null, { status: 405, headers: { Allow: 'GET, HEAD' } });
        }
        const url = new URL(request.url);
        // No headers of the visitor (cookies of the web app's host) reach the other project
        const response = await fetch(POLICY_ORIGIN + url.pathname + url.search, {
            method: request.method,
            redirect: 'manual',
        });
        const location = response.headers.get('Location');
        if (location === null || !location.startsWith(POLICY_ORIGIN)) return response;
        // Pages' redirects (/privacy to /privacy/) stay on the host the visitor asked
        const redirected = new Response(response.body, response);
        redirected.headers.set('Location', location.slice(POLICY_ORIGIN.length) || '/');
        return redirected;
    },
};
