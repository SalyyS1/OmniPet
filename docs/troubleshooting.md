# Troubleshooting

> The [wiki](https://salyys1.github.io/OmniPet/wiki.html#/troubleshooting) is the reference for this topic. Where this file disagrees with it, the wiki is correct.

Start with the exact runtime facts: OmniPet version/commit, Paper build, Java version, optional plugin versions, and whether the problem reproduces without custom pet files.

## Plugin does not start

Check:

1. The server is Paper, not Spigot or CraftBukkit.
2. Paper 1.21.x runs on Java 21; Paper 26.1+ runs on Java 25.
3. The JAR is named `OmniPet-<version>.jar` and contains `paper-plugin.yml`.
4. The descriptor entry point resolves to `io.github.salyvn.omnipet.paper.OmniPetPlugin`; there is no bootstrapper entry in the current Gradle artifact.
5. No old PassivePet JAR is loading beside OmniPet.
6. The first exception in the log is captured; later errors may only be symptoms.

An `UnsupportedClassVersionError` usually means the Java runtime is older than the compiled target. A `NoClassDefFoundError` mentioning a vendor plugin usually means an optional adapter loaded against a missing or incompatible API.

## Current runtime boundary

The current release ships definition persistence, migration journaling, `/pet` (hub), `/pet vault [page]`, `/pet help`, permission-filtered tab-complete, the player vault/active-intent slice, slot purchase/reconciliation logic, Admin Pet Studio with self-explaining chat prompts and head-icon auto-detection, Paper egg items/PDC, online incubation timing, conservative recovery, hatch commands/GUI, escrow-gated claims, and non-italic catalog-owned menu text. Renderers, triggers, and live pet runtime remain future work.

## Message text problems

`messages.yml` is generated on first start under `plugins/OmniPet/`. It is deliberately lenient:

- An unknown key logs `OmniPet messages.yml: unknown ... key ignored` and keeps the built-in default.
- Removing a key restores its default.
- A value with a broken MiniMessage tag is shown literally, and the previous catalog stays live until a fixed reload succeeds. A broken edit never disables the plugin.
- Player-supplied values (pet names, IDs) are inserted literally: a pet named `<red>` cannot colour another player's screen.

Reload with `/pet admin reload`. Operator output such as transaction pages and reconcile reasons is deliberately not in the file — it is an audit trail.

## Studio input problems

- **Head icon rejected**: the field accepts a pasted base64 payload, an `http(s)` texture URL, a bare 64-character texture hash, or `<TEXTURE_URL|BASE64|HEAD_CATALOG> <value>`. A rejected payload usually means the base64 does not decode to an object with `textures.SKIN.url` as an absolute HTTP(S) URL, or it is larger than 16 KiB. Chat and Save use the same rules.
- **Stat modifier rejected**: clicking a stat opens a screen with one explained button per supported modifier. After choosing, only `min max` is needed — for example `10 50`. The full `FLAT 10 50` form still works.
- Every Studio chat prompt states the format, an example, and that `cancel` aborts; if no prompt appears, the field never started capturing.

## Configuration fails to load

- Use spaces, not tabs.
- For current storage config, require the complete `storage.vault` and `storage.activeSlots` tree shown in [Configuration](configuration.md). Unknown or partial current-schema keys fail closed.
- A legacy file with only `globalMaxSlots` and/or `slotPermission` is migrated automatically. Inspect `config.yml.bak` after first successful boot.
- PlayerPoints prices must be whole integers. Vault prices permit at most eight decimal places and must fit the provider-safe `double` range.
- Quote slot keys such as `"2"`; unquoted numeric YAML keys are rejected by the strict map decoder.
- Permission templates must contain exactly one `%s` and produce safe nodes no longer than 128 characters. The LuckPerms template is checked for every slot through `storage.activeSlots.max`.
- Definition `display.provider` accepts `HEAD` or `MODELENGINE`; ModelEngine metadata is stored but no live ModelEngine renderer ships yet.
- Canonical egg definitions are one schema 1 file per ID under `eggs/*.yml`, with matching filename/`eggId`, a valid compact/compound/ISO `baseDuration`, and weighted candidates. The Paper bootstrap loads this catalog at startup; restart OmniPet after editing because `/pet admin reload` does not refresh eggs yet.

Test one pet file at a time. Preserve the failed file and log; do not replace player data with an empty profile to make an error disappear.

## Player has zero storage slots

The default permission sequence is:

```text
petstorage.slot.1
petstorage.slot.2
petstorage.slot.3
...
```

Slots are consecutive. A player with slot 3 but without slot 1 contributes no legacy capacity. Confirm `storage.vault.legacyPermission.template` was not changed during migration and `baseCapacity` is not intentionally zero.

## `/pets` works but an admin subcommand does not

Admin branches require the specific `omnipet.admin.*` node and the root `omnipet.general` check. Verify both when a permissions plugin explicitly denies inherited/default nodes.

Console use must include a target when the syntax otherwise defaults to the executing player.

## Slot purchase is unavailable or ambiguous

- Run `/pet slot` and read the disabled provider reason. Vault needs both the Vault plugin and a registered economy service; PlayerPoints needs its current UUID/int API.
- If LuckPerms/hybrid mode is configured, confirm consecutive `omnipet.slot.unlocked.N` nodes match the persisted OmniPet count.
- A timeout or exception after an external call is intentionally not retried. Run `/pet admin transactions 20`, verify the provider ledger, then use the matching `charge`, `no-charge`, or `refund` decision.
- If the economy decision is settled but the row is `ENTITLEMENT_SYNC_PENDING`, verify the local entitlement and configured node, then run `/pet admin reconcile <transaction-uuid> sync`; this retries only idempotent entitlement verification/grant.
- Schema 1 rows previously marked `COMPLETED` or `ENTITLEMENT_PERSISTED` intentionally appear in this queue. Sync does not replay the economy call; successful persistence writes schema 2 and keeps `.bak`.
- If one provider disappears after a plugin disable, inspect only its dependency: Vault plus the registered economy service owner, PlayerPoints, or LuckPerms. The affected adapter is unavailable until the coalesced next-tick refresh; unrelated healthy providers remain usable.
- If a next cursor is printed, copy the opaque token unchanged into `/pet admin transactions 20 <cursor>`. The limit range is 1-50.
- Unreadable transaction files are listed separately. Reads stop at 16 KiB per file; output includes at most 20 issue details plus omission/truncation summaries. Preserve entries and their `.bak` files; do not delete the whole `data/purchases` folder.
- The adapters are not live-certified yet. Reproduce on staging with exact provider versions before treating a failure as an OmniPet data problem.

## Plugin fails to enable with IncompatibleClassChangeError

If the server log shows `IncompatibleClassChangeError: Method 'org.bukkit.Sound
org.bukkit.Sound.valueOf(String)' must be InterfaceMethodref constant`, you are running a build from
before this was fixed on Paper 1.21.11 or newer. `Sound` changed from an enum to an interface on that
line, so the old call could not load. Update to a build that resolves sounds through `Registry.SOUNDS`;
there is no config workaround, because the failure happens while the class is being loaded, before any
config is read.

## I created a pet in the Studio but cannot get one

Saving a definition creates the pet's *blueprint*, not a pet in anyone's vault. The route is:

```
/pet admin egg give <you> <definitionId>_egg   # the Studio wrote this egg when you saved
/pet hatch main                                # start incubating
/pet hatch claim                               # once ready
/pet vault                                     # left-click to activate
```

- If `<definitionId>_egg` is unknown, the Studio's auto-create was off or the write failed. Check the
  enable log for `could not create a companion egg`, then run
  `/pet admin egg create <egg-id> <ID> [duration]`.
- For a quick test, `/pet admin pet give <you> <definitionId>` skips incubation entirely.
- An egg without the OmniPet PDC identity is refused by `/pet hatch`. A vanilla turtle egg, or one
  copied with a plugin that drops persistent data, will not work — mint it with `egg give`.
- Each egg needs its own inventory slot. If delivery reports fewer slots than requested, free some
  space; eggs are deliberately not stackable because each carries a unique nonce.
- If you changed a pet's tier after its companion egg existed, the Studio says the egg is still on the
  previous tier. The hatch roller refuses that pairing, so re-create the egg with
  `/pet admin egg create <definitionId>_egg <definitionId>`. Tier is the one field the Studio will not
  silently leave stale, because the mismatch would otherwise appear only as a hatch that never
  completes.

## Feedback is silent

- Check `gui.feedback.enabled` in `config.yml`. `false` is the master switch and silences every category at once.
- Check the individual category. An operator may have set only `blocked` or only `progress`.
- A sound name this Paper version does not have logs a warning at startup naming the key and the name, then leaves **that one category** silent. Search the startup log for `OmniPet feedback:`.
- Sounds play to the acting player only, by design. If you are watching someone else click, you will hear nothing — that is not a fault, it is what stops a spammable click becoming an audible griefing vector.
- Repeated clicks inside `gui.feedback.minIntervalMillis` are deliberately silent. Raise the value to hear less, lower it to hear more; `0` disables the limit.
- Client-side volume still applies. A player with Master or Players volume at zero hears nothing regardless of config.
- Chat messages are unaffected either way: feedback is additive, so silence never means lost information.

## A `gui:` value did not take effect

- `gui.vault.petsPerPage`, `gui.help.linesPerPage`, and `gui.studio.promptTimeoutSeconds` are **restart only**. `/pet admin reload` will not apply them. This is documented behaviour, not a bug; see [Configuration](configuration.md).
- `gui.feedback.*` does reload live.
- An out-of-range page size is clamped with a warning naming the applied value: `petsPerPage: 99` becomes 45 because the 54-slot layout reserves the bottom row for controls.
- An unknown key inside `gui` warns and is ignored rather than failing the config, so check the startup log for `OmniPet config.yml:` before assuming the key works.
- Deleting the whole `gui:` section is supported and restores the built-in values.

## Right-clicking a pet does nothing

- You can only open your own pet. Another player's pet is intentionally silent — it reports nothing at all, since a message would confirm whose pet it is.
- Only the main hand counts. The off-hand event is filtered so one right-click opens exactly one screen.
- A pet that was recalled and re-summoned leaves no clickable leftover: a stale entity resolves as not-ours and is ignored.
- Left-click and shift-click are unbound. Riding is not implemented.
- If the screen never opens for your own visible pet, the vault row's right-click still works and is the supported path; report it with the Paper build, since live confirmation that a Paper `Interaction` entity delivers this event is still an open gate.

## A deferred gameplay feature does nothing

Egg/item distribution, reducer/instant-hatch item gameplay, a separately versioned public hatch API, summoned/rendered companions, movement, triggers, runtime MythicLib buffs, MythicMobs execution, hard MMOItems integration, and progression are not shipped. The in-repo core hatch listener reports persisted state only; it is not payment settlement or a public vendor event bus. The current hatch command/GUI does not activate those later runtime systems. Definition metadata or legacy files may be preserved without an owning runtime; check [Roadmap](roadmap.md) instead.

## Hatch is locked or not advancing

- Claim and countdown intentionally remain locked until the matching egg escrow row is `COMMITTED`; a persisted `STARTED` incubation or core event is not commit proof.
- Online time begins when commit is observed. Failed persisted ticks retain their elapsed time and retry later rather than silently losing the interval.
- Start failures, pending tick observations, and joins request conservative recovery. Keep the player online when exact inventory observation/removal/refund is required.
- Recovery scans are bounded. If the log says the bound was reached, inspect older pending files in `data/egg-escrow/` manually; do not delete or bulk-edit them.
- Malformed PDC, duplicate nonces, fingerprint/material mismatches, or ambiguous stack amounts require operator review. Preserve the player file, escrow row, item, and first relevant log message.

## Migration loaded an empty profile

Stop the server before another save. Preserve the failed OmniPet folder, restore the known-good backup, and inspect the first decode error. Common causes are missing pet/egg IDs, renamed component IDs, a stale `currentPetIndex`, or mixing two different data-folder revisions.

Never keep playing on a server that replaced a failed decode with blank data; later saves can overwrite the recoverable file.

## Useful issue report

Include:

```text
OmniPet version/commit:
Paper exact build:
Java version:
MythicLib version or absent:
MMOItems version or absent:
Clean starter config reproduces: yes/no
Steps to reproduce:
First relevant exception:
```

Attach only minimal redacted YAML. Remove UUIDs, IP addresses, tokens, database credentials, and private model assets.
