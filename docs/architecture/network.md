# Network

## Client and errors

- One `HttpClient` per process (`createGrocyHttpClient`): OkHttp on Android, the Js engine on the
  web, JSON with `ignoreUnknownKeys`. Every request of the app goes through it (Grocy, Home
  Assistant, product databases, GitHub, recipe sites), so proxy and Tor cover them all.
- `ServerConnection.serverUrl` has no `/api` and no trailing slash; `ServerUrl.normalize` accepts
  only http(s) addresses with a real host.
- Errors: transport failures are `Unreachable` (Wasm's fetch failures arrive as `Error`), 401
  `Unauthorized`, other non-2xx `HttpError`, unparsable answers `NotGrocyServer`; Home Assistant has
  its own (`HomeAssistantTokenRejected`, `HomeAssistantForbidden`, `AddonNotFound`, ...).
- Android allows cleartext HTTP and user CAs on purpose, for self-hosted servers
  (`network_security_config.xml`).

## API key

Sent as `GROCY-API-KEY` header on Android, as a query parameter of the same name in browsers.
Grocy checks the key before its CORS middleware, so the preflight of a custom header fails without
CORS headers; with the parameter GET requests need no preflight. In browsers a wrong key
therefore looks like an unreachable server.

## Redirects

Requests carrying secrets never follow a redirect to another origin (scheme, host or port, also
HTTP to HTTPS): `RedirectGuard` throws `Redirected` with the address to use before anything is
sent there. Redirects within the server are followed. Browsers follow redirects themselves, so
requests with the key in the query use `redirect: "manual"`.

## Grocy versions

`GrocyVersions` names the minimum, Grocy 4.4.2, the oldest version `GrocyServerTest` passes on.
The login refuses older servers and names the version to update to; logins from before a raised
minimum stay and get a notice. Raise it only for a reason, it locks people out; read new fields
optionally instead. Features of newer versions work from their version on (`isAtLeast`); an
unknown version counts as new enough. Their menu items stay on older servers and answer with a
snackbar naming the version to update to (`action_needs_grocy`), so nothing is missing without a
reason. Settings of a newer version are hidden instead. A major version above
`NEWEST_KNOWN_MAJOR` logs in with a note.

## Home Assistant ingress (Android)

- `WebSocketIngressSessionSource` authenticates on `/api/websocket` with the long-lived token,
  reads the add-on's `ingress_url` (`supervisor/ingress/info`, default slug `a0d7b954_grocy`) and
  creates a session; the REST proxy does not allow these. Home Assistant before 2026.11 gets the
  older supervisor API, which only administrators may use since 2026.12.
- Requests then go to `<HA URL><ingress path>/api/...` with the `ingress_session` cookie and the
  Grocy API key. A session is reused for 10 minutes (the supervisor ends it after 15); a 401 is
  retried once with a new one. Slug and ingress path are validated, so an answer can never send
  the key to another host.
- Browsers cannot use ingress (no CORS, the session only as a cookie); the web login explains the
  add-on's network port instead.

## Auth proxies (Android and the watch)

- Headers (`ServerConnection.ApiKey.headers`) go with every request, stored encrypted with the
  key, values out of `toString`, synced to the watch. `RequestHeaders.errorOf` refuses invalid
  names, headers the app sets itself, duplicates and values OkHttp would throw on. A login in the
  address (`https://user:password@host`) becomes an `Authorization: Basic` header, and the shown
  address never holds the password. Browsers get no headers: the preflight would be turned away.
- "Sign in with browser" (`BrowserLoginDialog`) opens the proxy's login page in a WebView. The
  cookies of each Grocy page are checked against Grocy's system info; once they pass, they are
  stored encrypted as `proxyCookies` and sent as `Cookie`. The WebView goes through the app's
  proxy and trusted certificates, has JavaScript but no bridge, files or other windows, and starts
  and ends without cookies or storage. It survives a recreated activity (`BrowserLoginHolder`).
- An expired browser login (a redirect away, a 401, or a page instead of Grocy's JSON; not a 403,
  which means missing permissions) asks to sign in again over every screen and renews the cookies
  without losing data.

## Certificates (Android)

- `CertificateSettings`: a client certificate's alias and the certificates the user trusted.
  Nothing changes while unused: no alias means no client certificate is ever offered.
- Client certificates come from `KeyChain`; the key stays in Android's key store. Not possible on
  the watch or in browsers.
- Self-signed servers: what the system trusts stays trusted; on top exactly the certificates the
  user trusted, by SHA-256 and bound to their host (also IP addresses). Never a "trust all".
- The question only comes during a login (subject, issuer, expiry, fingerprint); background
  requests never ask, so a network intercepting TLS fails instead. `GrocyTlsTest` does real
  handshakes on loopback.
- Post-quantum key exchange (off by default): sets `jdk.tls.namedGroups` with X25519MLKEM768
  first, the classical groups still offered, read by Conscrypt at every connection. The switch
  reads the ClientHello the device would send, so it is only enabled where it changes something
  (Conscrypt knows the group from Android 17 on).
- A change of these settings replaces the `SSLContext` behind OkHttp's socket factory and
  empties the pool: a resumed session would skip a new client certificate. Conscrypt refuses to
  invalidate its cached sessions one by one (`UnsupportedOperationException`), so the cache goes
  with the old context.

## Local network (Android 17)

- Apps targeting SDK 37 reach the local network only with `ACCESS_LOCAL_NETWORK`. The phone and
  watch apps ask for it when a request goes there, never at first start.
- `LocalNetworkGate` holds such a request until the user answered, before the timeouts start.
  Local means the first hop (the server, or the proxy) is a private, link-local or unique local
  address or a `.local` name; not loopback and not the carrier-grade NAT range of VPNs. Behind a
  proxy the server's name is never resolved.
- It never blocks: a wrong guess costs a question, never a connection. It asks once per process
  and only while a screen is started; requests without one go on at once.

## Timeout

"Loading timeout in seconds" (5 to 600, default 30) is read per request, so a change applies at
once. The connect timeout is 15 s or the loading timeout if shorter; Tor keeps its longer ones.

## Proxy and Tor (Android)

- The process keeps the proxy settings it started with: OkHttp pools connections, and one opened
  before a change would carry later requests past the new proxy. A change needs a restart.
- Tor: Orbot's SOCKS port `127.0.0.1:9050` with the unresolved name, so Tor resolves it (also
  `.onion`) and no DNS query leaves the device. The app asks Orbot to start at every start.
- The user's proxy: HTTP (CONNECT for HTTPS, so the proxy only sees the name) or SOCKS5 with the
  unresolved name.
- Fail closed: only the selector's proxies are tried, never a direct connection. Tor without
  Orbot is unreachable; a proxy turned on without a valid host blocks every request.
  `ProxyRoutingTest` checks this with real sockets.
