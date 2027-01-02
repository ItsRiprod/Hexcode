# [v0.12.6]
+ Reduced volume of elementalism across the board
+ Balanced various audio levels that were very out of line
+ Reduced the max amount of sound effects that can run at once
+ Tweaked the audio comp of several effects
+ Reworked the Ice, Lightning, and Life Elementalism particles and sounds
+ Revisited and reworked the particles for many of the existing glyphs
+ Made it so components / sigils can be added to Books and Imbuements
+ Made it so that sigil encodings render while flycasting / selecting - allowing you to customize spell aesthetics
+ Fixed various bugs with different injections to the casting flow
+ Added a plugins array to glyphs for interceptors, so external mods can 'add attributes' to already-existing glyphs (i.e. ArcaneRelays adding compat with Interact)
+ Added **Converge** - a new T4 Void glyph that does damage for to every entity in the area for every entity in the area
+ Reworked L3 Elementalism Void to be **Vortex** - a DOT area that explodes at the end
+ Rebalanced the progression curve of various elements. Parallel ice is more expensive, tweaked lightning charge curve, etc

# [v0.12.5]
+ Added folders
+ Changes glyph slot icons

# [v0.12.4]
+ Added "Radius" slot to area to make it easier to use
+ Collapsed projectile and area slots into folders
+ Added the ability to use folders in Components
+ Fixed several bugs
+ Prevented Fire from destorying blocks at tier 3
+ Fixed an accumulation bug
+ Fixed an off-by-one-tick bug with Delay when doing advanced timings (applied to all constructs)
+ Various other small improvements and QOL fixes
+ Greatly improved performance while crafting by preventing a tree rebuild every tick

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