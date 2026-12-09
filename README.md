# OmniPet

OmniPet is a Paper companion pet plugin for Minecraft 1.21+ servers. It ships with an in-game Pet Studio editor, egg incubation, durable active-slot purchases, pet leveling and breakthrough progression, built-in player-head companion rendering, and optional hooks for ModelEngine, MythicMobs, MythicLib, Vault, PlayerPoints, and LuckPerms.

## Highlights

- **Ready out of the box**: Seeds 3 starter pets (`ember_fox`, `frost_owl`, `moss_golem`) and 4 starter eggs (`ember_fox_egg`, `frost_owl_egg`, `moss_golem_egg`, `starter_companion_egg`) automatically on first startup when `pets/` or `eggs/` is empty.
- **In-game Pet Studio**: Browse, create, edit, and archive pet definitions in-game with `/pet admin browse` (or `/petadmin browse`).
- **Egg incubation**: Hatch eggs via `/pet hatch` or by placing eggs in the world, with support for hatch accelerators and instant-hatch consumables.
- **Active slots and vault storage**: Configurable vault capacity, multi-pet active slots, and transactional slot unlocks with Vault, PlayerPoints, and LuckPerms entitlement sync.
- **Progression and combat hooks**: Configurable EXP formulas, mob-kill experience banking, EXP candy, breakthrough stones, MythicLib stat buffs, and MythicMobs skill triggers.
- **Non-blocking update checker**: Queries Modrinth (and optionally SpigotMC) off the main thread on startup, notifies joining administrators with `omnipet.admin.reload`, and reports status via `/pet version` and `/petadmin version`.
- **English-first localization**: Defaults to English (`gui.locale: en`) with layered `messages.yml` overrides.

## Requirements

- Paper 1.21+ (tested for Paper 1.21.4 through 26.1+)
- Java 21
- Optional integrations: MythicLib, MythicMobs, ModelEngine, MMOItems, Vault, PlayerPoints, LuckPerms

## Installation

1. Drop `OmniPet-1.0.0.jar` into your server's `plugins/` folder.
2. Start the server once to generate `plugins/OmniPet/config.yml`, `messages.yml`, starter `pets/*.yml`, and starter `eggs/*.yml`.
3. Run `/pet` in-game to open the OmniPet Hub, or `/petadmin browse` to open Pet Studio.
4. Grant a starter pet or egg to test immediately:
   - `/petadmin pet give <player> ember_fox`
   - `/petadmin egg give <player> starter_companion_egg 1`

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/pet` (alias `/pets`) | Open the OmniPet Hub | `omnipet.general` |
| `/pet vault [page]` | Open your pet vault | `omnipet.general` |
| `/pet hatch [action]` | Open incubation menu or interact with held egg | `omnipet.general` |
| `/pet slot` | Review and purchase the next active slot | `omnipet.general` |
| `/pet skill <pet-uuid> <binding-id>` | Cast an active pet skill | `omnipet.general` |
| `/pet version` | Show plugin version and update status | `omnipet.general` |
| `/pet help [page]` | List available commands | `omnipet.general` |
| `/petadmin browse` | Open the Pet Studio editor | `omnipet.admin.managepet` |
| `/petadmin reload` | Reload config, messages, and definitions | `omnipet.admin.reload` |
| `/petadmin version` | Show version and update checker status | `omnipet.admin.reload` |
| `/petadmin stats [player] [all]` | Inspect applied pet stat buffs | `omnipet.admin.reload` |
| `/petadmin egg give <player> <egg-id> [amount]` | Give a hatchable egg | `omnipet.admin.egg` |
| `/petadmin pet give <player> <pet-id>` | Grant a pet directly into a player's vault | `omnipet.admin.petgive` |
| `/petadmin item <reducer|instant|candy|breakthrough> ...` | Give incubation or cultivation items | `omnipet.admin.item` |
| `/petadmin transactions [limit|menu]` | Inspect pending slot transactions | `omnipet.admin.reconcile` |

All `/petadmin ...` commands are also available as `/pet admin ...`.

## Configuration

Key sections in `plugins/OmniPet/config.yml`:

- `storage`: Vault capacities, active slot limits, entitlement mode (`OMNIPET`, `LUCKPERMS`, `HYBRID`), and unlock prices.
- `runtime` and `render`: Single bounded tick loop budget (`maximumMicrosPerTick`), follow smoothing, and floating nameplates.
- `progression`: Max level, EXP formula, overflow policy, and mob-kill experience rules.
- `gui`: Feedback sounds, particles, locale (`en` by default), and menu restyling.
- `update-checker`: Toggle `enabled`, `modrinth-project-id`, and optional `spigot-resource-id`.

## Building from Source

```bash
./gradlew clean check assemble --no-daemon -Dorg.gradle.jvmargs="-Xmx896m -XX:MaxMetaspaceSize=320m"
```

The installable plugin JAR is produced at `omnipet-paper/build/libs/OmniPet-1.0.0.jar`.

Release publishing to Modrinth, Hangar, and GitHub Releases is automated via `.github/workflows/release-publish.yml` (`Kira-NT/mc-publish@v3.3` and `funnyboy-roks/modrinth-auto-desc@v1`).

## License

MIT License. See [LICENSE](LICENSE).
