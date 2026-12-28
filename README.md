# Bloodforge

A NeoForge 26.1.2 mod that links Hephaestus, NeoVitae, Thaumaturge and Cog & Cultivar. MIT; see `CREDITS.md` for the art.

Every feature needs only the mods it links, and has its own switch in `config/bloodforge-common.toml` or the in-game config screen. A feature that is off has no recipes or research.

## What works now
**Blood from the smeltery.** Mobs melted in a Hephaestus smeltery give Essentia Vitae at NeoVitae's own sacrifice rates: a zombie gives 100 mB a second. Blazes and magma cubes keep their own fluids, and the dragon, wither and warden give no blood. Eighteen Thaumaturge mobs have rates too, in the smeltery and for NeoVitae's rituals. JEI shows it all under Hephaestus's mob melting.

**Golems for Cog & Cultivar.** Golems need a smart head and fine arms.
- *Harvest seal* (Thaumaturge's own): picks ripe crops on farmland and trellises in place, so the plant and its genes stay. It leaves Trial Beds and running Planter Beds alone.
- *Gardener seal:* golems pull weeds, spread fertilizer, and plant empty trellises and farmland with the best seed that suits the soil. The last seed of a kind is kept.
- *Breeder seal:* golems take unknown seeds to the Assayers, stock Trial Beds with the parents of crosses their Ledger is missing, copy notes between Ledgers, and in a Planter Bed plot set to Breed plant the parents of a known cross around its frames. Children go back to the store, also from grafting frames standing on their own.

Both new seals use the Seed Vaults, chests and barrels in their area (block tag `bloodforge:golem_supplies`). Seeds in the seal's filter are left out of planting and breeding; switch the filter to a whitelist to plant or breed only those.

## Planned
- Alloys of blood, thaumium, void metal and hellforged, with tools and armour
- Links to Create, Creative Engineering and Creative Arsenal
- An item built in one long assembly line through all of them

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
- `bloodforge:hellfire_gate`: a Hellfire Forge two blocks above. `"price": {"neovitae:raw": 20}`, or `ruina`, `nihilum`, `invictus`, `vindicta`, from the gem in the forge.
- `bloodforge:pedestal`: an arcane pedestal beside the belt. `"price": {"thaumaturge:lux": 8}`, any aspects, from jars within 12 blocks.

Each takes one item in `ingredients` and up to four `results`, as in Create's pressing.

## Alloys
| Alloy | Made from | Tools | Armour |
|---|---|---|---|
| Blood Steel | steel, blood, molten blaze | hits harder at low health | hurts attackers |
| Sanguine Thaumium | thaumium, blood, molten amethyst | hits feed your network | cheaper sigils and spells |
| Auric Thaumium | thaumium, gold, purifying fluid | hurts tainted, eldritch and undead | temporary warp fades faster |
| Voidforged | void metal, hellforged, blood, molten ender | pierces armour, kills drop Spiritus and may warp | deflects |
| Primordial | Voidforged, Sanguine Thaumium, netherite, liquid experience | feeds your network and the aura, pierces | fireproof |

Made in a Hephaestus smeltery. Create's superheated mixer makes the first three as well.
