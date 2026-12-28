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
