![Banner](https://i.ibb.co/p1fVk8s/Banner-min.webp)
<p>
    <a style="padding-right: 0.5rem" href="https://docs.wyzebb.dev/docs/pvdc/intro"><img alt="generic" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/documentation/generic_vector.svg" /></a>
    <a style="padding-right: 0.5rem" href="https://modrinth.com/plugin/pvdc"><img alt="modrinth" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/modrinth_vector.svg" /></a>
    <a style="padding-right: 0.5rem" href="https://github.com/sponsors/Wyzebb"><img alt="ghsponsors-singular" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg"></a>
    <a style="padding-right: 0.5rem" href="https://ko-fi.com/wyzebb"><img alt="kofi-plural" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy-minimal/donate/kofi-plural_vector.svg" /></a>
    <a style="padding-right: 0.5rem" href="https://discord.gg/akbd8EPSgr"><img alt="discord-plural" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy-minimal/social/discord-plural_vector.svg" /></a>
</p>

# Player View Distance Controller

PVDC gives you full control over the view distance of each player on a Paper or Folia server (1.20+). It works with LuckPerms, Geyser, Floodgate and PlaceholderAPI, which are all optional.

**[Visit the docs for information on how to use this plugin](https://docs.wyzebb.dev/docs/pvdc/intro)**

## Key features

- **Per-player control**: players can choose their own view distance, and admins can override it with commands or a menu.
- **Permission limits**: set maximum view distances for groups or players with LuckPerms, including separate limits for each world.
- **AFK limiting**: load fewer chunks around players who aren't doing anything.
- **Dynamic mode**: reduce view distances automatically while the server is struggling (MSPT).
- **Ping mode**: reduce a player's view distance automatically while their ping is high.
- **Client setting support**: don't load chunks that a player's own video settings would hide.
- **Per-world view distances**: optionally save a different view distance for each world.
- **Bedrock support**: separate default view distance for Bedrock players.
- **SQLite or MySQL storage**, fully customisable messages, placeholders, and an API with events.

## Install

1. Install the plugin jar on a Paper or Folia server running Java 17 or newer.
2. Start the server once to create `plugins/PlayerViewDistanceController/` and its configuration files.
3. Edit `config.yml`, `ping-mode.yml`, and `dynamic-mode.yml` as needed, then run `/pvdc reload` or restart.

Changes to the storage settings (`save-player-data`, `storage-method`, `sqlite-file` and `db-*`) need a restart.

### Upgrading from 2.x

Back up `plugins/PlayerViewDistanceController/`, replace the jar and start the server. PVDC then:

- renames your settings in `config.yml`, keeping a copy in `config-2.x-backup.yml`
- copies the language file you were using to `messages.yml`
- imports player data into the database and renames the `players` folder to `players-imported`

`/pvdc setonline <chunks>` is now `/pvdc set <chunks> *`. See the [changelog](CHANGELOG.md) for everything else.

## Commands

The base command is `/pvdc`; aliases are `/vd` and `/viewdistance`.

| Command | What it does |
| --- | --- |
| `/pvdc help` | Show the commands you can use. |
| `/pvdc <chunks>` | Set your own view distance. |
| `/pvdc set <chunks> [player\|*]` | Set your own view distance, or override another player's. |
| `/pvdc get [player\|*]` | Show a player's view distance, not counting AFK or performance modes. |
| `/pvdc reset [player\|*]` | Max a player's saved view distance in every world, remove any admin override and turn off ping mode. |
| `/pvdc info [player\|*]` | Show everything that affects a player's view distance. |
| `/pvdc db [player\|*]` | Show a player's saved data. |
| `/pvdc ping [on\|off\|info] [player\|*]` | Change or show ping mode. With no arguments, toggles your own. |
| `/pvdc dynamic [on\|off\|info]` | Change or show dynamic mode for the server. With no arguments, toggles it. |
| `/pvdc menu` | Open a menu to manage online players. |
| `/pvdc reload` | Reload the configuration files. |

`*` means everyone who is online. Most commands work from the console and for offline players, except `ping` and the menu. When `world-independent` is on, `set` only works for online players.

## How view distance is decided

1. An admin override (`/pvdc set <chunks> <player>`) is used if there is one, even if it is above the player's permission limit. It stays until it is removed in the menu or by `/pvdc reset`.
2. Otherwise the player's own preference is used, or the default if they haven't set one, up to their permission limit.
3. The client's setting, dynamic mode, ping mode and AFK limit can each lower the result, but never raise it.
4. The result is kept within `min-distance` and `max-distance`.

## Permissions

All permissions default to operator unless shown otherwise.

| Permission | Purpose | Default |
| --- | --- | --- |
| `pvdc.set-self` | Set your own preference. | op |
| `pvdc.set-others` | Override other players' view distances and use the menu. | op |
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
| `pvdc.bypass-maxdistance` | Ignore any LuckPerms maximum. | false |
| `pvdc.bypass-afk` | Bypass AFK limiting. | false |
| `pvdc.maxdistance.<number>` | Set a LuckPerms maximum distance for a player/group. | unset |

Console bypasses most player permission checks for administrative operations.

## Configuration

`config.yml` contains general defaults and storage settings:

| Key | Default | Meaning |
| --- | --- | --- |
| `default-distance` | `32` | Default Java-player distance in chunks. |
| `bedrock-default-distance` | `32` | Default Bedrock-player distance. |
| `min-distance`, `max-distance` | `2`, `32` | Global allowed distance range. |
| `sync-simulation-distance` | `true` | Match simulation distance to applied view distance. |
| `use-client-view-distance` | `false` | Don't go above the view distance in the player's own video settings. |
| `afk-chunk-limiter` | `true` | Enable AFK distance limiting. |
| `afk-on-join` | `false` | Apply AFK behavior until the player moves after joining. |
| `afk-time` | `60` | Seconds without activity before AFK. |
| `afk-chunks` | `2` | AFK view distance. |
| `afk-spectators` | `true` | Exempt spectators from AFK limiting. |
| `afk-void-world` | `false` | Don't send any chunks to AFK players; may cause glitches. Older versions such as 1.20.6 don't support this and use `afk-chunks`. |
| `world-independent` | `false` | Store separate player settings for each world. |
| `world-change-recalculate-view` | `false` | Recalculate when changing worlds. Needed for LuckPerms limits that differ between worlds; always on with `world-independent`. |
| `save-player-data` | `true` | Save player data. When off, it is forgotten when the player leaves. |
| `list-offline-players` | `false` | Include offline names in player tab completion. |
| `storage-method` | `sqlite` | Storage backend: `sqlite` or `mysql`. |
| `sqlite-file` | `auto` | SQLite file, relative to the plugin's folder. `auto` uses `pvdc-data.db`. |
| `db-host`, `db-port`, `db-database`, `db-username`, `db-password` | local example values | MySQL connection settings. The database must already exist. |
| `update-checker-enabled` | `true` | Check for plugin updates. |

The prefix, colours and which messages are sent automatically are also in `config.yml`. The text of every message is in `messages.yml`; set one to `"none"` to turn it off.

`ping-mode.yml` and `dynamic-mode.yml` each have an `enabled` flag, an `interval` in ticks, minimum/maximum distance bounds, and a threshold-to-reduction map (`pings` or `mspt`). Dynamic mode also respects `pvdc.dynamic-mode-bypass`.

## PlaceholderAPI

When PlaceholderAPI is installed PVDC registers the `pvdc` expansion:

- `%pvdc_chunks%` — the player's view distance, not counting AFK or performance modes (the same as `/pvdc get`).
- `%pvdc_afk%` — `AFK` or `Not AFK` for the player.
- `%pvdc_chunks_<player>%` — the same for another player.
- `%pvdc_afk_<player>%` — the same for another player.

Placeholders are empty if the player is offline.

## Telemetry

PVDC uses [bStats](https://bstats.org) to collect anonymous usage statistics, which show how many servers use the plugin and what they run on. This includes:

- the PVDC, Minecraft, server software and Java versions
- the number of players online and whether the server is in online mode
- the operating system, its version, its architecture and the number of CPU cores
- the country the server is in, which bStats works out from its IP address
- a random ID for the server

It doesn't send player names, view distances, messages or anything from PVDC's configuration or database. The results are public on [PVDC's bStats page](https://bstats.org/plugin/bukkit/PVDC/24498).

To turn it off, set `enabled` to `false` in `plugins/bStats/config.yml` and restart. This applies to every plugin that uses bStats.

## Developer API and events

PVDC is on [Maven Central](https://central.sonatype.com/artifact/dev.wyzebb/PlayerViewDistanceController). Add it as a `provided` dependency:

```xml
<dependency>
    <groupId>dev.wyzebb</groupId>
    <artifactId>PlayerViewDistanceController</artifactId>
    <version>3.0.0</version>
    <scope>provided</scope>
</dependency>
```

See the [Javadocs](https://javadoc.io/doc/dev.wyzebb/PlayerViewDistanceController) for every method and event. The public entry point is `dev.wyzebb.playerviewdistancecontroller.api.PVDC`:

```java
import dev.wyzebb.playerviewdistancecontroller.api.PVDC;

int distance = PVDC.getViewDistance(player);
PVDC.recalculate(player);
```

Player-affecting calls must run on the player's owning thread, especially on Folia. Public Bukkit events are in `dev.wyzebb.playerviewdistancecontroller.events`:

- `PlayerViewDistanceChangeEvent` — an applied server view-distance value changed.
- `PlayerPreferenceResetEvent` — saved preferences were reset.
- `PlayerPingModeChangeEvent` — ping mode changed.
- `PVDCReloadEvent` — configuration reload completed.

To generate the Javadocs yourself, run `mvn javadoc:javadoc`. They are written to `target/reports/apidocs/`.

## Build from source

The project uses Maven and targets Java 17. Run:

```sh
mvn clean package
mvn javadoc:javadoc
```

The shaded plugin jar is written to `target/PlayerViewDistanceController-<version>.jar`.
