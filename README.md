# Bloodforge

A NeoForge 26.1.2 mod that links Hephaestus, NeoVitae, Thaumaturge, Create Reforged, Creative Engineering, Creative Arsenal, Cog & Cultivar, Blightworks, Tarbound, Lineshaft, Hallmarked and Creepy Crawlies. MIT; see `CREDITS.md` for the art.

Every feature needs only the mods it links, and has its own switch in `config/bloodforge-common.toml` or the in-game config screen. A feature that is off has no recipes or research. Items that can't be had without a missing mod keep their ids, so worlds keep them, but they show up in no creative tab, recipe or tag.

## What works now
**Blood from the smeltery.** Mobs melted in a Hephaestus smeltery give Essentia Vitae at NeoVitae's own sacrifice rates: a zombie gives 100 mB a second. Blazes and magma cubes keep their own fluids, and the dragon, wither and warden give no blood. Eighteen Thaumaturge mobs have rates too, in the smeltery and for NeoVitae's rituals. JEI shows it all under Hephaestus's mob melting.

**Golems for Cog & Cultivar.** Golems need a smart head and fine arms.
- *Harvest seal* (Thaumaturge's own): picks ripe crops on farmland and trellises in place, so the plant and its genes stay. It leaves Trial Beds and running Planter Beds alone.
- *Gardener seal:* golems pull weeds, spread fertilizer, and plant empty trellises and farmland with the best seed that suits the soil. The last seed of a kind is kept.
- *Breeder seal:* golems take unknown seeds to the Assayers, stock Trial Beds with the parents of crosses their Ledger is missing, copy notes between Ledgers, and in a Planter Bed plot set to Breed plant the parents of a known cross around its frames. Children go back to the store, also from grafting frames standing on their own.

Both seals use the Seed Vaults, chests and barrels in their area (block tag `bloodforge:golem_supplies`). Seeds in the seal's filter are left out of planting and breeding; switch the filter to a whitelist to plant or breed only those.

**Golem acolytes.** With an *Acolyte seal*, golems (smart head, fine arms) run the blood altars in its area out of the chests and barrels there. The filter lists the results you want, each with the number to keep in store (`*` for no limit). Golems only start what the altar has the tier and blood to finish, never reach into a working altar, and take listed results out before the altar turns them into something else.

## Advancements
A tab of its own with 31 advancements. Datapacks can use the trigger `bloodforge:deed` too, with `"conditions": {"deed": "..."}`: `melted_mob`, `spout_cast`, `quenched`, `soothed_infusion`, `rang_on_beat`, `geared_ritual`, `beat_shadow`, `beat_suit`, `eased_warp`, `opened_wing`, `lit_lantern` or `saved_by_lantern`. Machines and rituals credit everyone within 16 blocks.

## Changing the rates
Recipes are data files, so a datapack can override them:
```json
{ "type": "hephaestus:entity_melting",
  "entity": "minecraft:zombie",
  "result_id": "neovitae:essentia_vitae_source",
  "result_amount": 100,
  "damage": 2 }
```
`tools/gen_melting.py` writes them from NeoVitae's sacrifice values.

## Build
Needs JDK 25 and the jars listed in `libs/README.txt`.
```
./gradlew build
./gradlew runGameTestServer
```
The tests need those mods, and what they depend on, in `run/tests/mods`.

## Assembly line steps
Usable alone or inside `create:sequenced_assembly`, on a belt or depot. JEI shows all three.

- `bloodforge:chalk_circle`: a chalk circle drawn on the belt. `"price": {"neovitae:blood": 1000}`, paid by the network of whoever drew it. The circle stays.
- `bloodforge:hephaestus_forge`: a Forbidden & Arcanus Hephaestus Forge two blocks above. No floor needed. `"price": {"forbidden_arcanus:aureal": 500}` with `aureal`, `ectoplasm`, `blood` and `experience` from the forge, and `"tier": 3` for the lowest forge that will do.
- `bloodforge:hellfire_gate`: a Hellfire Forge two blocks above. `"price": {"neovitae:raw": 20}`, or `ruina`, `nihilum`, `invictus`, `vindicta`, from the gem in the forge.
- `bloodforge:pedestal`: an arcane pedestal beside the belt. `"price": {"thaumaturge:lux": 8}`, any aspects, from jars within 12 blocks.

Each takes one item in `ingredients` and up to four `results`, as in Create's pressing.

## Blood altar gauge
Create's goggles show a blood altar's tier, blood and capacity, how far its recipe is, and what it's missing: blood or a higher tier. Tiers count from 0, as in NeoVitae.

A Display Link on the altar shows its blood (amount, percentage or bar) or its crafting progress (percentage or bar).

## Alloys
| Alloy | Made from | Tools | Armour |
|---|---|---|---|
| Blood Steel | steel, blood, molten blaze | hits harder at low health | hurts attackers |
| Sanguine Thaumium | thaumium, blood, molten amethyst | hits feed your network | cheaper sigils and spells |
| Auric Thaumium | thaumium, gold, purifying fluid | hurts tainted, eldritch and undead | temporary warp fades faster |
| Voidforged | void metal, hellforged, blood, molten ender | pierces armour, kills drop Spiritus and may warp | deflects |
| Primordial | Voidforged, Sanguine Thaumium, netherite, liquid experience | feeds your network and the aura, pierces | fireproof |

Made in a Hephaestus smeltery. Create's superheated mixer makes the first three as well.

## The Last Lantern
Cast a frame from molten Voidforged, then run it four times through steel rod, rivet, glass pane, chalk circle, Hellfire Forge and pedestal. It works in either hand or on a Curios belt, and burns one thing at a time:

- **Blood:** outlines mobs within 24 blocks and drives NeoVitae's demons off. 2,000 mB lasts 40 minutes.
- **Vis:** shows what Goggles of Revealing show, and stops fibres, new taint seeds and the tainted biome from spreading within 24 blocks. Crawlers can still leave fibres where they walk. Use the lantern to draw vis from the aura.
- **Fuel** (diesel, biodiesel, kerosene, gasoline): the brightest light, and no monsters spawn naturally within 48 blocks.

With Amendments installed, it's held up in 3D and glows with what it burns.

A lit lantern stops one fatal blow. It loses its filling and goes out until lit again at its own source: a blood altar with 1,000 blood, an arcane pedestal with 8 Lux in jars nearby, or a lit Blaze Burner.

## Metalwork
- **Spout casting:** lay a reusable mould on a depot under a spout of molten metal and it casts once each time the last piece is taken away. Set a filter on the funnel, or it will take the mould too. A spout also fills a casting table or basin below it.
- **Blood quenching:** 100 mB of blood from a spout sets a cooling cast at once. Tool parts come out Blood-Quenched: each one adds 0.25 attack damage and 3% mining speed to the tool built from it.
- **Slate line:** melt cobblestone or stone into seared stone, cast it into a Seared Tabula, then fill it with blood and press it. It takes a quarter less blood than the altar for the first three tabulae; the second and third also need raw Spiritus from a Hellfire Forge step.

## Rites
- **Sanguine infusion:** a blood altar within 8 blocks of an infusion matrix spends 500 blood to stop each mishap before it happens.
- **Confession circle:** sneak and use a Spiritus gem on an empty chalk circle to fight your own armour with no one in it. Each win takes warp down to the next of Thaumaturge's marks (50, 25, 10, none) and costs 10 raw Spiritus. Permanent warp stays. Walking 24 blocks away ends it.
- **Tolling hour:** a ritual with a Create bell within 8 blocks ticks softly on its beat. Ring the bell on the beat and the ritual costs 20% less for a minute; ring it off the beat and it costs 20% more.
- **Trial of the empty suit:** put a whole Creative Arsenal suit on an armor stand standing in an empty chalk circle, then sneak and use a Spiritus crystal on it. For 5,000 blood from your Anima and the crystal, a copy of the suit fights you with its own set bonus. Win and the real chestplate takes the crystal's aspect: raw gives armor, ruina attack speed, nihilum attack damage, invictus health and vindicta speed. One aspect at a time.

## Eldritch wing
The eldritch key opens any standard door in NeoVitae's Endless Dungeon onto a room of Outer Lands stone: a crab nest or a guardian hall. Opening it gives everyone nearby 3 temporary warp, and the chests hold loot from both mods. One eldritch eye makes four keys at the Hellfire Forge.

## Fluids and fuel
- **Molten blaze** pumped into a Blaze Burner superheats it, 500 mB for as long as one Blaze Cake.
- **Purifying fluid** pouring from an open pipe takes 1 temporary warp every ten seconds from anyone standing in it.
- **Ichor** is distilled from blood in Creative Engineering's column and runs the diesel engine. It's stronger than ethanol and weaker than diesel.

## Suit plating
At a smithing table, a plate cast and an alloy plate strengthen a piece of any Creative Arsenal suit. The look, set bonus, wear and enchantments stay. Per piece: Blood Steel gives 0.25 attack damage, Sanguine Thaumium cheaper sigils, Auric Thaumium cheaper vis, Voidforged 0.5 toughness and Primordial half a heart.

The alloys also have aspects and a Thaumonomicon page each, under Alchemy.

## Alloy gear
Each alloy also makes a plain sword, spear, pickaxe, axe, shovel and suit of armour at a crafting table. Voidforged and Primordial take more work than netherite and match it, in mining and in armour. The other three mine what diamond mines, and their armour sits between diamond and netherite. Their Hephaestus parts follow the same split. What each does to whatever it hits, hammers included:
- **Blood Steel:** up to 35% more damage the more you're hurt.
- **Sanguine Thaumium:** pays blood into your Anima.
- **Auric Thaumium:** 30% more damage to tainted and eldritch creatures.
- **Voidforged:** kills leave Spiritus.
- **Primordial:** releases vis into the aura around you, and doesn't burn.

Each worn piece gives the bonus its plate gives a suit (see Suit plating).

## Spears and umbrellas
The alloys also make spears, as fast as a diamond spear, or a netherite one for Voidforged and Primordial. Any spear but stone turns into an umbrella spear with three wool, enchantments and all. It opens and blocks like a shield where a spear would charge. Held open, or worn on the belt with Curios, it also carries you down gently; sneak to drop. With Create, an iron umbrella spear and a wrench make a Wrenchbrella: sneak and use it in the air to swap between spear and wrench.

## Hammers
With Just Hammers, its five sizes also come in copper, blister steel (Creative Engineering), thaumium and void metal (Thaumaturge), sentient metal (NeoVitae) and the five alloys. Each has the numbers of its own mod's tools. Void hammers mend themselves and carry warp. Sentient hammers are made from iron ones in a Hellfire Forge, each size with a bigger Spiritus gem, and Spiritus strengthens them like the sentient pickaxe.

## Sawing
Off by default, with two switches:
- `saw_enchantment` puts the Sawing enchantment in loot. An axe with it takes a whole tree down like Create's saw. It isn't in the enchanting table.
- `saw_axes` gives that to every axe.

The tree pops apart from the cut upwards, and leaves that no other tree holds follow. Mangrove roots go with the last of their trunk. Where trees have grown into each other, only the one you cut falls. Sneak to cut a single block. Logs without grown leaves around them are left alone, so buildings stay. Each log wears the axe by one, but a tree never breaks it. The first block is taken by the saw as well, so other tree mods don't fell the same tree.

The block tags `bloodforge:tree_roots` and `bloodforge:tree_ground` say what counts as roots, and what trunks stand on.

## One way of digging
Just Hammers' hammers and Hephaestus's sledge hammers and excavators dig by the same rules, each in its own size:
- Blocks with contents, like chests and machines, stay.
- Everything up to hardness 5 goes along, so no ore is left in soft stone. Harder blocks go along if they're at most three times as hard as the one you hit. Obsidian beside stone stays, obsidian beside obsidian goes.
- The outline shows exactly what will go. Sneak to dig a single block.
- Each block counts as mined by you, so claims, drops and experience work as usual. Just Hammers' hammers stop before they break.
- While you hold FTB Ultimine's key, its shape is the whole dig. Before, each of its blocks set off the hammer again: its 1x2 tunnel dug 54 blocks in place of 6.

The block tag `justhammers:hammer_no_smashy` holds for all of them. The switch is `hammer_digging`.

## Loops closed
- Mobs in a Hephaestus smeltery melt into as much as the health they lose, whatever they wear (switch `melt_by_harm`).
- Hephaestus's Motherlode mastery gives no bonus ore to a tool with Silk Touch (switch `vein_bonus`).
- Forbidden & Arcanus's soulbound items come back once, and stay with you if the death is prevented (switch `soulbound`).
- Steel gears melt into one ingot in Lineshaft's Casting Vat, and three crucible recipes of Thaumaturge cost more. Both are plain data files, so a datapack can change them back.

## Alloy rounds
Pistol, magnum, rifle and heavy rounds for Creative Arsenal, pressed in a basin from plain rounds and an alloy nugget. A loaded gun takes no other tip until it's empty. Blood Steel hits up to 35% harder the more you're hurt, Sanguine Thaumium pays blood into your Anima, Auric Thaumium does 30% more to tainted and eldritch creatures, and Voidforged kills leave Spiritus.

## Blightworks, Tarbound, Lineshaft, Hallmarked, Creepy Crawlies
- **Tainted and Demon Loam:** use Tainted Goo or a raw Spiritus crystal on Blightworks loam, and it raises tainted creatures or Daemonia in the dark.
- **Blood Arbor:** fits a Grinder Head. Kills pay a quarter of their sacrifice into a blood altar within 8 blocks and leave no loot.
- **Ritual geartrain:** four of Lineshaft's glyph rings around a master ritual stone, neighbours turning opposite ways at 1:2, take a fifth off the ritual's blood.
- **Trip Hammer and Casting Vat** work the alloys.
- **Alloy inlays:** each alloy's plate is a Hallmarked inlay.
- **Weeping Seep:** also makes limestone, scoria, scorchia, wheat flour, cinder flour, seared cobble and seed meal for Tarbound's autocrafting. Add more in the `tarbound:seep_yields` data map.
- **Votive Skulls and racks** steady infusions, in matching pairs.
- **Warp bugs:** each stage of warp brings half again as many Creepy Crawlies.
- **Demiurge's Cradle** can't copy the alloys, their rounds or the Lantern (item tag `demiurges_cradle:archetype_blacklist`).

## Magic crops
Blood Meal is a fertilizer mixed from blood and bone meal. Madder Root crossed with Bonecap can give the Sanguine Lily, which yields raw Spiritus. Glowcap crossed with Lazuli Bell can give the Aura Bloom, whose petals are rich in essentia.
