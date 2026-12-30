// Tests of worker.js, run by privacy.yml: node --test privacy/worker/worker.test.mjs
import assert from 'node:assert/strict';
import { test } from 'node:test';
import worker, { POLICY_URL } from './worker.js';

function redirectOf(path) {
    const response = worker.fetch(new Request(`https://grocy.patrickzedler.com${path}`));
    assert.equal(response.status, 301);
    return response.headers.get('Location');
}

test('the English address leads to the English policy', () => {
    assert.equal(redirectOf('/privacy/'), POLICY_URL);
    assert.equal(redirectOf('/privacy'), POLICY_URL);
    assert.equal(redirectOf('/privacy/?x=1'), POLICY_URL);
});

test('the German address leads to the German policy', () => {
    assert.equal(redirectOf('/privacy/de/'), `${POLICY_URL}de/`);
    assert.equal(redirectOf('/privacy/de'), `${POLICY_URL}de/`);
});

test('any other path leads to the English policy', () => {
    assert.equal(redirectOf('/privacy/demo'), POLICY_URL);
});
