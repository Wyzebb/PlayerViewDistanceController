# Changelog

## 3.0.0

Back up `plugins/PlayerViewDistanceController/` before updating. Settings, messages and player data from 2.x are moved over automatically the first time the server starts.

### Added

- Player data is stored in SQLite or MySQL instead of one file per player
- `/pvdc menu`: manage players' view distances, admin overrides and ping mode, or reset their data
- `/pvdc info`: see everything that affects a player's view distance
- `/pvdc db`: see a player's saved data
- `/pvdc reload`: reload the configuration without restarting
- `*` can be used as a player name to mean everyone online
- `world-independent`: save a separate view distance for each world
- `use-client-view-distance`: don't go above the view distance in a player's own video settings
- `list-offline-players`: suggest offline players in tab completion
- Developer API and events for view distance changes, ping mode changes, resets and reloads
- Floodgate players are recognised as Bedrock players when Geyser runs on a proxy
- Riding a moving vehicle counts as being active (thanks to Noctiro)

### Changed

- A view distance set by an admin now stays until an admin removes it. If the player sets their own, it is saved but only used once the override is gone
- Dynamic and ping mode can both apply at once, and never raise a view distance
- `/pvdc setonline <chunks>` is now `/pvdc set <chunks> *`
- All messages are in `messages.yml` instead of the `lang` folder. The language you were using is kept
- Many settings in `config.yml` were renamed
- The prefix and message colours are now separate settings
- Help and tab completion only show commands you have permission to use

### Fixed

- Changing a LuckPerms group's limit, or which groups a player is in, now updates everyone affected. Before, only one player was updated
- LuckPerms limits set to `false` are no longer applied
- Zero chunks for AFK players (`afk-void-world`) caused an error and did nothing on current Paper versions
- Folia: dynamic mode now uses the tick time of the region each player is in. Before, it didn't react to a region lagging
- Folia: view distances are now updated when a player changes world, if that is turned on
- Being told about an update when the check had failed or the running version was newer

### Removed

- The extra bundled translations. Existing servers keep theirs in `messages.yml`
