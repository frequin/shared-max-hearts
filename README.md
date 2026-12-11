# Shared Max Hearts

Shared Max Hearts is a Minecraft (Fabric) mod that replaces consequence-free death with a shared, limited pool of max hearts.

- The whole team shares one max health value, stored in the world (10 hearts by default).
- Every death takes hearts from everyone: half a heart in Peaceful and Easy, one in Normal, two in Hard.
- Life Crystals, crafted from an enchanted golden apple, give one heart back to the whole team.
- When the max hearts reach zero, it's Game Over: every player becomes a spectator until an operator runs `/maxhearts set`.
- Inactive in Hardcore worlds.

Status: in development.

## Requirements

Minecraft 26.3 with [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api). Required on both the server and every client: a client without the mod is refused at login.

## Usage

### Max Hearts

All players share one Max Hearts value. It sets everyone's base max health; absorption, Health Boost and item bonuses still add on top.

- Every death costs the whole team Max Hearts, whatever the cause (`/kill`, void, PvP…), with or without `keepInventory`. A Totem of Undying that saves you prevents the loss.
- When the value drops, everyone's current health is brought down to it, without damage. When it rises, nobody is healed.
- Players who were offline get the current value when they join.

Every loss and gain is announced in chat to everyone, and the death screen shows the new value.

### Life Crystal

Crafted from 1 enchanted golden apple (center), 4 amethyst shards (sides) and 4 gold ingots (corners). Stacks to 16.

Hold right click to use it: +1 heart to the Max Hearts of the whole team. It is refused, and not consumed, when the Max Hearts are at the cap. Just below the cap (e.g. 9.5 out of 10), it fills up to the cap.

### Game Over

When the Max Hearts reach 0, every player becomes a spectator: the dead player on respawn, the others at once, and anyone joining later on login. The world is kept.

An operator lifts Game Over with `/maxhearts set <half_hearts>` (above 0), then puts players back in survival themselves with `/gamemode`. A player put back in survival before that becomes a spectator again on their next login or respawn.

### Commands

| Command | Permission | Effect |
|---|---|---|
| `/maxhearts get` | everyone | Shows the current value and the cap, and whether it's Game Over. |
| `/maxhearts set <half_hearts>` | op (level 2) | Sets the value, in half-hearts (e.g. `15` = 7.5 hearts). Above the cap: refused. `0` starts Game Over; above `0` lifts it. |

### Hardcore

In a Hardcore world the mod does nothing: vanilla max health, no loss on death, no Game Over (vanilla Hardcore death applies), no Life Crystal recipe or use, and `/maxhearts set` is refused.

## Configuration

There is no config file. Settings are gamerules of the world, in the Player category, shown when creating a world and changed in game with `/gamerule`. Values are in half-hearts (2 half-hearts = 1 heart).

| Gamerule | Default | Range | Meaning |
|---|---|---|---|
| `shared_max_hearts:max_hearts` | 20 (10 hearts) | 1–40 | The cap, and the starting value of a new world |
| `shared_max_hearts:death_loss_peaceful` | 1 | 0–40 | Loss per death in Peaceful |
| `shared_max_hearts:death_loss_easy` | 1 | 0–40 | Loss per death in Easy |
| `shared_max_hearts:death_loss_normal` | 2 | 0–40 | Loss per death in Normal |
| `shared_max_hearts:death_loss_hard` | 4 | 0–40 | Loss per death in Hard |

The loss uses the difficulty at the moment of death. A loss of `0` makes deaths free, with no message.

Changes take effect immediately:

- Lowering `max_hearts` below the current value brings the value down to the new cap (no death message, no Game Over).
- Raising `max_hearts` leaves the current value as is.
- A new `death_loss_*` applies from the next death.

The Life Crystal recipe is `data/shared_max_hearts/recipe/life_crystal.json`; a datapack can change or replace it.

## License

MIT
