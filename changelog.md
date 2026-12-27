# [v0.12.3]
- Added 4 other elementalism assets
    - Fire: Ignite -> Scorch -> Explosion
    - Water: Douse -> Torrent -> Tidal
    - Lightning: Charge -> Electrocute -> Burst
    - Ice: Slow -> Snap -> Permafrost
    - Life: Regrowth -> Mend -> Bloom
    - Void: Decay -> Rend -> Converge
- Standardized elementalism tier categories
    - Tier 1 = Over Time
    - Tier 2 = Instant Burst
    - Tier 3 = AOE Burst
- Added elemental interactions
    - Extinguish
    - Geyser
    - Thermal Shock
    - Steam
    - Conduct
    - Deep Freeze
    - Orverload
    - Brittle
    - Amplify
    - Unravel
- Added more sound events across the board
- Fixed various animations
- Fixed various bugs with type coercion (interact works after beam now)
- Fixed an unexpected end of glyph with Erode on partial blocks
- Glyph Tweaks:
    - Interact: fixed so it works on positions - like after a Beam.
    - Debug: each glyph can write its own message - so Catalyst and Debug have custom messages now
    - Beam: can hit creatures when fired from a position, not just from an entity
    - Illuminate: its light handling was reworked
    - Targeting: Growth, Rotation, Identify, Ensnare and Interaction accept any value that has a position - not just blocks/entities
    - Missing targets: a removed target now counts as having no position, instead of sending the spell to 0, 0, 0
    - Shatter: shards now charge elements like projectiles

# [v0.12.2]

- Added T4 glyphs back
All T4 glyphs are now back! They are reduced in functionality and are generally a bad mana-to-dps ratio

Charging an element will slightly enhance the element.

- Added an effect for when a glyph encounters an error
- Added sound effects to all of the pedestals and obelisks

And then ofc there are fixes:
- fixed a bug with multiple sessions interfering with one another
- fixed a bug with Variable conversions
- fixed various other bugs relating to math and glyphs

# [v0.12.1]

V8 Compatibility release

NOTE: Elementalism is DELAYED until the rest of the elements are in. Change `IsEnabled` to true on the Catalyst glyph to use the two currently implemented elements (fire and water)

# [v0.12.0]

## Elementalism Is Here

6 new ways of generating elemental stats

**FIRE**
- Charges over time - extinguishes if charged too long
- Deals
1. Catches on fire
2. Scorches
3. Explodes
**ICE**
- Charges over time, charges faster when moving slower
- Deals
1. A - placeholder
2. B - placeholder
3. C - placeholder
**WATER**
- Charges over time, charges faster when moving down
- Deals
1. A - placeholder
2. B - placeholder
3. C - placeholder
**LIGHTNING**
- Charges over time, charges faster when moving faster
- Deals
1. A - placeholder
2. B - placeholder
3. C - placeholder
**LIFE**
- Charges over time, charges faster when on an entity
- Deals
1. A - placeholder
2. B - placeholder
3. C - placeholder
**VOID**
- Charges over time, charges faster when there are more branches
- Deals
1. A - placeholder
2. B - placeholder
3. C - placeholder

## Bugfixes / changes

Lots of very low technical changes. Things nobody will see nor notice but increases reliability and maintainability.

- Math Variables now use primitives as a transition layer
- Glyphs that required `BlockVar` now accept any variable who's type is `Position` or `Transform`
- GlyphVars now declare their default state for better code management
- Added `TransformVar` in addition to `RotationVar` and `PositionVar` that retains rotation information
- Math Glyphs now behave properly when missing inputs / invalid inputs.
    - x * 0 = 0 // used to be x
    - x ^ 0 = 1 // used to be x
    - 0 ^ x = 0 // used to be x
- Improved memory overhead and reduced vector allocation
- Improved chunk lookup overhead for world-interacting glyphs by using cursors and retaining previously-derived information
- Improved interaction lookup logic to utilize existing block logic
- Removed auto-air routing so glyphs like Erode work consistently (no longer auto-finding solid blocks to erode, now will do nothing if the block is already broken)
- Improved overhead for Growth's bonemeal functionality
- Conjure no longer triggers on intangible entities (decorations)