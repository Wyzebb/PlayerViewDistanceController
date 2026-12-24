# Changelog

## 3.0.0

The biggest update yet with a menu, database storage, separate view distances for each world and an API.

**⚠️ Read the [3.x.x migration guide](https://docs.wyzebb.dev/docs/pvdc/migrating/from-2) and back up the plugin folder before updating.** Your settings, messages and player data are migrated automatically, but some commands, permissions and behaviour have changed. If you use a version older than 2.3.3, update to 2.3.3 first.

### Added

- **Menu:** `/pvdc menu` manages online players' view distances, admin overrides and ping mode, or resets their data
- **Database storage:** player data is saved in SQLite, which needs no setup, or MySQL/MariaDB, instead of one file per player. The server needs internet access on its first start to download the database drivers
- **A view distance for each world:** turn on `world-independent` to save them separately
- **Client view distance:** turn on `use-client-view-distance` to avoid loading chunks that a player's own video settings hide (thanks to ttugrul)
- **Developer API:** other plugins can now use PVDC's methods and events. See [For developers](#for-developers)
- `/pvdc info` shows everything affecting a player's view distance
- `/pvdc reload` reloads the configuration without a restart
- `*` can be used instead of a player's name to mean everyone online
- `/pvdc db` shows a player's saved data
- Bedrock players are recognised through Floodgate when Geyser runs on a proxy
- Riding a moving vehicle counts as being active (thanks to Noctiro)
- `list-offline-players` chooses whether tab completion suggests offline players

### Changed

- View distances set by an admin now stay until an admin removes them. Before, players could replace them with their own choice
- `/pvdc setonline <chunks>` is now `/pvdc set <chunks> *`, and `pvdc.setonline` is replaced by `pvdc.set-others`
- Many settings in `config.yml` have new names. They are renamed for you
- Dynamic mode and ping mode now lower the view distance a player would otherwise have, instead of ignoring their choice. They can both apply at once and never raise it
- All messages are now in `messages.yml` instead of the `lang` folder, including the menu's text. The language you were using is kept
- Changes to player data are saved straight away, instead of when the player leaves
- Help and tab completion only show commands you have permission to use, and suggestions are filtered as you type
- Tab completion only suggests online players by default
- The prefix and message colours are now separate settings
- `world-change-recalculate-view` is now off by default on new installs. Existing servers keep their setting

### Fixed

- Changing a LuckPerms group's limit, or the groups a player is in, now updates everyone affected. Before, only one player was updated
- LuckPerms limits set to `false` are no longer applied, and contexts other than `world` now work
- Folia: dynamic mode now reacts to lag in the region each player is in. Before, it didn't react to a region lagging
- Folia: view distances are now updated when a player changes world, if that is turned on
- `afk-void-world` (previously `zero-chunks-afk`) caused an error instead of sending no chunks. Older versions such as 1.20.6 don't support it, so they use `afk-chunks`
- Dynamic mode used the `min` and `max` from `ping-mode.yml` instead of `dynamic-mode.yml`
- Going AFK could raise the view distance of a player who had chosen a lower one
- Simulation distance could be set higher than the view distance in use
- Typing something that isn't a number in `/pvdc set` showed an error but still set the maximum view distance
- Commands for a player who has never joined now say that they couldn't be found
- Ops were told to update when the update check had failed or they were using a newer version
- Placeholders stopped working after PlaceholderAPI was reloaded

### Removed

- Translations are no longer included as they are constantly out of date. Servers already using them will retain them in `messages.yml`

### For developers

PVDC now has an API, so other plugins can work with it. See the [API docs](https://docs.wyzebb.dev/docs/pvdc/developers/api) for setup and examples.

- `PVDC.getViewDistance(player)` gets a player's view distance from their saved data and permissions
- `PVDC.recalculate(player)` works out and applies a player's view distance again, and returns what limited it
- `PlayerViewDistanceChangeEvent`, `PlayerPingModeChangeEvent`, `PlayerPreferenceResetEvent` and `PVDCReloadEvent` tell your plugin when something changes
- PVDC's package is now `dev.wyzebb.playerviewdistancecontroller` instead of `me.wyzebb.playerviewdistancecontroller`
