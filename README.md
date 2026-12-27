# Bloodforge

A NeoForge 26.1.2 mod that ties Hephaestus, NeoVitae and Thaumaturge together. MIT.

Every link is optional: it switches on when the mods it needs are installed.

## What works now
**Blood from the smeltery.** Mobs melted in a Hephaestus smeltery give Essentia Vitae at NeoVitae's own sacrifice rates: a zombie gives 100 mB a second. Blazes and magma cubes keep their own fluids, and the dragon, wither and warden give no blood. Eighteen Thaumaturge mobs have rates too, in the smeltery and for NeoVitae's rituals. JEI shows it all under Hephaestus's mob melting.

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
