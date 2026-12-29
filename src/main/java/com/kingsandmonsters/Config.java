package com.kingsandmonsters;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server-authoritative configuration for Kings and Monsters.
 *
 * <p>Sections are named for what players look for; field names stay stable for callers inside the mod.</p>
 */
public final class Config {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_ATTACK_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_MOVEMENT_SPEED;
    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_FOLLOW_RANGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_ARMOR;
    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_ATTACK_KNOCKBACK;
    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_STEP_HEIGHT;
    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_SAFE_FALL_DISTANCE;

    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_CAPTAIN_MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue OGRE_GRUNT_CAPTAIN_ARMOR;

    public static final ForgeConfigSpec.DoubleValue OGRE_ARCHER_MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue OGRE_ARCHER_MELEE_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_ARCHER_ARROW_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_ARCHER_MOVEMENT_SPEED;
    public static final ForgeConfigSpec.DoubleValue OGRE_ARCHER_FOLLOW_RANGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_ARCHER_ARMOR;

    public static final ForgeConfigSpec.DoubleValue OGRE_GUARD_MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue OGRE_GUARD_MELEE_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_GUARD_SPEAR_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_GUARD_MOVEMENT_SPEED;
    public static final ForgeConfigSpec.DoubleValue OGRE_GUARD_FOLLOW_RANGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_GUARD_ARMOR;

    public static final ForgeConfigSpec.DoubleValue OGRE_MAGE_MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue OGRE_MAGE_ATTACK_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_MAGE_MOVEMENT_SPEED;
    public static final ForgeConfigSpec.DoubleValue OGRE_MAGE_FOLLOW_RANGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_MAGE_ARMOR;

    public static final ForgeConfigSpec.DoubleValue OGRE_BRUTE_MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue OGRE_BRUTE_ATTACK_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_BRUTE_MOVEMENT_SPEED;
    public static final ForgeConfigSpec.DoubleValue OGRE_BRUTE_FOLLOW_RANGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_BRUTE_ARMOR;

    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_MAX_HEALTH;
    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_ATTACK_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_MOVEMENT_SPEED;
    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_FOLLOW_RANGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_ARMOR;
    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_PULL_OUT_BONUS_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_CLUB_UPSWING_BONUS_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_CLUB_DOUBLE_OVERHEAD_BONUS_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue OGRE_LORD_SINGLE_OVERHEAD_BONUS_DAMAGE;

    public static final ForgeConfigSpec.IntValue CRIPPLED_BITE_DURATION_TICKS;
    public static final ForgeConfigSpec.IntValue CRIPPLED_SPEAR_DURATION_TICKS;
    public static final ForgeConfigSpec.DoubleValue HUNTERS_SPEAR_CRIPPLE_CHANCE;
    public static final ForgeConfigSpec.IntValue DAZED_HEAVY_ATTACK_DURATION_TICKS;
    public static final ForgeConfigSpec.DoubleValue HEAVY_THROW_DAMAGE_PER_LEVEL;
    public static final ForgeConfigSpec.DoubleValue HEAVY_THROW_KNOCKBACK_PER_LEVEL;
    public static final ForgeConfigSpec.DoubleValue HEAVY_THROW_SPEED_PENALTY_PER_LEVEL;
    public static final ForgeConfigSpec.DoubleValue TYRANT_SEARCH_RADIUS;
    public static final ForgeConfigSpec.IntValue CROWN_ARMY_DURATION_SECONDS;
    public static final ForgeConfigSpec.IntValue CROWN_ARMY_COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.DoubleValue GLANCING_BLOW_CHANCE;
    public static final ForgeConfigSpec.IntValue GLANCING_BLOW_COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.DoubleValue OGRE_GLANCING_BLOW_CHANCE;

    public static final ForgeConfigSpec.IntValue TRIBUTE_MAX_ANGER;
    public static final ForgeConfigSpec.IntValue TRIBUTE_CHEST_ANGER_DELTA;
    public static final ForgeConfigSpec.IntValue TRIBUTE_CAMP_KILL_ANGER;
    public static final ForgeConfigSpec.IntValue TRIBUTE_CAMP_KILL_RADIUS;
    public static final ForgeConfigSpec.DoubleValue TRIBUTE_PATROL_CHANCE;
    public static final ForgeConfigSpec.IntValue ANGER_DECAY_INTERVAL_TICKS;
    public static final ForgeConfigSpec.IntValue ANGER_HUD_RADIUS;
    public static final ForgeConfigSpec.IntValue TRIBUTE_BASELINE_ANGER;
    public static final ForgeConfigSpec.IntValue TRIBUTE_APPEASED_FAVOR;
    public static final ForgeConfigSpec.IntValue TRIBUTE_TRADE_FAVOR;
    public static final ForgeConfigSpec.IntValue TRIBUTE_DUEL_FAVOR;
    public static final ForgeConfigSpec.IntValue TRIBUTE_DUEL_COOLDOWN_MINUTES;
    public static final ForgeConfigSpec.DoubleValue SWAMP_OUTPOST_FORT_MAP_CHANCE;
    public static final ForgeConfigSpec.BooleanValue CARTOGRAPHER_FORT_MAP_ENABLED;
    public static final ForgeConfigSpec.IntValue CARTOGRAPHER_FORT_MAP_PRICE;
    public static final ForgeConfigSpec.IntValue CARTOGRAPHER_FORT_MAP_LEVEL;

    public static final ForgeConfigSpec.BooleanValue SHOW_CAPTAIN_NAMETAGS;
    public static final ForgeConfigSpec.BooleanValue GIVE_COMPENDIUM_ON_JOIN;
    public static final ForgeConfigSpec.BooleanValue BETTER_COMBAT_SPEAR;

    public static final ForgeConfigSpec.BooleanValue PATROLS_ENABLED;
    public static final ForgeConfigSpec.IntValue PATROL_CHECK_INTERVAL_TICKS;
    public static final ForgeConfigSpec.IntValue PATROL_MIN_COOLDOWN_TICKS;
    public static final ForgeConfigSpec.IntValue PATROL_MAX_COOLDOWN_TICKS;
    public static final ForgeConfigSpec.IntValue PATROL_PLAYER_SEARCH_RADIUS;
    public static final ForgeConfigSpec.IntValue PATROL_MIN_SPAWN_DISTANCE;
    public static final ForgeConfigSpec.IntValue PATROL_MAX_SPAWN_DISTANCE;

    static final ForgeConfigSpec SPEC;
    /** Where each setting sat before 2.2.0, so existing files keep their values. */
    static final Map<ForgeConfigSpec.ConfigValue<?>, String> LEGACY = new LinkedHashMap<>();

    public enum DiscoveryPopups {
        OWN_STRUCTURES, ALL_STRUCTURES, OFF
    }

    public static final ForgeConfigSpec.EnumValue<DiscoveryPopups> DISCOVERY_POPUPS;

    static {
        BUILDER.comment("Everyday options.").push("General");
        GIVE_COMPENDIUM_ON_JOIN = BUILDER.comment("Give each player the Compendium guide book when they first join (needs Patchouli).")
                .define("giveOnFirstJoin", true);
        SHOW_CAPTAIN_NAMETAGS = BUILDER.comment("Show name tags over Ogre Brutes, Ogre Mages and Grunt Captains.")
                .define("showCaptainNametags", true);
        DISCOVERY_POPUPS = BUILDER.comment("The pop-up on finding a structure. OWN_STRUCTURES: only Kings and Monsters' Forts and Outposts.",
                        "ALL_STRUCTURES: also every vanilla and modded structure you walk into. OFF: none.")
                .defineEnum("structureDiscoveryPopups", DiscoveryPopups.OWN_STRUCTURES);
        BUILDER.pop();

        BUILDER.comment("Only matters with Better Combat installed. Restart to apply; servers and players should match.").push("Better Combat");
        BETTER_COMBAT_SPEAR = BUILDER.comment("true: Better Combat drives spears (its hold, animations and sounds). false: spears behave as they do without it.")
                .define("betterCombatSpearAnimation", false);
        BUILDER.pop();

        BUILDER.comment("The boss. Health is in half hearts, so 400 is 200 hearts.").push("Ogre King");
        OGRE_LORD_MAX_HEALTH = BUILDER.comment("Health.")
                .defineInRange("maxHealth", 400.0, 1.0, 1000.0);
        OGRE_LORD_ATTACK_DAMAGE = BUILDER.comment("Base melee damage.")
                .defineInRange("attackDamage", 18.0, 0.0, 100.0);
        OGRE_LORD_ARMOR = BUILDER.comment("Armor points.")
                .defineInRange("baseArmor", 20.0, 0.0, 50.0);
        OGRE_LORD_MOVEMENT_SPEED = BUILDER.comment("Walking speed.")
                .defineInRange("movementSpeed", 0.30, 0.0, 1.0);
        OGRE_LORD_FOLLOW_RANGE = BUILDER.comment("How many blocks away he notices targets.")
                .defineInRange("followRange", 34.0, 1.0, 128.0);
        OGRE_LORD_PULL_OUT_BONUS_DAMAGE = BUILDER.comment("Extra damage for the club swing that starts his second phase.")
                .defineInRange("pullOutBonusDamage", 10.0, 0.0, 100.0);
        OGRE_LORD_CLUB_UPSWING_BONUS_DAMAGE = BUILDER.comment("Extra damage for the second phase club upswing.")
                .defineInRange("clubUpswingBonusDamage", 10.0, 0.0, 100.0);
        OGRE_LORD_CLUB_DOUBLE_OVERHEAD_BONUS_DAMAGE = BUILDER.comment("Extra damage for the club double overhead.")
                .defineInRange("clubDoubleOverheadBonusDamage", 10.0, 0.0, 100.0);
        OGRE_LORD_SINGLE_OVERHEAD_BONUS_DAMAGE = BUILDER.comment("Extra damage for the single overhead slam.")
                .defineInRange("singleOverheadBonusDamage", 10.0, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.comment("Health, damage and senses of the Tribe.").push("Ogres");
        BUILDER.push("Grunt");
        OGRE_GRUNT_MAX_HEALTH = BUILDER.comment("Health.")
                .defineInRange("maxHealth", 60.0, 1.0, 200.0);
        OGRE_GRUNT_ATTACK_DAMAGE = BUILDER.comment("Base melee damage.")
                .defineInRange("attackDamage", 10.5, 0.0, 100.0);
        OGRE_GRUNT_ARMOR = BUILDER.comment("Armor points.")
                .defineInRange("armor", 8.0, 0.0, 30.0);
        OGRE_GRUNT_MOVEMENT_SPEED = BUILDER.comment("Walking speed.")
                .defineInRange("movementSpeed", 0.2772, 0.0, 1.0);
        OGRE_GRUNT_FOLLOW_RANGE = BUILDER.comment("How many blocks away it notices targets.")
                .defineInRange("followRange", 30.0, 1.0, 128.0);
        OGRE_GRUNT_ATTACK_KNOCKBACK = BUILDER.comment("Melee knockback strength.")
                .defineInRange("attackKnockback", 0.9, 0.0, 10.0);
        OGRE_GRUNT_STEP_HEIGHT = BUILDER.comment("How high it steps while walking, in blocks.")
                .defineInRange("stepHeight", 1.0, 0.0, 2.0);
        OGRE_GRUNT_SAFE_FALL_DISTANCE = BUILDER.comment("How far down it will walk off a ledge, in blocks.")
                .defineInRange("safeFallDistance", 4.0, 0.0, 16.0);
        BUILDER.pop();
        BUILDER.push("Grunt Captain");
        OGRE_GRUNT_CAPTAIN_MAX_HEALTH = BUILDER.comment("Health.")
                .defineInRange("maxHealth", 100.0, 1.0, 300.0);
        OGRE_GRUNT_CAPTAIN_ARMOR = BUILDER.comment("Armor points.")
                .defineInRange("baseArmor", 15.0, 0.0, 40.0);
        BUILDER.pop();
        BUILDER.push("Archer");
        OGRE_ARCHER_MAX_HEALTH = BUILDER.comment("Health.")
                .defineInRange("maxHealth", 50.0, 1.0, 200.0);
        OGRE_ARCHER_ARROW_DAMAGE = BUILDER.comment("Arrow damage before bow bonuses.")
                .defineInRange("arrowDamage", 11.0, 0.0, 100.0);
        OGRE_ARCHER_MELEE_DAMAGE = BUILDER.comment("Punch damage.")
                .defineInRange("meleeDamage", 5.0, 0.0, 100.0);
        OGRE_ARCHER_ARMOR = BUILDER.comment("Armor points.")
                .defineInRange("armor", 6.0, 0.0, 30.0);
        OGRE_ARCHER_MOVEMENT_SPEED = BUILDER.comment("Walking speed.")
                .defineInRange("movementSpeed", 0.288, 0.0, 1.0);
        OGRE_ARCHER_FOLLOW_RANGE = BUILDER.comment("How many blocks away it notices targets.")
                .defineInRange("followRange", 34.0, 1.0, 128.0);
        BUILDER.pop();
        BUILDER.push("Guard");
        OGRE_GUARD_MAX_HEALTH = BUILDER.comment("Health.")
                .defineInRange("maxHealth", 70.0, 1.0, 250.0);
        OGRE_GUARD_SPEAR_DAMAGE = BUILDER.comment("Thrown spear damage.")
                .defineInRange("spearDamage", 10.0, 0.0, 100.0);
        OGRE_GUARD_MELEE_DAMAGE = BUILDER.comment("Punch damage.")
                .defineInRange("meleeDamage", 5.0, 0.0, 100.0);
        OGRE_GUARD_ARMOR = BUILDER.comment("Armor points.")
                .defineInRange("armor", 15.0, 0.0, 40.0);
        OGRE_GUARD_MOVEMENT_SPEED = BUILDER.comment("Walking speed.")
                .defineInRange("movementSpeed", 0.275, 0.0, 1.0);
        OGRE_GUARD_FOLLOW_RANGE = BUILDER.comment("How many blocks away it notices targets.")
                .defineInRange("followRange", 34.0, 1.0, 128.0);
        BUILDER.pop();
        BUILDER.push("Mage");
        OGRE_MAGE_MAX_HEALTH = BUILDER.comment("Health.")
                .defineInRange("maxHealth", 100.0, 1.0, 200.0);
        OGRE_MAGE_ATTACK_DAMAGE = BUILDER.comment("Base melee damage.")
                .defineInRange("attackDamage", 6.0, 0.0, 100.0);
        OGRE_MAGE_ARMOR = BUILDER.comment("Armor points.")
                .defineInRange("armor", 12.0, 0.0, 30.0);
        OGRE_MAGE_MOVEMENT_SPEED = BUILDER.comment("Walking speed.")
                .defineInRange("movementSpeed", 0.189, 0.0, 1.0);
        OGRE_MAGE_FOLLOW_RANGE = BUILDER.comment("How many blocks away it notices targets.")
                .defineInRange("followRange", 30.0, 1.0, 128.0);
        BUILDER.pop();
        BUILDER.push("Brute");
        OGRE_BRUTE_MAX_HEALTH = BUILDER.comment("Health.")
                .defineInRange("maxHealth", 150.0, 1.0, 500.0);
        OGRE_BRUTE_ATTACK_DAMAGE = BUILDER.comment("Base melee damage.")
                .defineInRange("attackDamage", 11.0, 0.0, 100.0);
        OGRE_BRUTE_ARMOR = BUILDER.comment("Armor points.")
                .defineInRange("baseArmor", 18.0, 0.0, 40.0);
        OGRE_BRUTE_MOVEMENT_SPEED = BUILDER.comment("Walking speed.")
                .defineInRange("movementSpeed", 0.325, 0.0, 1.0);
        OGRE_BRUTE_FOLLOW_RANGE = BUILDER.comment("How many blocks away it notices targets.")
                .defineInRange("followRange", 30.0, 1.0, 128.0);
        BUILDER.pop();
        BUILDER.pop();

        BUILDER.comment("The Tribe's shared anger. Higher anger means stronger patrols and higher Merchant prices.").push("Anger");
        TRIBUTE_CHEST_ANGER_DELTA = BUILDER.comment("Anger added for stealing from a tribute chest.")
                .defineInRange("tributeChestAngerDelta", 10, 0, 100);
        TRIBUTE_CAMP_KILL_ANGER = BUILDER.comment("Anger added for killing an ogre at its camp.")
                .defineInRange("campKillAnger", 1, 0, 100);
        TRIBUTE_CAMP_KILL_RADIUS = BUILDER.comment("How close to a camp, in blocks, a kill counts.")
                .defineInRange("campKillRadius", 64, 16, 256);
        TRIBUTE_MAX_ANGER = BUILDER.comment("The most anger the Tribe can hold.")
                .defineInRange("maxAnger", 30, 1, 30);
        TRIBUTE_BASELINE_ANGER = BUILDER.comment("The lowest the Tribe calms down to on its own. 0 lets it cool off completely.")
                .defineInRange("baselineAnger", 10, 0, 14);
        ANGER_DECAY_INTERVAL_TICKS = BUILDER.comment("Ticks for anger to drop by 1. 20 ticks = 1 second; 48000 = 2 in-game days.")
                .defineInRange("angerDecayIntervalTicks", 48000, 1200, 1728000);
        ANGER_HUD_RADIUS = BUILDER.comment("How close to a camp, in blocks, the anger bar shows.")
                .defineInRange("angerHudRadius", 80, 16, 512);
        BUILDER.pop();

        BUILDER.comment("Each player's own reputation, from 0 to 100.").push("Favor");
        TRIBUTE_APPEASED_FAVOR = BUILDER.comment("Favor for peace: patrols and ogres leave you alone and the Ogre King will trade.")
                .defineInRange("appeasedFavor", 50, 1, 100);
        TRIBUTE_TRADE_FAVOR = BUILDER.comment("Favor needed before the Ogre King will trade.")
                .defineInRange("tradeFavor", 80, 1, 100);
        TRIBUTE_DUEL_FAVOR = BUILDER.comment("Favor needed to duel the Ogre King one on one.")
                .defineInRange("duelFavor", 100, 1, 100);
        TRIBUTE_DUEL_COOLDOWN_MINUTES = BUILDER.comment("Minutes before you can duel him again. 0 = no wait.")
                .defineInRange("duelCooldownMinutes", 10, 0, 1440);
        BUILDER.pop();

        BUILDER.comment("Ogres sent after players by an angry camp.").push("Patrols");
        PATROLS_ENABLED = BUILDER.comment("Turn patrols on or off.")
                .define("enabled", true);
        TRIBUTE_PATROL_CHANCE = BUILDER.comment("Chance that a theft sends a patrol later. 0.20 = 20%.")
                .defineInRange("tributePatrolChance", 0.20, 0.0, 1.0);
        PATROL_MIN_COOLDOWN_TICKS = BUILDER.comment("Shortest wait between patrols, in ticks (48000 = 40 minutes).")
                .defineInRange("patrolMinCooldownTicks", 48000, 200, 72000);
        PATROL_MAX_COOLDOWN_TICKS = BUILDER.comment("Longest wait between patrols, in ticks (72000 = 60 minutes).")
                .defineInRange("patrolMaxCooldownTicks", 72000, 200, 72000);
        PATROL_CHECK_INTERVAL_TICKS = BUILDER.comment("How often camps consider sending one, in ticks.")
                .defineInRange("checkIntervalTicks", 200, 20, 12000);
        PATROL_PLAYER_SEARCH_RADIUS = BUILDER.comment("How far from a camp, in blocks, players can be hunted.")
                .defineInRange("playerSearchRadius", 160, 32, 1024);
        PATROL_MIN_SPAWN_DISTANCE = BUILDER.comment("Closest a patrol appears to its target, in blocks.")
                .defineInRange("minSpawnDistance", 28, 8, 128);
        PATROL_MAX_SPAWN_DISTANCE = BUILDER.comment("Farthest a patrol appears from its target, in blocks.")
                .defineInRange("maxSpawnDistance", 48, 8, 192);
        BUILDER.pop();

        BUILDER.comment("Player gear.").push("Weapons and Armor");
        HUNTERS_SPEAR_CRIPPLE_CHANCE = BUILDER.comment("Chance a thrown Hunter's Spear cripples. 0.25 = 25%.")
                .defineInRange("huntersSpearCrippleChance", 0.25, 0.0, 1.0);
        CRIPPLED_SPEAR_DURATION_TICKS = BUILDER.comment("How long that lasts, in ticks (20 = 1 second).")
                .defineInRange("crippledSpearDurationTicks", 100, 1, 1200);
        CROWN_ARMY_DURATION_SECONDS = BUILDER.comment("How long the Ogre King's Crown army fights, in seconds.")
                .defineInRange("crownArmyDurationSeconds", 90, 10, 600);
        CROWN_ARMY_COOLDOWN_SECONDS = BUILDER.comment("Seconds before the Crown can summon again.")
                .defineInRange("crownArmyCooldownSeconds", 300, 10, 3600);
        GLANCING_BLOW_CHANCE = BUILDER.comment("Chance the Bogsteel Chestplate turns a hit aside. 0.10 = 10%.")
                .defineInRange("glancingBlowChance", 0.10, 0.0, 1.0);
        GLANCING_BLOW_COOLDOWN_SECONDS = BUILDER.comment("Seconds before it can do so again.")
                .defineInRange("glancingBlowCooldownSeconds", 3, 0, 60);
        OGRE_GLANCING_BLOW_CHANCE = BUILDER.comment("The same chance for armored ogres and the Ogre King.")
                .defineInRange("ogreGlancingBlowChance", 0.10, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Enchantments");
        HEAVY_THROW_DAMAGE_PER_LEVEL = BUILDER.comment("Heavy Throw: extra thrown damage per level.")
                .defineInRange("heavyThrowDamagePerLevel", 2.0, 0.0, 50.0);
        HEAVY_THROW_KNOCKBACK_PER_LEVEL = BUILDER.comment("Heavy Throw: extra knockback per level.")
                .defineInRange("heavyThrowKnockbackPerLevel", 0.35, 0.0, 5.0);
        HEAVY_THROW_SPEED_PENALTY_PER_LEVEL = BUILDER.comment("Heavy Throw: how much slower the spear flies per level.")
                .defineInRange("heavyThrowSpeedPenaltyPerLevel", 0.08, 0.0, 0.4);
        TYRANT_SEARCH_RADIUS = BUILDER.comment("Tyrant: how close, in blocks, enemies are counted.")
                .defineInRange("tyrantSearchRadius", 8.0, 1.0, 32.0);
        BUILDER.pop();

        BUILDER.comment("Durations in ticks (20 = 1 second).").push("Status Effects");
        CRIPPLED_BITE_DURATION_TICKS = BUILDER.comment("Crippled from an Ogre Grunt's bite.")
                .defineInRange("crippledBiteDurationTicks", 80, 1, 1200);
        DAZED_HEAVY_ATTACK_DURATION_TICKS = BUILDER.comment("Dazed from Brute and Ogre King heavy attacks.")
                .defineInRange("dazedHeavyAttackDurationTicks", 100, 1, 1200);
        BUILDER.pop();

        BUILDER.comment("Ways to find the Ogre King's Fort.").push("Fort Maps");
        SWAMP_OUTPOST_FORT_MAP_CHANCE = BUILDER.comment("Chance a swamp outpost's tribute chest holds a map. 0.30 = 30%.")
                .defineInRange("swampOutpostMapChance", 0.30, 0.0, 1.0);
        CARTOGRAPHER_FORT_MAP_ENABLED = BUILDER.comment("Cartographer villagers sell the map.")
                .define("cartographerTradeEnabled", true);
        CARTOGRAPHER_FORT_MAP_PRICE = BUILDER.comment("Price in emeralds (plus one compass).")
                .defineInRange("cartographerTradePrice", 48, 1, 64);
        CARTOGRAPHER_FORT_MAP_LEVEL = BUILDER.comment("Villager level for the trade (5 = Master).")
                .defineInRange("cartographerTradeLevel", 5, 1, 5);
        BUILDER.pop();

        SPEC = BUILDER.build();

        LEGACY.put(GIVE_COMPENDIUM_ON_JOIN, "Guide Book.giveOnFirstJoin");
        LEGACY.put(SHOW_CAPTAIN_NAMETAGS, "Display.showCaptainNametags");
        LEGACY.put(OGRE_LORD_MAX_HEALTH, "Boss Config.Ogre Lord.maxHealth");
        LEGACY.put(OGRE_LORD_ATTACK_DAMAGE, "Boss Config.Ogre Lord.attackDamage");
        LEGACY.put(OGRE_LORD_ARMOR, "Boss Config.Ogre Lord.baseArmor");
        LEGACY.put(OGRE_LORD_MOVEMENT_SPEED, "Boss Config.Ogre Lord.movementSpeed");
        LEGACY.put(OGRE_LORD_FOLLOW_RANGE, "Boss Config.Ogre Lord.followRange");
        LEGACY.put(OGRE_LORD_PULL_OUT_BONUS_DAMAGE, "Boss Config.Ogre Lord.pullOutBonusDamage");
        LEGACY.put(OGRE_LORD_CLUB_UPSWING_BONUS_DAMAGE, "Boss Config.Ogre Lord.clubUpswingBonusDamage");
        LEGACY.put(OGRE_LORD_CLUB_DOUBLE_OVERHEAD_BONUS_DAMAGE, "Boss Config.Ogre Lord.clubDoubleOverheadBonusDamage");
        LEGACY.put(OGRE_LORD_SINGLE_OVERHEAD_BONUS_DAMAGE, "Boss Config.Ogre Lord.singleOverheadBonusDamage");
        LEGACY.put(OGRE_GRUNT_MAX_HEALTH, "Mob Config.Ogre Grunt.maxHealth");
        LEGACY.put(OGRE_GRUNT_ATTACK_DAMAGE, "Mob Config.Ogre Grunt.attackDamage");
        LEGACY.put(OGRE_GRUNT_ARMOR, "Mob Config.Ogre Grunt.armor");
        LEGACY.put(OGRE_GRUNT_MOVEMENT_SPEED, "Mob Config.Ogre Grunt.movementSpeed");
        LEGACY.put(OGRE_GRUNT_FOLLOW_RANGE, "Mob Config.Ogre Grunt.followRange");
        LEGACY.put(OGRE_GRUNT_ATTACK_KNOCKBACK, "Mob Config.Ogre Grunt.attackKnockback");
        LEGACY.put(OGRE_GRUNT_STEP_HEIGHT, "Mob Config.Ogre Grunt.stepHeight");
        LEGACY.put(OGRE_GRUNT_SAFE_FALL_DISTANCE, "Mob Config.Ogre Grunt.safeFallDistance");
        LEGACY.put(OGRE_GRUNT_CAPTAIN_MAX_HEALTH, "Mob Config.Grunt Captain.maxHealth");
        LEGACY.put(OGRE_GRUNT_CAPTAIN_ARMOR, "Mob Config.Grunt Captain.baseArmor");
        LEGACY.put(OGRE_ARCHER_MAX_HEALTH, "Mob Config.Ogre Archer.maxHealth");
        LEGACY.put(OGRE_ARCHER_ARROW_DAMAGE, "Mob Config.Ogre Archer.arrowDamage");
        LEGACY.put(OGRE_ARCHER_MELEE_DAMAGE, "Mob Config.Ogre Archer.meleeDamage");
        LEGACY.put(OGRE_ARCHER_ARMOR, "Mob Config.Ogre Archer.armor");
        LEGACY.put(OGRE_ARCHER_MOVEMENT_SPEED, "Mob Config.Ogre Archer.movementSpeed");
        LEGACY.put(OGRE_ARCHER_FOLLOW_RANGE, "Mob Config.Ogre Archer.followRange");
        LEGACY.put(OGRE_GUARD_MAX_HEALTH, "Mob Config.Ogre Guard.maxHealth");
        LEGACY.put(OGRE_GUARD_SPEAR_DAMAGE, "Mob Config.Ogre Guard.spearDamage");
        LEGACY.put(OGRE_GUARD_MELEE_DAMAGE, "Mob Config.Ogre Guard.meleeDamage");
        LEGACY.put(OGRE_GUARD_ARMOR, "Mob Config.Ogre Guard.armor");
        LEGACY.put(OGRE_GUARD_MOVEMENT_SPEED, "Mob Config.Ogre Guard.movementSpeed");
        LEGACY.put(OGRE_GUARD_FOLLOW_RANGE, "Mob Config.Ogre Guard.followRange");
        LEGACY.put(OGRE_MAGE_MAX_HEALTH, "Mob Config.Ogre Mage.maxHealth");
        LEGACY.put(OGRE_MAGE_ATTACK_DAMAGE, "Mob Config.Ogre Mage.attackDamage");
        LEGACY.put(OGRE_MAGE_ARMOR, "Mob Config.Ogre Mage.armor");
        LEGACY.put(OGRE_MAGE_MOVEMENT_SPEED, "Mob Config.Ogre Mage.movementSpeed");
        LEGACY.put(OGRE_MAGE_FOLLOW_RANGE, "Mob Config.Ogre Mage.followRange");
        LEGACY.put(OGRE_BRUTE_MAX_HEALTH, "Mob Config.Ogre Brute.maxHealth");
        LEGACY.put(OGRE_BRUTE_ATTACK_DAMAGE, "Mob Config.Ogre Brute.attackDamage");
        LEGACY.put(OGRE_BRUTE_ARMOR, "Mob Config.Ogre Brute.baseArmor");
        LEGACY.put(OGRE_BRUTE_MOVEMENT_SPEED, "Mob Config.Ogre Brute.movementSpeed");
        LEGACY.put(OGRE_BRUTE_FOLLOW_RANGE, "Mob Config.Ogre Brute.followRange");
        LEGACY.put(TRIBUTE_CHEST_ANGER_DELTA, "Tribute.tributeChestAngerDelta");
        LEGACY.put(TRIBUTE_CAMP_KILL_ANGER, "Tribute.campKillAnger");
        LEGACY.put(TRIBUTE_CAMP_KILL_RADIUS, "Tribute.campKillRadius");
        LEGACY.put(TRIBUTE_MAX_ANGER, "Tribute.maxAnger");
        LEGACY.put(TRIBUTE_BASELINE_ANGER, "Tribute.baselineAnger");
        LEGACY.put(ANGER_DECAY_INTERVAL_TICKS, "Tribute.angerDecayIntervalTicks");
        LEGACY.put(ANGER_HUD_RADIUS, "Tribute.angerHudRadius");
        LEGACY.put(TRIBUTE_APPEASED_FAVOR, "Tribute.appeasedFavor");
        LEGACY.put(TRIBUTE_TRADE_FAVOR, "Tribute.tradeFavor");
        LEGACY.put(TRIBUTE_DUEL_FAVOR, "Tribute.duelFavor");
        LEGACY.put(TRIBUTE_DUEL_COOLDOWN_MINUTES, "Tribute.duelCooldownMinutes");
        LEGACY.put(PATROLS_ENABLED, "Patrols.enabled");
        LEGACY.put(TRIBUTE_PATROL_CHANCE, "Tribute.tributePatrolChance");
        LEGACY.put(PATROL_MIN_COOLDOWN_TICKS, "Patrols.patrolMinCooldownTicks");
        LEGACY.put(PATROL_MAX_COOLDOWN_TICKS, "Patrols.patrolMaxCooldownTicks");
        LEGACY.put(PATROL_CHECK_INTERVAL_TICKS, "Patrols.checkIntervalTicks");
        LEGACY.put(PATROL_PLAYER_SEARCH_RADIUS, "Patrols.playerSearchRadius");
        LEGACY.put(PATROL_MIN_SPAWN_DISTANCE, "Patrols.minSpawnDistance");
        LEGACY.put(PATROL_MAX_SPAWN_DISTANCE, "Patrols.maxSpawnDistance");
        LEGACY.put(HUNTERS_SPEAR_CRIPPLE_CHANCE, "Combat.huntersSpearCrippleChance");
        LEGACY.put(CRIPPLED_SPEAR_DURATION_TICKS, "Combat.crippledSpearDurationTicks");
        LEGACY.put(CROWN_ARMY_DURATION_SECONDS, "Combat.crownArmyDurationSeconds");
        LEGACY.put(CROWN_ARMY_COOLDOWN_SECONDS, "Combat.crownArmyCooldownSeconds");
        LEGACY.put(GLANCING_BLOW_CHANCE, "Combat.glancingBlowChance");
        LEGACY.put(GLANCING_BLOW_COOLDOWN_SECONDS, "Combat.glancingBlowCooldownSeconds");
        LEGACY.put(OGRE_GLANCING_BLOW_CHANCE, "Combat.ogreGlancingBlowChance");
        LEGACY.put(HEAVY_THROW_DAMAGE_PER_LEVEL, "Combat.heavyThrowDamagePerLevel");
        LEGACY.put(HEAVY_THROW_KNOCKBACK_PER_LEVEL, "Combat.heavyThrowKnockbackPerLevel");
        LEGACY.put(HEAVY_THROW_SPEED_PENALTY_PER_LEVEL, "Combat.heavyThrowSpeedPenaltyPerLevel");
        LEGACY.put(TYRANT_SEARCH_RADIUS, "Combat.tyrantSearchRadius");
        LEGACY.put(CRIPPLED_BITE_DURATION_TICKS, "Combat.crippledBiteDurationTicks");
        LEGACY.put(DAZED_HEAVY_ATTACK_DURATION_TICKS, "Combat.dazedHeavyAttackDurationTicks");
        LEGACY.put(SWAMP_OUTPOST_FORT_MAP_CHANCE, "Worldgen.Fort Map Discovery.swampOutpostMapChance");
        LEGACY.put(CARTOGRAPHER_FORT_MAP_ENABLED, "Worldgen.Fort Map Discovery.cartographerTradeEnabled");
        LEGACY.put(CARTOGRAPHER_FORT_MAP_PRICE, "Worldgen.Fort Map Discovery.cartographerTradePrice");
        LEGACY.put(CARTOGRAPHER_FORT_MAP_LEVEL, "Worldgen.Fort Map Discovery.cartographerTradeLevel");
    }

    public static boolean isLoaded() {
        return SPEC.isLoaded();
    }

    public static boolean betterCombatSpear() {
        if (SPEC.isLoaded()) {
            return BETTER_COMBAT_SPEAR.get();
        }
        // Vanilla Backport asks before this config is loaded, so read the file itself.
        try (Stream<String> lines = Files.lines(FMLPaths.CONFIGDIR.get().resolve("kingsandmonsters-server.toml"))) {
            return lines.anyMatch(line -> line.trim().matches("betterCombatSpearAnimation\\s*=\\s*true"));
        } catch (IOException | UncheckedIOException missing) {
            return false;
        }
    }
}
