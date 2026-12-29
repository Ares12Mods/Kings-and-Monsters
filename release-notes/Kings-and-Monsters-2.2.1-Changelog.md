# Kings & Monsters 2.2.1

Fixes for 2.2.0, for Minecraft 1.21.1 (NeoForge).

## Changes

- **New setting:** `structureDiscoveryPopups` in `kingsandmonsters-server.toml` chooses which structures show the discovery pop-up: `OWN_STRUCTURES` (our Forts and Outposts, the default), `ALL_STRUCTURES` (vanilla and modded ones too) or `OFF`.
- Stabbing with the Hunter's Spear now costs 1 durability for each target hit, like other spears.

## Fixes

- Ogre attacks now play to the end, so arms no longer snap back after a swing.
- A paid toll is now remembered when you leave the world and rejoin, for the rest of its 15 minutes.
- Leaving and rejoining no longer clears the Tribe's anger at you for hitting one of them.
