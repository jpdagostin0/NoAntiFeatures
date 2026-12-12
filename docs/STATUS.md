# Status

## Chat (client)

## Chat (server)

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
  startup. When `elyby_friends` is active it is used for every call (else stub on third-party auth,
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
- Gaps: the site's skin edit form (name/tags of the uploaded skin) is unknown without an account, so
  adverts keep the default name; upload/delete untested against a real account. The title screen's Realms
  button needs allowsMultiplayer/REALMS_ALLOWED (ignore_chat_restrictions provides it). Client behaviour
  compiles, untested in a client.
