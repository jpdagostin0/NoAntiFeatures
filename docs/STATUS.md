# Status

## Chat (client)

## Chat (server)

## User API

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
  `execute(Request, boolean)`). Ely.by sessions (authlib-injector/Loki properties or agent, or non-MSA
  user type <1.21.11) get local answers and never reach Mojang; Mojang sessions keep real Realms with
  adverts appended to `worlds`. RealmsAvailabilityMixin (1.21.1+) returns SUCCESS for Ely.by sessions.
  RealmsMainScreenMixin: Play on an advert joins through ConnectScreen. Discovery: ElyFriends.of(own
  name) + own name -> public `GET /api/legacy/skins?uploader=<nick>&sort=time` -> decode (cache by
  md5, `config/noantifeatures-realms-cache.txt`), refreshed at most every 5 min on a daemon thread.
- Gaps: the site's skin edit form (name/tags of the uploaded skin) is unknown without an account, so
  adverts keep the default name; upload/delete untested against a real account. Realms button on the
  title screen still needs allowsMultiplayer (ignore_chat_restrictions). Client behaviour
  compiles, untested in a client.
