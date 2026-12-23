# Player View Distance Controller

PVDC controls the server-side view distance for each player. It supports player preferences, administrator overrides, AFK limiting, optional client-distance limiting, and automatic ping/MSPT performance modes. The project declares support for Paper 1.20+ and Folia; optional integrations are LuckPerms, Geyser, PacketEvents, and PlaceholderAPI.

- [User documentation](https://docs.wyzebb.dev/docs/pvdc/intro)
- [Modrinth](https://modrinth.com/plugin/pvdc)
- [Issues and source](https://github.com/Wyzebb/PVDC)

## Install

1. Install the plugin jar on a Paper or Folia server running Java 17 or newer.
2. Start the server once to create `plugins/PlayerViewDistanceController/` and its configuration files.
3. Edit `config.yml`, `ping-mode.yml`, and `dynamic-mode.yml` as needed, then run `/pvdc reload` or restart.

LuckPerms, Geyser, PacketEvents, and PlaceholderAPI are optional. PacketEvents is needed for PVDC to read the client view-distance setting. MySQL JDBC and SQLite JDBC are provided through the plugin's declared libraries.

## Commands

The base command is `/pvdc`; aliases are `/vd` and `/viewdistance`.

| Command | What it does |
| --- | --- |
| `/pvdc help` | Show command help. |
| `/pvdc <chunks>` | Set your own view-distance preference. |
| `/pvdc set <chunks> [player|*]` | Set an administrator override for a player, or every online player with `*`. |
| `/pvdc get [player|*]` | Show saved/effective view-distance information for yourself, a player, or online players. |
| `/pvdc reset [player|*]` | Clear saved preferences for yourself, a player, or online players. |
| `/pvdc info [player|*]` | Show detailed player view-distance and mode information. |
| `/pvdc db [player|*]` | Show stored data rows. |
| `/pvdc ping [on|off|info] [player|*]` | Toggle, set, or inspect ping mode. With no arguments, toggles your own setting. |
| `/pvdc dynamic [on|off|info]` | Toggle or inspect the server-wide dynamic mode. |
| `/pvdc menu` | Open the player settings GUI. |
| `/pvdc reload` | Reload plugin configuration and restart configured performance modes. |

`*` applies to online players only. Console can run most administrative commands; player-only commands require a player sender. The GUI changes other players' preferences and requires `pvdc.set-others`.

## Permissions

All permissions default to operator unless shown otherwise.

| Permission | Purpose | Default |
| --- | --- | --- |
| `pvdc.set-self` | Set your own preference. | op |
| `pvdc.set-others` | Set another player's preference; required for the GUI. | op |
| `pvdc.get-self` | Use `get` on yourself. | true |
| `pvdc.get-others` | Use `get` on other players or `*`. | op |
| `pvdc.reset-self` | Reset your own preferences. | op |
| `pvdc.reset-others` | Reset other players or `*`. | op |
| `pvdc.info-self` | Use `info` on yourself. | op |
| `pvdc.info-others` | Use `info` on other players or `*`. | op |
| `pvdc.db-view` | View stored database rows. | op |
| `pvdc.reload` | Reload configuration. | op |
| `pvdc.ping-mode-set-self` | Change your ping mode. | op |
| `pvdc.ping-mode-set-others` | Change or inspect another player's ping mode. | op |
| `pvdc.dynamic-mode-set` | Change or inspect server dynamic mode. | op |
| `pvdc.dynamic-mode-bypass` | Ignore reductions from dynamic mode. | false |
| `pvdc.bypass-maxdistance` | Ignore the LuckPerms maximum when setting your own distance. | false |
| `pvdc.bypass-afk` | Bypass AFK limiting. | false |
| `pvdc.maxdistance.<number>` | Set a LuckPerms maximum distance for a player/group. | unset |

Console bypasses most player permission checks for administrative operations.

## Configuration

`config.yml` contains general defaults and storage settings:

| Key | Default | Meaning |
| --- | --- | --- |
| `messages.yml` | English messages | Editable messages and command descriptions; this is the single message file. |
| `default-distance` | `32` | Default Java-player distance in chunks. |
| `bedrock-default-distance` | `32` | Default Bedrock-player distance. |
| `min-distance`, `max-distance` | `2`, `32` | Global allowed distance range. |
| `sync-simulation-distance` | `true` | Match simulation distance to applied view distance. |
| `use-client-view-distance` | `false` | Cap distance using client settings (requires PacketEvents). |
| `afk-chunk-limiter` | `true` | Enable AFK distance limiting. |
| `afk-on-join` | `false` | Apply AFK behavior until the player moves after joining. |
| `afk-time` | `60` | Seconds without activity before AFK. |
| `afk-chunks` | `2` | AFK view distance. |
| `afk-spectators` | `true` | Exempt spectators from AFK limiting. |
| `afk-void-world` | `false` | Use zero distance for AFK players; may cause glitches. |
| `world-independent` | `false` | Store separate player settings for each world. |
| `world-change-recalculate-view` | `false` | Recalculate distance when changing worlds. |
| `save-player-data` | `true` | Persist player preferences. |
| `list-offline-players` | `false` | Include offline names in player tab completion. |
| `storage-method` | `sqlite` | Storage backend: `sqlite` or `mysql`. |
| `sqlite-file` | `auto` | SQLite database filename; `auto` uses the default file. |
| `db-host`, `db-port`, `db-database`, `db-username`, `db-password` | local example values | MySQL connection settings. |
| `update-checker-enabled` | `true` | Check for plugin updates. |

Message display, prefix, and color options are also configurable in `config.yml`. `ping-mode.yml` and `dynamic-mode.yml` each have an `enabled` flag, an `interval` in ticks, minimum/maximum distance bounds, and a threshold-to-reduction map (`pings` or `mspt`). Lower intervals run checks more frequently. Dynamic mode also respects `pvdc.dynamic-mode-bypass`.

## PlaceholderAPI

When PlaceholderAPI is installed PVDC registers the `pvdc` expansion:

- `%pvdc_chunks%` — the requesting player's effective view distance.
- `%pvdc_afk%` — `AFK` or `Not AFK` for the requesting player.
- `%pvdc_chunks_<player>%` — effective distance for an online named player.
- `%pvdc_afk_<player>%` — AFK status for an online named player.

## Developer API and events

Compile against the plugin as a `provided` dependency. The public entry point is `me.wyzebb.playerviewdistancecontroller.api.PVDC`:

```java
import me.wyzebb.playerviewdistancecontroller.api.PVDC;

int distance = PVDC.getViewDistance(player);
PVDC.recalculate(player);
```

Player-affecting calls must run on the player's owning thread, especially on Folia. Public Bukkit events are in `me.wyzebb.playerviewdistancecontroller.events`:

- `PlayerViewDistanceChangeEvent` — an applied server view-distance value changed.
- `PlayerPreferenceResetEvent` — saved preferences were reset.
- `PlayerPingModeChangeEvent` — ping mode changed.
- `PVDCReloadEvent` — configuration reload completed.

Generate HTML reference docs using `mvn javadoc:javadoc`; output is `target/reports/apidocs/`.

## Build from source

The project uses Maven and targets Java 17. Run:

```sh
mvn clean package
mvn javadoc:javadoc
```

The shaded plugin jar is written to `target/PlayerViewDistanceController-<version>.jar`.
