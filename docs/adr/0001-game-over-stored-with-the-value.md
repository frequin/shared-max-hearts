# Game Over is a state stored with the value, in a global attachment

Vanilla max health cannot go below 1, so "Max Hearts at 0" cannot be the players' max health: Game Over is its own flag, next to the value, not a value of 0 applied to players. Both live in one immutable record, `{half_hearts, game_over}`, kept in a Fabric global attachment (`server.globalAttachments()`), persisted with the world and synced to every client (the death screen reads it).

This record is the mod's only persisted format: changing it after a release needs a migration of existing worlds.

## Considered Options

- **Value only, Game Over derived from 0**: `/maxhearts set n>0` must lift Game Over without putting players back in survival, and a player put back in survival by an op must become a spectator again on the next join or respawn. That needs a state that outlives the value.
- **Vanilla `SavedData` with a custom sync payload**: more code for the same result; the global attachment gives persistence and sync for free.
- **Attachment on the Overworld `ServerLevel`**: ties a world-wide value to one dimension.
