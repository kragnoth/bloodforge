# Handover: 26.1.2 features on 1.21.1

Made on branch `backport-1.21.1`, from 1.0.0-beta.3. Merged into `mc1.21.1` on 2026-12-30, not released. It brings over what `mc26.1.2` got since then, up to and including sawing and the missing-mods work. Delete this file once the untested list is done.

## Left out
- Blood Arbor, ritual gears and the Lineshaft recipes: their mods, or the parts they need, aren't on 1.21.1.
- The tag for throwable spears: Creative Engineering for 1.21.1 doesn't use it.

## Different from 26.1.2
- **Spears, umbrellas and the Wrenchbrella need Vanilla Backport**, as 1.21.1 has no spears. No code or art of that mod is in here, and none may be: it's All Rights Reserved. Anything that extends its `SpearItem` stays out of classes that load without it (`AlloyGear.WithBackport`, `Umbrella`, `Wrenchbrella`).
- **Umbrella recipes** use our own type `bloodforge:remake`, a shapeless recipe that keeps the first ingredient's enchantments and wear. Create's machines ignore it by tag, because they would drop them.
- **Models:** 1.21.1 can't turn boxes freely, so held spears and umbrellas are OBJ models in `models/item/held`. After `gen_gear.py` or `gen_hammers.py`, run `tools/port.py`: it turns their output into what 1.21.1 reads.
- **Hammers:** Just Hammers makes the item properties itself here, so warp, Spiritus and fire resistance are added in `Hammers.equip`.
- **Wrenchbrella in Create:** one mixin on Registrate's `isIn` replaces the list of 26.1.2, plus three places that compare items directly.
- The Hephaestus Forge step takes `souls` where 26.1.2 has `ectoplasm`.

## Tested
- 92 of 92 game tests with every linked mod.
- A server started with 17 mixes of mods, from Bloodforge alone to all of them. Every time all 163 item ids were there, and nothing unobtainable was in a creative tab, tag or recipe.
- 19 trees grown by the game, cut with the saw, with Profet's Timber, and with both. With the saw all logs and mangrove roots went, and the neighbouring tree stayed.
- A client with every mod, photographed: items, armour, hammers, spears, umbrellas (closed, open, on the belt, drifting), the dig outline, JEI, config and advancements. Clients with only one or two of the mods start and open the creative inventory.

## Not tested
- A person playing, multiplayer, and the whole modpack.
- How the falling tree looks and sounds.
- Worlds made with beta.3, and taking a mod out of an existing world.
- Claim mods, Hephaestus axes, and modded trees.

## To build and test
- The jars in `libs/README.txt` have to be in `libs/`. The game itself doesn't need them.
- For a client, JEI needs mezz_config, and Hephaestus needs athena and Player Animation Library, in `run/client/mods`.
- `./gradlew runClientShots -Pshots=start -Ppack=<name>` only checks that a client starts with the mods in `run/<name>/mods`. It works with any mix. The other parts of `ClientShots` need all of them.
- Where Minecraft's asset server is blocked, add `-x downloadAssets` and make up `build/moddev/minecraft_assets.properties` (`asset_index=17`, `assets_root=` a folder with `indexes/17.json` holding `{"objects":{}}`).
