// The privacy policy moved to the developer's website, which makes its pages from privacy/en.md and
// privacy/de.md. Published apps and stores still link to grocy.patrickzedler.com/privacy/.
export const POLICY_URL = 'https://patrickzedler.com/grocy-kmp/privacy/';

export default {
    fetch(request) {
        const { pathname } = new URL(request.url);
        const isGerman = /^\/privacy\/de(\/|$)/.test(pathname);
        return Response.redirect(isGerman ? `${POLICY_URL}de/` : POLICY_URL, 301);
    },
};
