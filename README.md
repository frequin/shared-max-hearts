# Shared Max Hearts

Shared Max Hearts is a Minecraft (Fabric) mod that replaces consequence-free death with a shared, limited pool of max hearts.

- The whole team shares one max health value, stored in the world (10 hearts by default).
- Every death takes hearts from everyone: half a heart in Peaceful and Easy, one in Normal, two in Hard.
- Life Crystals, crafted from an enchanted golden apple, give one heart back to the whole team.
- When the max hearts reach zero, the game is over: every player becomes a spectator until an operator runs `/maxhearts set`.
- Inactive in Hardcore worlds.

Status: in development. See [the spec](docs/spec.md) (French).

## Requirements

Minecraft 26.3 with [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api). Required on both the server and every client.

## License

MIT
