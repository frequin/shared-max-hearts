# Inactive in hardcore, Life Crystal recipes blocked by their result

In a hardcore world the mod does nothing: vanilla max health, no loss on death, no Game Over (vanilla hardcore death applies), no Life Crystal, `/maxhearts set` refused. Hardcore already makes death final; a shared pool on top would only add rules. The check reads the world's own flag, in one place (`Hardcore`).

The Life Crystal recipe is datapack-replaceable, so blocking it by id would miss a replacement or an extra recipe. Every recipe whose result is a Life Crystal is blocked instead, whatever its type or id: not craftable (crafting table, crafter, furnaces, stonecutter) and never added to the recipe book.

## Considered Options

- **Fabric resource condition on the recipe file**: conditions are evaluated when data loads and cannot see the world's hardcore flag.
- **Filter by recipe id**: misses datapack recipes under another id.
- **Runtime filter on the result (chosen)**: needs mixins on the server recipe lookups, the recipe book and the stonecutter menu.
