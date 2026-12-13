# Status

## Chat (client)

Mixins in `mixin/client/chatreport/`, helpers in `client/chat/`. All nodes build; every target checked
with javap on each node's game jar (NeoForge: patched jars); remapped Fabric jars checked for
intermediary names. Dedicated servers start with the client mixins skipped. Untested in a client.

| Flag | Nodes | How |
|------|-------|-----|
| no_chat_signing | all | 1.19.3+: `ClientPacketListener.setKeyPair` cancelled (no chat session, no ServerboundChatSessionUpdatePacket) and `sendChat`/`sendCommand` skip signing at send time. 1.19.2: `LocalPlayer.signMessage`/`signCommandArguments` return the unsigned placeholders. |
| no_profile_key | all | 1.19.3+: `AccountProfileKeyPairManager.prepareKeyPair` returns no key (no /player/certificates request), no refresh. 1.19.2: `ProfileKeyPairManager` never reads/fetches the key and hands out no public key/signer (nothing sent in the login hello). |
| hide_trust_indicators | all | `GuiMessage.tag()` / `GuiMessage.Line.tag()` return null for the "Not Secure"/"Modified" tags at draw time (also for history). System/filtered tags stay. |
| hide_secure_chat_toast | all | `ToastComponent`/`ToastManager.addToast` drops the `UNSECURE_SERVER_WARNING` system toast. |
| hide_report_button | all | <26: Social Interactions `PlayerEntry` report button hidden + inactive; pause-menu "Player Reporting" relabelled "Social Interactions" (it only opens that screen). 26.4: `PlayerOptionsScreen` laid out without its Report button. |

Gaps and notes:
- Runtime toggles: indicators and toast act immediately; report buttons on the next screen open;
  no_chat_signing turned on mid-session stops signing, but a chat session already sent stays until
  reconnect (a secure-chat server then rejects the unsigned message). Turned off mid-session, signing
  resumes on the next connection.
- no_profile_key on 1.19.2: the key fetch starts while the client boots, so turning the flag off
  only brings the key back after a restart.
- No on-demand/prompt signing modes (No-Chat-Reports style); servers enforcing secure chat refuse
  unsigned chat with their usual message.
- 1.19.2 chat preview (sends typed text to the server) is not touched.
- hide_trust_indicators, 1.21.11/26.4: line wrapping still reserves the few pixels of the hidden
  "Modified" icon (`GuiMessage.splitLines` reads the field); cosmetic only.

## Chat (server)

Mod servers: `mixin/server/*` + `server/ServerChat.kt`, `server/StatusAdvertiser.kt`. Paper:
`paper/.../chat/*`. Every flag is read at the moment it acts (live toggle).

| Flag | Mod servers (all 8 nodes) | Paper (1.19.1+) |
|------|---------------------------|-----------------|
| server_strip_signatures | `ServerGamePacketListenerImpl.sendPlayerChatMessage` (1.19.3+) / `ServerPlayer.sendChatMessage` + `sendChatHeader` (1.19.1-1.19.2) send a decorated system message instead; cancelling before vanilla's send also skips the pending-ack tracking | PacketEvents: player chat re-sent as system chat, 1.19.1-1.19.2 headers dropped; while secure profiles are not enforced the client's chat session (1.19.3+) / login key (1.19.1-1.19.2) is dropped so Paper never signs or tracks relayed chat |
| server_no_secure_profile | `DedicatedServer.enforceSecureProfile()` returns false | reflection flips `DedicatedServerProperties.enforceSecureProfile` (re-applied every second, restored on disable); Spigot-named Paper (<1.20.5) resolved through Paper's bundled `META-INF/mappings/reobf.tiny` |
| server_advertise_no_reports | `ServerStatus.CODEC` wrapped at class init (1.19.4+) / Gson `ServerStatus.Serializer` (1.19.2): adds `preventsChatReports: true`, forces `enforcesSecureChat: false` | PacketEvents: status response JSON edited the same way |
| lan_strip_signatures (new, client) | same hooks as server_strip_signatures, for the integrated server (singleplayer opened to LAN) | - |

Paper uses PacketEvents 2.15.0 as a soft-depended plugin (`softdepend: [packetevents]`), not
shaded: PacketEvents is GPL-3.0 and this jar is All-Rights-Reserved, and a separate plugin lets
admins update it for new Minecraft releases without a new NoAntiFeatures jar. Without it,
server_no_secure_profile still works and a warning names the two packet flags. `:paper:runServer`
downloads it.

Verified (dedicated servers, port 25602/25612, status ping script + minecraft-protocol bots):
- Status: flags off -> `enforcesSecureChat: true`, no `preventsChatReports`; defaults -> `false` /
  `true`, on 26.4-fabric/neoforge, 1.21.11-fabric/neoforge, 1.21.1-fabric/neoforge, 1.20.1-fabric,
  1.19.2-fabric, Paper 26.4 and Paper 1.20.4. server_no_secure_profile alone -> `enforcesSecureChat`
  false on 26.4-fabric, Paper 26.4, Paper 1.20.4 (Spigot-mapped path).
- Chat: second bot receives `system_chat` (decorated `chat.type.text`) with strip on and
  `player_chat` with it off, on 1.21.11-fabric/neoforge, 1.21.1-fabric/neoforge, 1.20.1-fabric,
  1.19.2-fabric, Paper 1.20.4, and Paper 26.4 (1.21.11 bot through a temporary ViaBackwards).
  No bot speaks 26.4 for the mod nodes: the handler was confirmed applied to
  `ServerGamePacketListenerImpl` on 26.4-fabric/neoforge by force-loading the class.

Untested / gaps:
- Chat stripping on 26.4 mod servers not exercised end to end; Paper 1.19.1-1.19.2 login-key
  drop and header drop untested; signed clients (online mode) untested: bots are offline/unsigned.
- lan_strip_signatures: compiles, untested in a client.
- Paper: final-field write needs `setAccessible`; a future JDK that forbids final-field mutation
  (JEP 500) would turn server_no_secure_profile into a logged warning.
- Paper with enforce-secure-profile on and server_no_secure_profile off: chat is still converted,
  but Paper keeps tracking the signed messages the client never acknowledges (kick after 4096).
- Config: unquoted `ON`/`OFF` (YAML 1.1 booleans) now load through `config/ToggleSerializer` and are
  written back quoted (YamlConfigFileTest; 1.19.2-fabric server smoke with `OFF`/`off`).
- 1.19.2: `OutgoingPlayerChatMessage.Tracked`/`NotTracked` have one accessor each (a two-target
  accessor left NotTracked's `message` mapped to Tracked's intermediary name).

## User API

Code: `src/main/kotlin/.../userapi/` (AuthServer, UserApiServices, WrappedUserApiService,
FriendsServices) + `mixin/client/UserApiMinecraftMixin`. All decisions are taken per call (runtime toggles).

| Flag | What | Nodes |
|---|---|---|
| ignore_chat_restrictions | adds CHAT/SERVERS/REALMS_ALLOWED, drops CHAT_FRIENDS_ONLY (26.2+) | all 8 |
| bypass_global_ban | empties bannedScopes (multiplayerBan()==null) + isNameBanned()=false (1.20.2+) | all 8 |
| disable_profanity_filter | drops PROFANITY_FILTER_ENABLED | all 8 |
| elyby_stub_services | third-party auth only: attributes/certificates/blocklist/telemetry/reports answered locally; 26.2+ FriendsService stub | all 8 |
| disable_telemetry | TelemetryMixin targets checked (below); wrapper also returns TelemetrySession.DISABLED | all 8 |

- Hooks: `Minecraft.createUserApiService` HEAD (skip remote on Ely.by) + RETURN (wrap);
  `Minecraft.userProperties()` RETURN (filter, 1.20.2+; on 1.19.2/1.20.1 the wrapper's `properties()`
  filters since Minecraft reads it on every call); `isNameBanned` HEAD; 26.2+ `createFriendsService`
  call in `Minecraft.<init>` (@ModifyExpressionValue).
- Detection (`AuthServer.kind` MOJANG/ELYBY/OTHER, logged once): `authlibinjector.*`/`Loki.*` system
  properties (incl. decoded `authlibinjector.yggdrasil.prefetched`), non-Mojang `minecraft.api.*.host`
  properties (Loki sets these), `-javaagent:` jars named authlib-injector/loki (agent arg), agent classes
  on the system class path. ELYBY when a hint contains ely.by or a host from the `elyby:` config URLs.
  Mojang accounts: everything delegated (vanilla) except the three restriction flags.
- Ely.by: no request is sent to these endpoints (Ely.by routes.php has none); OTHER servers are tried
  and failures fall back quietly (OFFLINE_PROPERTIES / null key pair).
- NeoForge 1.21.x builds the UserApiService before mods are constructed (Fabric and NeoForge 26.4 don't);
  until the config is loaded, stubbing is assumed on Ely.by only.
- **elyby plug-in point (26.2+)**: set `FriendsServices.elyby = <Ely.by FriendsService>` at client
  startup. When `FriendsServices.elyFriendsActive()` (flag + Ely.by account + linked) it is used for every call (else stub on third-party auth,
  else Mojang's), and `UserApiServices.filter` adds FRIENDS_ENABLED + ACCEPT_FRIEND_INVITES so the
  Friends UI shows. Don't add a second mixin on `createFriendsService`.
- Verified: `./gradlew build` all nodes; javap of every target on all Fabric merged jars and NeoForge
  artifacts (Loom remapped every mixin target to intermediary on <26.1: createUserApiService
  method_31382, userProperties method_55607, isNameBanned method_53518; TelemetryMixin 1.19.2
  sendWorldLoadEvent/onDisconnect method_38730/method_38725, 1.20.1+ createEventSender method_47707);
  harness run of the Kotlin logic against real authlib 13 (26.4 classes) and 3.11 (1.19.2 classes)
  for MOJANG/ELYBY/OTHER detection, filters, runtime toggles, stubs, friends switching; dedicated
  server smoke runs (client mixins are skipped there).
- Untested in a client (compiles, targets verified): all of the above in game.
- Gaps: 1.19.2 logs "Failed to retrieve profile key pair" when no key pair is returned (vanilla does
  the same on Ely.by; ProfileKeyPairManager is no_profile_key's). 26.x signaling
  and presence are only stubbed through FriendsService.

## Ely.by

Code: `common/.../elyby/` (ElyAccount, ElySite/SiteSession, ElyFriends, ElyUsers, ElyProfiles,
AccountsApi, ElyHttp, TokenStores), `client/ElyAccountScreen` + `mixin/client/ScreenInvoker`,
`elyby/client/ElyFriendsService` (26.2+), `paper/ElyByCommand`. Live tests: `NAF_LIVE=1 ./gradlew :common:test`.

- Account: `link()` POSTs account.ely.by `/api/authentication/login` (login, password, totp,
  rememberMe=1); `errors.totp == error.totp_required` -> TotpRequired; other error codes -> readable
  Failure messages. Only `refresh_token` is stored; JWTs come from `/api/authentication/refresh-token`
  (cached until a minute before `expires_in`). `error.refresh_token_not_exist` = session revoked on
  account.ely.by -> unlinked locally. `unlink()` clears the store and revokes the session
  (`/api/authentication/logout` with the JWT) on a background thread. `elyby.username` in the config
  records the linked login (informational).
- Site session (`ElyAccount.site()`): GET `{site}/authorization/login` (sets PHPSESSID, 302 to
  `account.ely.by/oauth2/v1/ely?scope=account_info,account_email&state=..&redirect_uri=..`); client_id
  from the path, scope commas -> spaces (what the accounts frontend does; the API rejects the comma form
  with invalid_scope); POST `{accounts}/api/oauth2/v1/complete?<query>` with `Authorization: Bearer <JWT>`
  (retried with `accept=1` on accept_required); follow `redirectUri` (`/authorization/oauth?code&state`)
  in the cookie jar; identity from `alight.service.currentUser` on the home page (id 0 = guest).
  Cached; re-established on 401/403, redirect to /authorization/login or `{"error":"error_login"}`;
  failed logins retried at most once a minute. CSRF: none: app.js's jQuery client posts plain
  form data with cookies (`X-Requested-With: XMLHttpRequest` is sent for `/api/*` only; pages answer
  XHRs with a JSON fragment instead of HTML).
- Friends: GET `/api/legacy/users/<id>/friends?limit=100&offset=N` (paged; statuses online/offline,
  wait = OUTGOING, wait-accept = INCOMING; pending only visible to the owner, so the linked account's
  own list goes through its session). Changes: POST `/api/legacy/friends/{add,confirm,delete}` with
  `userId=<id>` (field and URLs from the friends page's `alight.service.friendsActions` + app.js
  friendCtrl); success = `"error":"success"`. `add` confirms when they already asked.
  `ElyFriends.mine()` (added, throws instead of returning empty) is the own list for the Friends UI.
- Nickname -> site id: no JSON lookup exists (`/api/legacy/users/<nick>` has no route, `ely.by/<nick>`
  only works for custom addresses): `/api/legacy/search?term=<nick>` (>= 3 chars, 5 hits) gives the
  profile href; `/u<id>` or the profile page's `wallId = <id>`. Gap: an exact nickname that ranks below 5
  prefix matches isn't found. Ids seen in friend lists are cached.
- Nickname <-> Minecraft UUID: authserver `POST /api/profiles/minecraft` (batches of 100),
  `GET /session/profile/<uuid>` (`ElyProfiles`).
- Token store: clients use the OS keyring via `com.microsoft:credential-secure-storage` 1.0.0
  (libsecret / Windows Credential Manager / macOS Keychain; shaded + relocated to
  `...libs.credentialstorage`, uses the JNA Minecraft ships), falling back to
  `config/noantifeatures-elyby.token` (0600, atomic write); dedicated servers use the file; Paper uses
  `plugins/NoAntiFeatures/noantifeatures-elyby.token`. Set in `NoAntiFeatures.init` / Paper `onEnable`.
- Client UI (all 8 nodes): Cloth config screen gets an "Ely.by account..." button top-left
  (`ConfigBuilder.setAfterInitConsumer` + `ScreenInvoker` accessor); `ElyAccountScreen` has username,
  masked password (`setFormatter`, `addFormatter` on >=1.21.11), 2FA code, Link/Unlink/Done; login runs
  on a daemon thread, result applied via `Minecraft.execute`; the password box is cleared on every attempt.
- Paper: `/noantifeatures elyby link <user> <password> [totp] | unlink | status`; link/unlink refuse
  non-console senders; login runs async. (Registers the `noantifeatures` command in plugin.yml.)
- elyby_friends (26.2+, 26.4 nodes): `ElyFriendsService` is set as `FriendsServices.elyby` in
  `NoAntiFeatures.init` (client only); SwitchingFriendsService uses it per call while the flag
  is active. getFriendData: own site list -> UUIDs -> FriendData (site users without a Minecraft profile
  are skipped); not linked -> UNAUTHORIZED, network -> CONNECTION_ISSUE. add/accept/decline/revoke/remove
  map to ElyFriends add/remove by nickname (from the last list or the authserver). Presence: friends'
  site online flag (ONLINE/OFFLINE); our own presence isn't published (Ely.by has no presence API).
  updateFriendSettings is local only. Poll intervals 1 minute.
- Verified: `./gradlew build` all nodes; live tests against ely.by without an account (bogus login ->
  error.login_not_exist, bogus refresh token, /complete without JWT -> 401, /authorization/login redirect
  chain, public friends paging of ErickSkrauch (57), nickname -> id incl. custom address, authserver
  name <-> UUID, file store 0600); the relocated keyring library loads libsecret through Mojang's JNA
  5.19.1 on this machine (store created; nothing written to the keyring); dedicated server smoke runs
  (26.4-fabric, 26.4-neoforge, 1.19.2-fabric) and a Paper 26.4 run where the console `status` and a
  bogus `link` answered correctly (the console input isn't written to latest.log);
  ScreenInvoker remapped to `method_37063` on Fabric <26.1; javap of the 1.19.2/1.20.1 render overrides.
- Untested: anything needing a real account (login success, OAuth complete, site session, friend
  add/confirm/delete, 2FA) is written from the PHP source and app.js; the screen, the Cloth button and
  the Friends List are untested in a client (compile only).
- FriendsServices uses the Ely.by service only while elyby_friends is active AND the game account is
  Ely.by (`AuthServer.isElyBy`) AND a site account is linked: friend ids are Ely.by profiles (wrong on
  Mojang accounts), and unlinked the service could only answer UNAUTHORIZED. Otherwise stub/Mojang as
  before. `ElyAccount.isLinked` is cached (reset on link/unlink/store change), so the per-call check
  doesn't hit the keyring.

## Realms

Advertising skin: common/.../advert/ (AdvertCodec, AdvertPayload, SkinLayout; JUnit tests in common).
Classic 64x64 skin, data in the body/arms/legs base layer (3 bits per pixel, 8 colors), two
interleaved Reed-Solomon blocks (ZXing, 64 EC bytes each), payload magic + CRC32, fixed marker in the
unused top-left 8x8. ely.by stores uploads byte for byte (`/storage/skins/<md5>.png`).

- elyby_advertise (Paper, Fabric/NeoForge dedicated servers, all nodes): AdvertPublisher checks every
  10 min (first after 20 s): uploads `POST /api/legacy/skins` (multipart `file`) through ElySite,
  deletes the previous one (`DELETE /api/legacy/skins/<id>`), deletes on flag off / empty address,
  re-uploads when address/port/name/motd/version/owner change or the skin is gone. Config:
  `elyby.advertise.{address,port,name,motd}`. State: `config/noantifeatures-advert.json`,
  `plugins/NoAntiFeatures/advert.json`.
- elyby_realms (client, all nodes): RealmsClientMixin hooks `RealmsClient.execute` (26.4:
  `execute(Request, boolean)`). Ely.by sessions (`AuthServer.isThirdParty`, or non-MSA
  user type <1.21.11) get local answers and never reach Mojang; Mojang sessions keep real Realms with
  adverts appended to `worlds`. RealmsAvailabilityMixin (1.21.1+) returns SUCCESS for Ely.by sessions.
  RealmsMainScreenMixin: Play on an advert joins through ConnectScreen. Discovery: ElyFriends.of(own
  name) + own name -> public `GET /api/legacy/skins?uploader=<nick>&sort=time` -> decode (cache by
  md5, `config/noantifeatures-realms-cache.txt`), refreshed at most every 5 min on a daemon thread.
- Invite code = server address (client 26.x: the Realms header's "Enter Invite Code"; vanilla has no
  code screen before 26.x): `RealmsClient.redeemInviteCode` (`.../invite/codes/use/<code>`) goes through
  the same execute hook; codes that look like addresses (`JoinedServers.isAddress`: dot, colon,
  `localhost` or `[v6]`) are handled locally on Ely.by and Mojang sessions, real codes still go to
  Mojang. The address is resolved with vanilla's `ServerNameResolver` (SRV) and status-pinged
  (`realms/StatusPing`, raw JSON; MCPing was rejected because it drops unknown status fields); success
  stores it in `realms.joined` (address + last name) and the Realms list pings every joined server on
  each refresh (4 s budget, parallel): name/motd/owner from the server's `noantifeatures.realm` block,
  else name = the address and motd = the server MOTD; online players (status sample) fill
  `activities/liveplayerlist` (player heads); unreachable = CLOSED under the last known name; protocol
  mismatch = UNVERIFIABLE with the server version after the motd. Play joins via ConnectScreen; Leave
  removes it from the config. Failure: vanilla's "The code you entered is invalid."
- server_realm_info (servers, all nodes + Paper with PacketEvents): status response gains
  `"noantifeatures":{"version":1,"realm":{name,motd,owner}}` from `elyby.advertise.{name,motd,owner}`
  (owner falls back to the Ely.by nickname the advert publisher resolved). Mod servers: same codec
  wrapper / 1.19.2 Gson serializer as server_advertise_no_reports; Paper: same PacketEvents status edit.
- Verified: unit tests (address detection, redeem URL, status parsing with/without the block, live
  player list); `LivePingTest` (`NAF_PING=host:port`) ran JoinedServers.join/refresh/leave against a
  1.19.2-fabric server (name/motd/owner from the block, COMPATIBLE, a bot's UUID in `online`);
  status JSON checked on 26.4-fabric and Paper 26.4. Untested in a client: the code screen, the list,
  player heads, Play and Leave.
- Gaps: the site's skin edit form (name/tags of the uploaded skin) is unknown without an account, so
  adverts keep the default name; upload/delete untested against a real account. The title screen's Realms
  button needs allowsMultiplayer/REALMS_ALLOWED (ignore_chat_restrictions provides it). Client behaviour
  compiles, untested in a client.
