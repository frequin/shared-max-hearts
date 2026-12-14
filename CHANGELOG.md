## Version 1.0.0
#### Fabric 26.3
First release.
- One Max Hearts value shared by the whole team and stored in the world (10 hearts by default); offline players get it when they join.
- Every death costs the whole team Max Hearts: half a heart in Peaceful and Easy, one in Normal, two in Hard (gamerules `shared_max_hearts:death_loss_*`). A Totem of Undying that saves you prevents the loss.
- Every loss and gain is announced in chat, and the death screen shows the new value.
- Life Crystal, crafted from an enchanted golden apple, amethyst shards and gold ingots: +1 heart for the whole team, up to the cap (gamerule `shared_max_hearts:max_hearts`).
- Game Over at 0 Max Hearts: every player becomes a spectator, the world is kept; an operator lifts it with `/maxhearts set`.
- `/maxhearts get` for everyone, `/maxhearts set <half_hearts>` for operators.
- Clients without the mod are refused at login.
- Inactive in Hardcore worlds.
