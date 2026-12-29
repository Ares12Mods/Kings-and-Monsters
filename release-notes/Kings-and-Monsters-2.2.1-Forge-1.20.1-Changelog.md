# Kings & Monsters 2.2.1

The last big Ogre Tribe update for a while, for Minecraft 1.20.1 (Forge).

**Back up your world before updating.**

## Guilds

Guilds come from our new mod, **Ares Guilds**, which Kings & Monsters now requires (get the 1.20.1 Forge version). It also works on its own.

- Team up in guilds of up to 5 players. Press **P** to open the guild menu, or use `/guild`.
- Name your guild, pick its colour, and invite or remove members. Member names and chat show the guild colour.
- `/g` sends a message to your guild only.
- Guild members can't hurt each other, including through projectiles, pets, boars and summoned ogres.

## Quests

- Hunting quests share kills with members within 64 blocks who helped. Teeth and coins are split; experience and favor are not.
- When a member takes a quest, those nearby can join it with one click.
- Kills by your pets and tamed Mudsnout Boars now count toward your hunting quests.
- The King's Vindicator, Piglin Brute and Evoker errands now also reward 1 Golden Ogre Tooth.
- After you finish one of the King's big errands, he offers no other big one for 25 minutes. His other errands stay open.
- The King and captains now show a countdown until your next quest, and the King shows one for his next great quest.
- The quest box takes your guild's colour.

## Peace, favor and theft

- **Gold Coins are now Bog Iron Coins**, with new art.
- A coin now buys **15 minutes** of passage (was 10) and gives **5 favor**.
- Coins can no longer be traded in for favor. The King takes only sealed **Tribute Bundles** (30 favor each) as tribute.
- The first ogre you pay now stops to talk, and points you to the captain or the King for work.
- Ogre spawners stay quiet while you are at peace with the Tribe.
- A paid toll, and the Tribe's anger at you for hitting one of them, are now remembered when you leave the world and rejoin.
- You may look inside the Tribe's chests and barrels. **Taking from them, or breaking a full one, is theft**: your peace ends, favor drops and nearby ogres attack.

## Ogre Merchant

- Stays about 60 minutes (was 40) and no longer disappears just because you wandered off.
- The Rattlebone Ring now costs 10 diamonds (was 5) plus the same gold. The Warcaller Bell now costs 10 diamonds and 5 Bog Iron Coins.
- The Ogre Hookblade now costs 30 gold ingots and 10 Bog Iron Coins, and the Bog Eye Charm 15 gold ingots and 5 diamonds.
- The King's Tribute Bundle now also costs 1 Bog Iron Coin.
- Merchant prices rise up to 15% as the ogres get angrier, and are 10% lower once they have made peace with you.
- Kill a Merchant and they visit you far less often, and future ones keep their distance from you.
- A coin in hand now opens trade like any other click.
- Buys a Bogfang for 1 Golden Ogre Tooth.
- Plays his idle sound less often.

## The Ogre King

- Sells books of **Barbed**, **Heavy Throw**, **Tyrant** and the new **Thickhide**, restocked daily.
- His books cost 2 Golden Ogre Teeth each, plus 3 Bog Iron Coins (Barbed) or 4, 6 and 8 diamonds (Heavy Throw, Tyrant, Thickhide).
- The **Timber** enchantment and its axe have been removed.
- Royal Trials now reset 5 minutes after everyone leaves (was 2 minutes), or at once if the last player dies.
- Attacking the King while he holds court now counts as a challenge.
- No longer sleeps or blocks talking because of an abandoned trial.
- Attacks more often in his second phase.
- Can no longer summon or roar twice in quick succession; there are at least 30 seconds between two of the same.
- His slams, club head thrust and roar effects now line up better with his animations, and his one-handed slams hit where his fist lands.

## Enchantments

- **New: Lunge** (Hunter's Spear, levels I to III). Attacking throws you forward, at a cost of hunger and durability. With Vanilla Backport installed, the spear uses that mod's Lunge instead.
- **New: Thickhide** (armor, levels I to III). Cuts 0.6 damage per level, per piece, from creature attacks, up to 70% of a hit. Fire and explosions are not reduced. Can't be combined with the Protection enchantments.
- **Barbed**, **Heavy Throw** and **Tyrant** now come from the Tribe: the King, ogre camp chests and ogre loot.
- **Tyrant** no longer appears at the enchanting table. **Bogburst** now does.
- Kings & Monsters enchanted books now describe what they do. This can be turned off in the client config.

## Mudsnout Boars

- **New: Iron Trotter Shoes.** A shod boar gets 1 armor and 5% speed, climbs two-block ledges and walks on powder snow.
- Tamed boars gradually break into a run to catch up with you.
- The Boar Calling Horn now recalls your boar from **any distance**.
- Breeding now works with any food they eat.
- Feet now step to the ground beneath them, with new charge dust and better grazing effects and sounds.
- The headbutt hit and sound now land sooner.
- Boars avoid walking and charging into fire.
- Wild boars are more common, as are mud wallows.

## Ogres

- Ogres now tear through leaves in a fight instead of getting stuck under trees.
- Ogres avoid running into campfires and other fire.
- The Fort's tower archers now accept coins and favor like other ogres.
- Improved Grunt models.

## Loot and drops

- Ogres no longer drop gold. They can drop **Bog Iron Nuggets** (40% chance, 1 to 2). Nine make a Bog Iron Ingot.
- Brutes can drop a Bog Iron Ingot (50% chance).
- Bogsteel Gauntlets now slow attacks by 10%.
- Trappers can drop 1 to 2 Blackhide Leather (50% chance).
- Ogre tribute chests always hold 1 to 2 coins and no longer hold Golden Ogre Teeth.
- Coins are now a rare find in world chests, including ancient cities, end cities, nether fortresses and bastions. Quests are the main way to earn them.
- Ogre camp, quarry and Fort chests can hold enchanted books.
- Smaller stacks in abandoned camps.

## World generation

- Ogre Forts, Outposts and camps now keep well away from each other.
- Trees no longer grow against our structures, so there are no more half-cut trees or stray leaves around them.
- The ground below the King's Fort falls away more naturally, without the level stepped shelves.
- Ogre camps and outposts are easier to find, by also checking level ground near each spot. Abandoned camps stay much rarer than outposts.
- The King's Quarry can now generate in any swamp, not only near a King's Fort, at about 5,000 blocks from spawn on average.
- The King's Fort now averages about 4,500 blocks from spawn, with less swing between worlds.
- In existing worlds, Forts in unexplored land will be in new places. Forts already generated stay put.
- Trapper Huts and their Boar Traps are much more common.
- Mud Wallows are far more common, and can sit near other structures.
- Ogre sites of the same kind keep at least about 1,000 blocks apart, and quarries about 2,000.
- Much faster structure searching (/locate and maps), with far less freezing.
- Camps and Outposts sit better on the ground, with fewer floating over water or slopes.
- The Ogre King's sleeping Z now rises clear of his crown before it forms.

## Mod compatibility

None of these mods are required.

### Wildscapes and No Man's Land

- Fixed: with Wildscapes installed, almost none of our structures could generate and searching for the King's Fort froze the game. Wildscapes villages and witch camps, and No Man's Land ruins, now step aside instead of building against our structures.
- Their plants and floating bits are cleared from our structures.
- No Man's Land boulders and rock pillars no longer appear inside or against our structures.
- Our structures now also appear in No Man's Land's swamps and prairies, so they stay as common as before.
- Mudsnout Boars and mud wallows also appear in No Man's Land's prairie and lavender field.
- New errands for the King with **Wildscapes** installed: slay the Witches' Abomination, or five Illusioners.

### Better Combat and Vanilla Backport

- With Better Combat, the Hunter's Spear and Vanilla Backport's spears behave as they do without it.
- To have Better Combat drive these spears instead, set `betterCombatSpearAnimation` to true in `kingsandmonsters-server.toml` and restart. Servers and players should use the same value.
- With Vanilla Backport, the Hunter's Spear keeps its own stab and uses that mod's Lunge.
- With Better Combat and Vanilla Backport together, that mod's spears work fully again, Lunge and charge included.

### Farmer's Delight

- The Skinning and Trapper Knives work on the Cutting Board, Toad Stew and Bone Broth can be made in the Cooking Pot, and Mudsnout Haunch cuts into bacon. Bone Broth and Toad Stew give Comfort, and Ironbelly Stew and the Haunch Platter give Nourishment.

### Other mods

- With Jade, Bog Poles and young boars show how long until they grow up.
- Fixed Mud Wallows, camps and outposts often failing to generate under mods that add large cave biomes.

## Other changes

- One **Ogre Kingdom** creative tab.
- The Compendium has been rewritten to be shorter and clearer, and the Bog Toad and Bog Pole pictures fit their pages.
- The bog iron blocks in the Fort and Outposts are now gold blocks, apart from one ore block in the Fort.
- Bog Iron Armor is now slightly weaker than diamond until Unyielding activates (19 armor, less toughness, no knockback resistance). Unyielding gives more toughness, so it still beats diamond while active.
- The Hunter's Spear now fights like a vanilla spear: a stab pierces everything in line from 2 to 4.5 blocks, and it can take **Lunge**. Right-click still throws it. The spear stab and Lunge are based on [Vanilla Backport](https://github.com/ItsBlackGear/VanillaBackport) by BlackGear.
- Brute Heart now also makes you look 5% bigger. Your hitbox does not change.
- Bog Toads tilt as they swim up and down, and rest low at the surface.
- Bog Poles grow up three times faster.
- Bog Toads can no longer bite players up a tree or on a roof.
- Bleeding damage now takes absorption hearts first.
- Stabbing with the Hunter's Spear costs 1 durability for each target hit.
- The Hunter's Spear can be repaired with Bog Iron Ingots.
- New setting `structureDiscoveryPopups` chooses which structures show the discovery pop-up: `OWN_STRUCTURES` (our Forts and Outposts, the default), `ALL_STRUCTURES` (vanilla and modded ones too) or `OFF`.
- The config files are regrouped into clearly named sections with plain descriptions. Your existing settings carry over, and the old file is kept beside it.
- The Compendium has a new opening sound.
- Clearer, shorter tooltips, and new advancement icons.

## Fixes

- Fixed flickering and outlines on ogre ears.
- Ogre attacks now play to the end, so arms no longer snap back after a swing.
- Smoother starts to ogre attacks.
- You no longer eat the food you feed your boar.
- You no longer get a second Compendium after dying and rejoining.
- A Fort Map bought from the Merchant no longer restocks when the world reloads.
- The Trapper Knife now gives Fresh Meat, like the Skinning Knife.
