// Tests of worker.js, run by privacy.yml: node --test privacy/worker/worker.test.mjs
import assert from 'node:assert/strict';
import { afterEach, test } from 'node:test';
import worker, { POLICY_ORIGIN } from './worker.js';

const realFetch = globalThis.fetch;
afterEach(() => { globalThis.fetch = realFetch; });

function serve(respond) {
    const requests = [];
    globalThis.fetch = async (url, init) => {
        requests.push({ url, init });
        return respond(url);
    };
    return requests;
}

test('a page of the policy comes from its Pages project under the same path', async () => {
    const requests = serve(() => new Response('<h1>Datenschutz</h1>', { status: 200 }));

    const response = await worker.fetch(
        new Request('https://grocy.patrickzedler.com/privacy/de/?x=1'),
    );

    assert.equal(requests[0].url, `${POLICY_ORIGIN}/privacy/de/?x=1`);
    assert.equal(await response.text(), '<h1>Datenschutz</h1>');
});

test('the visitor\'s headers stay on the web app\'s host', async () => {
    const requests = serve(() => new Response('', { status: 200 }));

    await worker.fetch(new Request('https://grocy.patrickzedler.com/privacy/', {
        headers: { Cookie: 'secret=1' },
    }));

    assert.equal(requests[0].init.headers, undefined);
});

test('a redirect of Pages stays on the host the visitor asked', async () => {
    serve(() => new Response(null, {
        status: 308, headers: { Location: `${POLICY_ORIGIN}/privacy/` },
    }));

    const response = await worker.fetch(new Request('https://grocy.patrickzedler.com/privacy'));

    assert.equal(response.status, 308);
    assert.equal(response.headers.get('Location'), '/privacy/');
});

test('a relative redirect passes unchanged', async () => {
    serve(() => new Response(null, { status: 308, headers: { Location: '/privacy/de/' } }));

    const response = await worker.fetch(new Request('https://grocy.patrickzedler.com/privacy/de'));

    assert.equal(response.headers.get('Location'), '/privacy/de/');
});

test('only reading requests are passed on', async () => {
    const requests = serve(() => new Response('', { status: 200 }));

    const response = await worker.fetch(
        new Request('https://grocy.patrickzedler.com/privacy/', { method: 'POST', body: 'x' }),
    );

    assert.equal(response.status, 405);
    assert.equal(requests.length, 0);
});
