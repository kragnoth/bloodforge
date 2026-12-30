# Handover: sawing and missing mods

Branched from 1.0.0-beta.4 (`478e9fb`). Merged into `mc26.1.2` on 2026-12-30, not released. Delete this file once the untested list below is done.

## What changed
- **Crash without NeoVitae or Thaumaturge:** `metal/Hammers.java`. A method that returns `new SentientHammer(..)` as a `HammerItem` makes Java load that class, and NeoVitae with it, as soon as `Hammers` loads. Those two now sit in nested classes. Mind this for any class that extends another mod's: an `available()` check around the call isn't enough.
- **Hidden stand-ins:** `Resting.java` registers a plain item or block, last of all, for each id in its lists that nothing else registered. `TagLoaderMixin` keeps those out of tags. **A new item that needs another mod has to be added to the lists there.** Fluids, their blocks and `lantern_glow` have no stand-ins.
- **Creative tab:** moved from `Alloys` to `Tab.java`, so it exists without Hephaestus.
- **Sawing:** `tree/Tree.java` works out what falls, `tree/Saw.java` takes it down. Switches `SAW_ENCHANTMENT` and `SAW_AXES`, the first ones that are off by default. The enchantment is always registered, or axes that have it would be lost; `Resting.leaveOut` and `Saw` hide it while it's off.

## Tested
- 92 of 92 game tests with every linked mod, 9 of them new (`SawTests`). They ran against Cog & Cultivar 0.2.30, with the two calls below adapted in a throwaway copy.
- A server started with 13 mixes of mods, from Bloodforge alone to all of them, and with each of Hephaestus, NeoVitae, Thaumaturge and Create left out. Every time all 164 item ids were there, and no stand-in was in a creative tab, a tag or a recipe.
- Trees grown by the game, cut on a server with and without Profet's Timber: 40 single mangroves, and oak, birch, dark oak, acacia, cherry, large spruce, large jungle and crimson. All logs and roots went, and as many logs dropped as had stood. A few mangrove leaves are left to decay as usual. With two mangroves grown together, part of the wood and roots stayed for the other one. A cut takes 1 to 6 ms, the first one after a start up to 20.
- A server stopped halfway through a fall leaves no half tree.

## Not tested
- A real client: how the fall looks and sounds, JEI, and the creative tab on screen. The tabs were built on the server.
- A real player, and the whole modpack.
- Taking a mod out of an existing world.
- Claims: each log asks the break event first, but no claim mod was there.
- Hephaestus axes, and modded trees.

## To build and test
- All jars in `libs/README.txt` have to be in `libs/`, or it doesn't compile. The game itself doesn't need them.
- Two test files call `FieldPlanting.plant` as Cog & Cultivar 0.2.40 has it. With 0.2.30 `compileGametestJava` fails; use the newer jar.
- Where Minecraft's asset server is blocked: `./gradlew runGameTestServer -x downloadAssets`, with a made-up `build/moddev/minecraft_assets.properties` (`asset_index=30`, `assets_root=` any folder).

## Left to do
- Look at it in a client.
- Kragnoth may still want a sound for the fall. Don't take Timber's: its licence reserves all rights.
- Fungi drop their caps with the stem, but nothing tells a grown cap from a placed one.
