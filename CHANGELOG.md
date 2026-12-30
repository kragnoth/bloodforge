# Changelog

## Unreleased
- Fixed: the game didn't start with Just Hammers but without NeoVitae or Thaumaturge.
- Items whose mods are missing keep their ids, as plain stand-ins that no creative tab, recipe or tag shows. Blocks of the alloys and the loams drop themselves or dirt even then. Before, taking a mod out deleted them from the world.
- Bloodforge's creative tab is there without the alloys too. Umbrella spears had no tab before.
- With the alloys switched off, their rounds and hammers leave the creative tabs as well.
- Sawing: axes that take whole trees down, mangrove roots too. As an enchantment in loot (`saw_enchantment`) or for every axe (`saw_axes`). Both are off by default.

## 1.0.0-beta.4
- Endless resources closed:
  - Mobs in a Hephaestus smeltery melt into as much as the health they lose. Each hit paid in full before, so an armoured villager gave 20 times as much and one with Resistance V never ran out.
  - Hephaestus's Motherlode mastery gives no bonus ore to a tool with Silk Touch.
  - Creative Engineering's steel gear melts back into the one ingot it costs in Lineshaft's Casting Vat, not four.
  - Thaumaturge's crucible asks more for iron nuggets (4 metallum), gold nuggets (3 metallum, 3 desiderium) and ink (5 aqua, 5 bestia), so dissolving the result no longer pays for the next.
- Forbidden & Arcanus's soulbound items come back once after a death, not again on leaving the End, and are no longer lost when the Last Lantern or a charm prevents the death.
- With Just Hammers and Hephaestus: both mods' hammers dig by the same rules, and no longer widen FTB Ultimine's shapes.
- Spears of the five alloys. They keep their alloy's strike when thrown.
- Umbrella spears of wood, copper, iron, gold, diamond, netherite and the five alloys: a spear and three wool. Each fights like its material's spear and keeps its enchantments.
- Umbrellas open: hold use to block like a shield, instead of a spear's charge. With Curios they fit the belt and open by themselves after two blocks of falling, for a soft landing. Holding one open does the same. Sneak to drop.
- The Wrenchbrella: an iron umbrella spear and Create's wrench. Sneak and use it in the air to turn it around, point out to fight or hook out to wrench. Create takes the hook for its own wrench everywhere, except where a funnel only looks for that very item.
- Swords, pickaxes, axes, shovels and armour of the five alloys, made at a crafting table. Weapons, tools and hammers carry their alloy's strike, and each piece of armour gives the bonus its plate gives a suit.
- Blood Steel, Sanguine Thaumium and Auric Thaumium are easier to make than netherite, so their Hephaestus parts now mine what diamond mines (was netherite), and their platings have 2 toughness and no knockback resistance (was 3 and 0.1). Voidforged and Primordial keep theirs.
- With Just Hammers: hammers of copper, blister steel, thaumium, void metal, sentient metal and the five alloys, in all five sizes. Void ones mend themselves, and Spiritus strengthens sentient ones.
- A Forbidden & Arcanus Hephaestus Forge above a belt or depot is a step in Create's assembly lines, without the stone floor.
- Any assembly step can ask for blocks nearby: `"nearby": {"forbidden_arcanus:darkstone_pedestal": 4}`.

## 1.0.0-beta.3
- With Amendments, the Last Lantern is held up in 3D and glows with what it burns.

## 1.0.0-beta.2
- 31 advancements in their own tab. Each follows the switch and the mods of its feature.
- An advancement trigger for datapacks, `bloodforge:deed`, for rites and machine work that leave no item behind.

## 1.0.0-beta.1
- Mobs melted in the smeltery give Essentia Vitae.
- Sacrifice values for 18 Thaumaturge mobs.
- The Harvest seal works Cog & Cultivar crops.
- Gardener and Breeder seals.
- A switch for every feature.
- Chalk circles, Hellfire Forges and arcane pedestals are steps in Create's assembly lines.
- Five alloys, with tool parts, armour platings and traits: Blood Steel, Sanguine Thaumium, Auric Thaumium, Voidforged and Primordial.
- The Last Lantern, built in one assembly line through all six mods.
- Assembly steps check their prices when the pack loads, take a price whole or not at all, and several stations can share one spot on a line.
- Create's goggles read a blood altar, and Display Links show its blood and crafting progress.
- Golems aren't sent back by a Store seal on the same chest, put down what they hold when redstone stops their seal, and look at every plot in large fields.
- Spouts cast into moulds on depots, blood quenches cooling casts, and tabulae can be made on an assembly line.
- Three rites: sanguine infusion, the confession circle and the tolling hour.
- Trial of the empty suit and the eldritch wing.
- Molten blaze in Blaze Burners, purifying pipes, Ichor for the diesel engine and alloy plating for Arsenal suits.
- Aspects and Thaumonomicon pages for the alloys, and JEI pages for everything that happens in the world.
- Alloy rounds for Arsenal guns.
- Links to Blightworks, Tarbound, Lineshaft, Hallmarked and Creepy Crawlies, and two magic crops for Cog & Cultivar.
- Acolyte seal: golems serve blood altars.
