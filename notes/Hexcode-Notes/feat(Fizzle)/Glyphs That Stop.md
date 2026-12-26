# Glyphs that stop their branch on failure

Every entry plays the fizzle, tells the caster why, and ends that branch only. `Next` does not run and the branch's
elemental charge goes to reclaim. A target that died or vanished is not listed: that ends quietly.

## The world said no

The hex was built correctly but the target did not cooperate. The T4 glyphs continue in this situation.

| Glyph | Stops when |
|---|---|
| Phase | There is no block, the block needs more intensity, the block cannot be phased or moved |
| Ensnare | There is no ground for spikes |
| Drain | The target has no stats, or nothing left to drain (stamina; health already continues) |
| Resonate | The target has no mana pool |
| Scale | The target cannot be resized |
| Disguise | The target cannot be disguised |
| Concentration | The caster is already concentrating |
| Invoke (Interaction) | The source cannot interact, or the interaction rules refuse |
| Trigger glyphs | The target cannot be watched |
| Halt, Levitate, Scale | An unexpected error while applying |

## Wrong kind of target

Halt, Levitate, Invisibility, Growth and every T4 continue when given the wrong kind of target. These stop.

| Glyph | Needs |
|---|---|
| Force, Drain, Mage Armor, Scale, Disguise, Resonate, Interfere | An entity |
| Ward | An entity for both the target and the deferral, and not the same one |
| Interact | An entity or a block |

## Missing or invalid input

| Glyph | Stops when |
|---|---|
| Projectile, Beam, Shatter | No source, or no usable direction |
| Area | No center, a bad corner, no volume, or a speed of zero |
| Conjure | No anchor, or a bad corner |
| Gust, Domain, Glaciate, Ensnare, Arc, Erode, Phase, Interact, Invisibility | No target |
| Warp, Swap | No destination, or only one side |
| Drain | A drain amount of zero or less |
| Catalyst | The linked glyph does not name an element |

## Always stop

Removed glyphs, disabled glyphs, unknown glyphs, Terraform (unfinished), illegal math, and any unexpected error.
