# Network details

API key placement and Home Assistant ingress. Moved from CLAUDE.md.

- API key placement (`sendApiKeyAsQueryParameter`, expect/actual): the `GROCY-API-KEY` header
  on Android, a query parameter of the same name in browsers. Grocy checks the key before its
  CORS middleware, so the preflight for a custom header fails with a 401 without CORS headers;
  with the query parameter GET requests need no preflight. Consequence in browsers: a wrong key
  looks like an unreachable server, because the 401 carries no CORS headers either.
- Home Assistant ingress (`ServerConnection.HomeAssistant`, Android only,
  `isHomeAssistantIngressSupported`): `WebSocketIngressSessionSource` authenticates on
  `/api/websocket` with the long-lived token, reads `ingress_url` of the add-on
  (`supervisor/ingress/info`, default slug `a0d7b954_grocy`) and creates a session
  (`supervisor/ingress/session`); the REST proxy does not allow these endpoints. Every user who may
  open the add-on's panel may use both commands; Home Assistant before 2026.11 does not know them
  (`unknown_command`) and gets `supervisor/api` with `/addons/<slug>/info` and `/ingress/session`,
  which only administrators may use since 2026.12. `unauthorized` is `HomeAssistantForbidden`, also
  for a wrong slug of a user without admin rights. Requests then go to
  `<HA URL><ingress path>/api/...` with the cookie `ingress_session` plus the Grocy API key.
  `HomeAssistantIngress` reuses a session for 10 minutes after its last use (the supervisor ends
  it after 15) and `GrocyApi` retries a 401 once with a fresh session. Slug and ingress path are
  validated, so a server answer can never redirect the API key to another host.
- Redirects (`RedirectGuard`): Ktor follows them with every header but `Authorization`, so a
  hop to another origin (scheme, host, port; also HTTP to HTTPS) of a request carrying secrets
  (`SecretsOrigin`, set by `GrocyApi`) throws `GrocyApiException.Redirected` with the server
  address to use instead (`serverUrlOf`), before anything is sent there. Redirects within the
  server are followed. 3xx answers Ktor does not follow (writes, HTTPS to HTTP) end the same.
  Browsers follow redirects in `fetch` themselves, so a request with the key in its query is
  sent with `redirect: "manual"` and stops with status 0, a `Redirected` without address. The
  login names the address, queued offline actions wait as for an unreachable server.
- Auth proxies (Authelia, Authentik, Cloudflare Access, Basic auth in front of Grocy, Android
  and the watch only, `areRequestHeadersSupported`): `ServerConnection.ApiKey.headers` go with
  every request `GrocyApi` sends, stored encrypted with the key, values kept out of `toString`,
  synced to the watch with the login. The manual login adds them one per item (name, secret
  value, "Add header"); `RequestHeaders.errorOf` refuses names that are no HTTP token, headers
  the app or Ktor set (`GROCY-API-KEY`, `Host`, `Content-Length`, ...), a name twice and values
  with line breaks or non-ASCII characters (OkHttp would throw). A login written into the address
  (`https://user:password@host`) is split off by `RequestHeaders.splitLogin` into an
  `Authorization: Basic` header, since neither OkHttp nor Ktor send it, and the address that is
  shown and opened in links never holds the password. They never reach another origin: a
  redirect there stops before it is sent (below); Ktor drops `Authorization` on redirects within
  the server too. Browsers get none: a custom header causes a preflight without it, which the
  proxy turns away, and they answer a proxy's login themselves.
- Login pages of auth proxies (Authelia, Authentik, Cloudflare Access with a login page; Android
  and the watch only, `isBrowserLoginSupported`): "Sign in with browser" in the manual login's
  proxy group opens `BrowserLoginDialog` (`core:ui`), a full-screen WebView on the Grocy address.
  The user logs in on the proxy's page; each page of the Grocy origin (`isSameOrigin`) hands the
  cookies `CookieManager` has for it to `LoginManualViewModel.onBrowserPage`, which checks them
  with `AuthRepository.passesProxy` (Grocy's system info, which needs no API key) and closes the
  browser once they get past the proxy. They are stored as `ServerConnection.ApiKey.proxyCookies`,
  sent as `Cookie` header after the other headers (a typed `Cookie` header is a duplicate),
  encrypted with the key and synced to the watch; they belong to the address they were made for.
  The WebView reaches the server like the app's requests: the proxy of the process (Tor, HTTP,
  SOCKS5 through `androidx.webkit` `ProxyController`, SOCKS5 so the proxy resolves names; a
  device whose WebView cannot override the proxy gets an explanation instead of the page), the
  certificates the user trusts for the host (`onReceivedSslError`, Android 10+, every other
  error cancels) and the client certificate of the key store. JavaScript is on for login pages;
  no bridge, files, content access, mixed content or other windows. It starts and ends without
  cookies and web storage, so nothing of the login stays outside the encrypted connection. The
  WebView survives a recreated activity (rotating, folding, a new window size) in
  `BrowserLoginHolder`, a ViewModel that lends it a `MutableContextWrapper` of each activity in
  turn, so a half typed login stays; it cleans up (cookies, storage, proxy override, the WebView)
  once the browser really closes. `ProxyLoginPrompt` saves whether its browser is open.
- An expired browser login: `GrocyApi` reports a redirect away from the server, a 401 or a page
  instead of Grocy's JSON (`NotGrocyServer` of a GET: proxies like oauth2-proxy or Authentik's
  outpost show their login page at the server's address) of a connection with `proxyCookies` to
  `ProxyLoginRequests`; a 403 does not count, Grocy answers missing permissions with it; `ProxyLoginPrompt` in `GrocyApp` asks
  over every screen to sign in again ("Not now" declines for that login until the next start)
  and `ProxyLoginRenewal.tryCookies` renews the current login with the new cookies
  (`AuthRepository.renewProxyLogin`, data and session kept). The watch has no browser; it gets the
  renewed cookies with the login from the phone.
- Browsers cannot use ingress at all (no CORS on ingress, session only as cookie, `Cookie` is a
  forbidden header); the web login explains the add-on's network port as alternative.

## Client and errors

- One `HttpClient` per process (`createGrocyHttpClient(proxy)`), OkHttp on Android, Js engine on
  Wasm, JSON with `ignoreUnknownKeys = true`. Every request of the app goes through it (Grocy,
  Home Assistant's WebSocket, product databases, GitHub), so the proxy below covers them all;
  only what Google Play Services download themselves (Play updates, ML Kit) and links opened in
  another app do not.

## Certificates (Android)

The watch only follows the trusted certificates and the key exchange, see `docs/features/wear.md`.

- `CertificateSettings` (`CertificateRepository`, DataStore key `certificate_settings`, read at
  app start): a client certificate's alias and the certificates the user trusted. Browsers decide
  themselves, the category and the login's item are hidden there (`areCertificatesSupported`).
  Not on the watch: Android's key store does not hand keys out, and it has no way to pick one.
- `GrocyTls` applies `TlsOptions` to OkHttp and reads the settings at every handshake; a change
  evicts pooled connections and TLS sessions. Nothing changes while the feature is unused: no
  alias means no client certificate is ever offered and nothing tells the user about any.
- Client certificates come from `KeyChain` (`KeyChainClientKeys`): the private key stays in
  Android's key store, the user chooses it in the system's dialog
  (`rememberClientCertificatePicker`), which grants the app its use. It is offered to whichever
  server asks during the handshake, only one per device.
- Self-signed servers: what the system trusts (also user CAs, `network_security_config.xml`)
  stays trusted. On top `PinningTrustManager` accepts exactly the certificates the user trusted,
  by SHA-256, `PinningHostnameVerifier` binds them to their host, which also allows certificates
  whose name does not match (IP addresses). Never a "trust all".
- The question only comes during a login (`AuthRepository.verify`, also switching sessions):
  `CertificateTrustGate` holds it while `CertificatePrompt` shows subject, issuer, expiry and
  fingerprint. Requests in the background never ask, so a network that intercepts TLS causes a
  failed request instead of a question. A renewed certificate: Settings, Certificates, "Check
  this server's certificate". `GrocyTlsTest` does real handshakes on the loopback device.
- Post-quantum key exchange (`CertificateSettings.postQuantum`, off by default): `PostQuantum`
  sets the property `jdk.tls.namedGroups`, which Conscrypt reads at every connection, so it
  counts without a restart. X25519MLKEM768 comes first, the classical groups stay offered; a
  server that accepts nothing else is the reason for the setting. Conscrypt knows it from Android
  17 on, older versions ignore the property. So `postQuantumSupport()` never asks for the Android
  version but reads the ClientHello the device would send: the switch is only enabled where it
  changes something, and shown as on where the device offers the group by itself. Off leaves the
  choice to the device. `PostQuantumTest` runs against Conscrypt's own desktop build.

## Local network (Android 17)

- Apps targeting Android 17 (SDK 37) reach the local network only with the runtime permission
  `ACCESS_LOCAL_NETWORK` (group "Nearby devices"); without it TCP connections there time out.
  Self-hosted servers often live there, so the phone and watch apps declare it and ask for it
  when a request goes there, not at first start.
- `LocalNetworkGate` (core:network) holds such a request until the user answered; a Ktor plugin
  (`localNetworkPlugin`) waits in `onRequest`, before the timeouts start. Whether a request goes
  into the local network (`LocalDestination`, Android): its first hop, the server without a
  proxy, else the proxy the `ProxyRouting` selector chooses; behind a proxy the server's name is
  never resolved, so Tor still gets every name. A name is resolved through the system (DNS to the
  network's own server needs no permission); local are private IPv4 ranges, link-local,
  multicast, IPv6 unique local addresses and `.local` names (`isLocalNetworkAddress`), not
  loopback and not the carrier-grade NAT range of VPNs like Tailscale.
- The gate never blocks: the system decides. A wrong guess costs a question, never a working
  connection. It asks once per process and only while a screen is started (`setCanAsk`, stop,
  not pause, since Android's question pauses the activity); requests without one (notifications
  at night) go on at once. `LocalNetworkPrompt` (apps:shared) explains first why, then asks
  Android, or leads to the app's settings once Android no longer asks (`LocalNetworkPermission`,
  whether it asked is kept in the shared preferences `local_network`, excluded from backups).
  The watch asks Android directly (`WearLocalNetworkPrompt`). Browsers ask themselves; the web
  app has no gate.

## Loading timeout

- The user's "Loading timeout in seconds" (`NetworkSettings.loadingTimeoutSeconds`, 5 to 600,
  30 by default as the fixed value before; `network_loading_timeout`, `grocy.loadingTimeout`,
  the only network setting of the web app) is read per request
  (`NetworkSettingsRepository.loadingTimeoutMillis`, the `RequestTimeouts` plugin), so a change
  applies at once without a restart. It is the request timeout; the connect timeout is 15 s or
  the loading timeout if shorter. Tor keeps at least its longer timeouts.

## Proxy and Tor (Android)

- `NetworkSettingsRepository.proxy()` gives the `NetworkProxy` of the process: the settings it
  started with, read once (`ProxyRouting`, OkHttp's `ProxySelector` and an interceptor). A
  change needs a restart on purpose: OkHttp keeps connections in its pool, also those in use
  during a change, and one opened before it would carry later requests past the new proxy.
  Requests at app start wait for the stored settings, so none leaves before they are known.
- Tor: Orbot's SOCKS port `127.0.0.1:9050`. OkHttp hands SOCKS proxies the unresolved name, so
  Tor resolves it (also `.onion`) and no DNS query leaves the device; its HTTP tunnel port would
  not do, it only knows CONNECT, which plain `http://` onion services do not use. Connect and
  request timeouts are longer under Tor (`TOR_*_TIMEOUT_MILLIS`). The app asks Orbot to start
  (`requestTorStart`, Orbot's `START` broadcast, `<queries>` for its package) at every start;
  Orbot does if the user allows background starts there.
- The user's proxy (`NetworkSettings.proxyType`, HTTP by default, stored as
  `network_proxy_type`): HTTP is `Proxy.Type.HTTP` with the unresolved host; HTTPS goes through
  CONNECT, so the proxy sees only the server's name, plain HTTP servers it sees completely.
  SOCKS5 (`NetworkProxy.Socks`) is `Proxy.Type.SOCKS` with the unresolved host like Tor, so the
  proxy resolves the server's name. Switching the type replaces the other type's usual port
  (8080, 1080) if it is still typed.
- Fail closed: OkHttp only tries the proxies the selector returns, never a direct connection,
  so Tor without a running Orbot fails as unreachable. A proxy that is on without a valid
  host blocks every request (`NetworkProxy.Blocked`, `ProxyBlockedException`) before anything
  connects. Without either, the system's proxy applies as before.
- `ProxyRoutingTest` runs real sockets on the loopback device: a fake HTTP proxy, fake SOCKS5
  servers (Tor and the user's) that check they get the name, a closed Tor port and a blocked proxy that must not reach
  a direct server.
- `GrocyApi` methods take the `ServerConnection` per call. `ServerConnection.serverUrl` is the
  base URL without `/api` and without trailing slash; build it with `ServerUrl.normalize`, which
  only accepts http(s) URLs with a real host and no whitespace.
- Error handling: transport errors -> `Unreachable` (catches `Throwable`, Wasm fetch failures
  arrive as `Error`), 401 -> `Unauthorized`, other non-2xx -> `HttpError`, parse failures ->
  `NotGrocyServer`; Home Assistant: `HomeAssistantTokenRejected`,
  `HomeAssistantForbidden`, `AddonNotFound`, `NotHomeAssistant`.
- DTOs are `internal` in `core.network.dto` with a `toModel()` mapping into `core:model`.
- Android allows cleartext HTTP and user CAs on purpose (self-hosted servers), see
  `network_security_config.xml`.

## Grocy versions

`GrocyVersions` (core:model) names what the app needs: Grocy 4.4.2 at least, the oldest version
`GrocyServerTest` passes on (`docs/testing.md`; 4.4 added `default_purchase_price_type`, without
which no product can be saved, 4.4.2 exposes `permission_hierarchy`, which the users'
permissions need). The login stops older servers with `GrocyApiException.UnsupportedVersion` and names the version to
update to. Whoever logged in before a raised minimum stays logged in: the start screen and the
server settings say that the version is not supported (`ServerState.outdatedGrocyVersion`).
Raise it only for a reason, it locks people out; a field a newer Grocy added is better read
optionally. Features Grocy
added later are offered from their version on (`isAtLeast`), e.g. "Copy" of products only from
4.7.1, whose API copies them; a version not downloaded yet counts as new enough. A major version
after `NEWEST_KNOWN_MAJOR` logs in, the server settings note that it is newer than the app
knows. Fields of newer versions are read optionally, like the ingredients' round up.
