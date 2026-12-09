# Commands and permissions

> The [wiki](https://salyys1.github.io/OmniPet/wiki.html#/commands) is the reference for this topic. Where this file disagrees with it, the wiki is correct.

The Gradle-built Paper runtime registers the player hub, the player vault, Admin Pet Studio, the durable hatch view, live pet rendering, right-click pet interaction, per-pet management and cultivation, active skills, and release reward administration. Riding is not implemented.

## Command entry point

OmniPet registers two commands. They are the same feature set:

| Spelling | Alias | Use |
| --- | --- | --- |
| `/pet ...` | `/pets` | Everything, players and administration alike. |
| `/petadmin ...` | `/opadmin` | Administration without the second word: `/petadmin transactions` is `/pet admin transactions`. |

Both route into the same code, so a permission or a behaviour can never differ between them, and `/pet admin ...` keeps working exactly as before — no script, macro, or existing documentation needs changing.


| Command | Alias | Permission | Current behavior |
| --- | --- | --- | --- |
| `/pet` | `/pets` | `omnipet.general` | Opens the player hub: Vault, Hatch, Active slots, Help, and (for staff) Studio tiles. |
| `/pet vault [page]` | `/pets vault [page]` | `omnipet.general` | Opens the paginated player vault. Left-click toggles persisted desired-active intent; right-click opens per-pet management. Slot 46 cycles the sort order (favorites-first, level, rarity, name, recent) and slot 47 cycles the filter (all, favorites, active, stored); both reset to page 1 and to their defaults when the vault is reopened from a command. |
| `/pet <page>` | `/pets <page>` | `omnipet.general` | Opens the vault directly on the given page. |
| `/pet help [page]` | `/pets help [page]` | `omnipet.general` | Lists the commands the sender may use, paged. Tab-complete on `/pet ` is permission-filtered. |
| `/pet slot` | `/pets slot` | `omnipet.general` | Opens explicit Vault/PlayerPoints choices for the next configured active slot. |
| `/pet hatch [main\|off\|claim\|refresh\|use-main\|use-off]` | `/pets hatch ...` | `omnipet.general` | Opens the hatch GUI, captures an exact main/off-hand egg, claims a committed READY hatch, refreshes the durable view, or redeems a reducer/instant item from the named hand. While an egg is incubating the menu also shows both redeem buttons, so an accelerator can be used without leaving it. |
| `/pet skill <pet-uuid> <binding-id>` | `/pets skill ...` | `omnipet.general` | Casts an ACTIVE skill binding on an owned, currently active pet. |
| `/pet admin browse` | `/pets admin browse` | `omnipet.general` + `omnipet.admin.managepet` | Opens the D/C/B/A/S definition browser and editor. |
| `/pet admin reload` | `/pets admin reload` | `omnipet.admin.reload` | Stages config/definitions, swaps the live generation, then queues online-player limit reconciliation. |
| `/pet admin item <...>` | `/pets ...` | `omnipet.admin.item` (plus `omnipet.admin.cultivation` for candy/breakthrough) | Distributes reducer, instant-hatch, EXP candy, and breakthrough items. |
| `/pet admin egg give <player_name> <egg-id> [amount]` | — | `omnipet.admin.egg` | Gives a hatchable egg carrying the OmniPet PDC identity. One inventory slot per egg: each egg has its own nonce and must not stack. |
| `/pet admin egg create <egg-id> <ID> [duration]` | — | `omnipet.admin.egg` | Defines an egg that hatches one pet definition. Saving a pet in the Studio already writes `<definitionId>_egg` automatically; this is for hand-built catalog entries. |
| `/pet admin pet give <player_name> <ID>` | — | `omnipet.admin.petgive` | Grants a pet straight into a vault, bypassing incubation and escrow. Separate permission because it is stronger than handing out an egg. The grant is serialized on the target's task queue, so it cannot interleave with their own vault work; a lost revision race is reported as retryable. The granted pet carries no rarity band, since no roll happened. |
| `/pet admin hatch inspect <player_name>` | `/pets ...` | `omnipet.admin.inspect` | Reads persisted incubation. `<player_name>` is an online name or a UUID; a UUID is required for an offline player. |
| `/pet admin hatch reduce\|set <player_name> <incubation-uuid> <millis> [action-uuid]` | `/pets ...` | `omnipet.admin.manageegg` | Adjusts remaining active time under the player revision lock. The action UUID makes a retry idempotent and is generated when omitted; supply it explicitly only when scripting a retry. |
| `/pet admin hatch complete\|cancel <player_name> <incubation-uuid> [action-uuid]` | `/pets ...` | `omnipet.admin.manageegg` | Completes or cancels a persisted incubation. |
| `/pet admin skill pending\|rollback <...>` | `/pets ...` | `omnipet.admin.skill` | Lists durable skill reservations or rolls one back after a failed cast. |
| `/pet admin cultivation <...>` | `/pets ...` | `omnipet.admin.cultivation` | Recovers interrupted cultivation item transactions. |
| `/pet admin release <...>` | `/pets ...` | `omnipet.admin.release` | Lists bounded release mailbox rows and reconciles an exact transaction. |
| `/pet admin stats [player_name]` | `/petadmin stats [player_name]` | `omnipet.admin.reload` | Says whether that player's active pets are applying their stats, and names the reason when they are not: MythicLib absent, adapter unusable, no pet out, pet grants no stats, or a stat ID MythicLib has never registered. Read-only. Shares the reload permission rather than minting a node for one diagnostic — the person who can reload definitions is the person who needs this. |
| `/pet admin transactions [limit] [cursor]` | `/pets ...` | `omnipet.admin.reconcile` | Lists a bounded page of pending/ambiguous slot transactions and unreadable journal entries. |
| `/pet admin transactions menu` | `/petadmin transactions menu` | `omnipet.admin.reconcile` | Opens the same pending list as a clickable menu. Clicking a row opens a confirm screen carrying that transaction's UUID, so no UUID is ever typed. The chat form remains, and is the only one that can resume a scan from a pasted cursor. |
| `/pet admin reconcile <transaction-uuid> <charge\|no-charge\|refund\|sync>` | `/pets ...` | `omnipet.admin.reconcile` | Applies explicit operator evidence without replaying ambiguous economy calls; `sync` retries only idempotent entitlement verification/grant. |

Studio Save, archive, clone-only authoring, and exact-ID hard delete mutate only definition files through the shared transaction boundary, and each accepted save writes one durable audit record. Hard delete is blocked while YAML, egg, player, or active Studio references exist. Slot purchase work runs off-thread, while Vault/PlayerPoints calls are bridged to Paper's main thread and journaled around every external outcome. A required LuckPerms grant is also journaled and must finish before the purchase becomes `COMPLETED`.

## Hatch flow

The 27-slot hatch GUI has four durable presentations: no active incubation offers exact main-hand/off-hand starts in slots 11/15; `INCUBATING` shows the resolved snapshot and countdown in slot 13; `READY` makes slot 13 claimable; terminal history permits another start. Slot 22 always refreshes persisted state.

Starting an egg persists `PREPARED` escrow and the resolved incubation before exact-hand removal, then advances through `ITEM_REMOVED` to `COMMITTED`. Countdown and claim stay locked until `COMMITTED`; a visible `STARTED` state or core `HatchEvent` is not proof of payment settlement. Online time begins from commit observation. The coordinator persists every 100 ticks, and that cadence is the maximum active-time rollback: a tick that cannot persist pauses accrual rather than accumulating unpersisted time in memory. Start failures, ticks that encounter pending escrow, and joins request conservative bounded recovery; older records beyond the scan bound require operator review.

Reducer and instant-hatch items redeem through the same durable rule as egg starts. The journal records the exact hand, slot, nonce, fingerprint, and expected amount; the item is removed on the main thread and the hatch mutation applies once under the same transaction ID. Forged, copied, type-substituted, or tampered payloads fail closed.

## Pet management and release

Right-clicking a vault pet opens management: favorite, lock, reorder, EXP candy, breakthrough, and release. Right-clicking your own **rendered** pet in the world opens the same screen; another player's pet does nothing, and a non-OmniPet entity behaves normally. Every rendered inventory carries viewer, owner, pet UUID, session, inventory generation, and expected revision; drags touching the top inventory are cancelled and stale views cannot act.

Cultivation removes the exact item before applying progression under a journal receipt, so a restart cannot reapply experience and a rejected mutation refunds the exact item. Release freezes a reward preview, then removes the pet and appends the internal outbox entry in one player-state write. Internal rewards deliver through a durable mailbox that is idempotent across restart; ambiguous external Vault/PlayerPoints outcomes persist as `UNKNOWN_COMMIT` and require `/pet admin release` reconciliation rather than automatic retry.

## Player arguments on admin commands

Every admin command that takes a player accepts an **online name or a UUID**. The name is tried first, and tab-complete suggests online names.

- Only online names resolve. Mapping an offline name to a UUID needs a blocking profile lookup, which must not run while a command is dispatched on the main thread — use the UUID form for an offline player.
- A name can never be confused with a UUID: names are at most 16 characters, UUID text is 36.
- Argument positions that are IDs rather than players (incubation, pet, transaction, action) stay strict and are not suggested, because there is nothing safe to enumerate for them.

## Transaction paging and bounds

- `limit` defaults to 20 and accepts values from 1 through 50.
- When more candidates remain, OmniPet prints a versioned next cursor and the complete continuation command. Treat the cursor as opaque: copy it verbatim and do not construct, shorten, or edit it.
- Every journal read is capped at 16 KiB. Oversized, invalid, or unreadable entries are reported instead of loaded without a bound.
- A page prints at most 20 unreadable issue rows. Additional issues are summarized by an omission count; a separate message says when invalid-name discovery itself was truncated.

```text
/pet admin transactions 20
/pet admin transactions 20 <next-cursor-from-output>
```

Schema 1 journal rows previously marked `COMPLETED`, `ENTITLEMENT_PERSISTED`, or `ENTITLEMENT_SYNC_PENDING` are listed as `ENTITLEMENT_SYNC_PENDING` after upgrade. Verify the local slot entitlement and configured external node, then run `reconcile <transaction-uuid> sync`. This path never repeats the withdrawal; a successful save writes schema 2 and retains the prior file as `.bak`.

Provider disable events invalidate only the matching capability: Vault or its registered economy service owner affects `VAULT`, PlayerPoints affects `PLAYER_POINTS`, and LuckPerms affects external entitlement sync. Unrelated providers stay usable; one coalesced refresh runs on the next tick.

## Descriptor defaults

These nodes are declared in `omnipet-paper/src/main/resources/paper-plugin.yml`:

| Node | Default | Current meaning |
| --- | --- | --- |
| `omnipet.*` | `op` | Grants `omnipet.general` and the declared admin tree. |
| `omnipet.general` | `true` | Allows `/pet` and `/pets`. |
| `omnipet.admin.*` | `false` | Wildcard for declared admin controls. |
| `omnipet.admin.reload` | `false` | Allows transactional definition reload. |
| `omnipet.admin.inspect` | `false` | Allows read-only offline hatch inspection. |
| `omnipet.admin.explore` | `false` | Reserved; no explore command is registered yet. |
| `omnipet.admin.managepet` | `false` | Allows Pet Studio browse, create, edit, and archive. |
| `omnipet.admin.manageegg` | `false` | Allows offline hatch reduce, set, complete, and cancel. |
| `omnipet.admin.item` | `false` | Allows distributing OmniPet items. |
| `omnipet.admin.cultivation` | `false` | Allows distributing candy/breakthrough items and recovering cultivation transactions. |
| `omnipet.admin.skill` | `false` | Allows inspecting and rolling back pending skill reservations. |
| `omnipet.admin.release` | `false` | Allows listing and reconciling release rewards. |
| `omnipet.admin.reconcile` | `false` | Allows listing and explicitly reconciling ambiguous slot transactions. |

Every Studio action checks both the viewer permission and the current session/view token. A stale inventory, reload, close, timeout, or superseded session cannot save a draft.

## Not implemented

- Riding. `RendererCapabilities.riding` exists and the built-in head renderer reports `false`; no mount service or control is registered.
- MMOItems cultivation identities. Candy and breakthrough items are standalone materials from `config.yml`.
- Admin target mode for another player's management menu.
- A skill picker. `/pet skill` takes a pet UUID typed by hand; no menu selects one.

## Migration note

Before cutover, export old permission groups and add the `omnipet.*` names deliberately. Do not assume the rewritten command accepts legacy `passivepet.*` grants. Preserve consecutive `petstorage.slot.N` grants while migrating: the current vault resolver can consume them live according to `config.yml`.
