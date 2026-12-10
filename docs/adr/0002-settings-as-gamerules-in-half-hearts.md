# Settings are namespaced gamerules, counted in half-hearts

The balancing values (`shared_max_hearts:max_hearts` and the four `death_loss_*`) are gamerules, not a config file: they belong to each world, an op changes them in game, and they show up at world creation. There is no gamerule to turn the mod off: remove the mod instead.

They are counted in half-hearts, the unit of vanilla health (1 health point = 1 half-heart), so every value is a whole number and no rounding is needed. Messages to players show hearts (e.g. 7.5); command replies and gamerule titles name the half-hearts unit, since that is what the op types.

Gamerules are saved in every world: renaming them or changing their unit breaks existing worlds.
