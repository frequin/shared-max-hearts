# Shared Max Hearts

Minecraft (Fabric) mod that replaces consequence-free death with a shared, limited pool of max health.

## Language

**Max Hearts**:
The health cap shared by the whole Team; it drops on every death and the game ends when it reaches zero. Counted in half-hearts internally, shown in hearts to players.
_Avoid_: life, HP, individual max health

**Life Crystal**:
Item crafted from an enchanted golden apple; consuming it gives one heart back to the Max Hearts of the whole Team.
_Avoid_: heart, heart container

**Team**:
Every player in the world, unrelated to scoreboard teams.
_Avoid_: group, scoreboard team

**Game Over**:
State of the world reached when the Max Hearts fall to 0; distinct from the value, since vanilla max health cannot be 0. Only an op lifts it.
_Avoid_: game ended, permadeath
