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

## User API

## Ely.by

## Realms
