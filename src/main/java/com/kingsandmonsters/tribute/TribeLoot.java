package com.kingsandmonsters.tribute;

import net.minecraft.resources.ResourceLocation;
import com.kingsandmonsters.Config;
import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.entity.OgreGrunt;
import com.kingsandmonsters.entity.OgreLord;
import com.kingsandmonsters.entity.PlagueOgre;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import com.kingsandmonsters.event.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The tribe's chests and barrels. Looking inside is allowed; taking something out, or breaking one
 * open, is theft: the peace is off for a while and the ogres nearby turn on the thief.
 */
@EventBusSubscriber(modid = KingsAndMonsters.MODID)
public final class TribeLoot {
    /** Saved on a container once it is known to have held the tribe's loot; the loot table itself is used up. */
    private static final String MARK = "KingsAndMonstersTribeLoot";
    private static final double ANSWER_RANGE = 24.0;

    private record Watch(List<BlockPos> chests, Map<Item, Integer> before) {}

    private static final Map<UUID, Watch> WATCHED = new HashMap<>();
    /** The tribe chest each player just clicked, waiting for its screen to open. */
    private static final Map<UUID, List<BlockPos>> CLICKED = new HashMap<>();

    private TribeLoot() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onClick(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        List<BlockPos> halves = halves(level, event.getPos());
        // Both halves are checked: opening a double chest unpacks both.
        boolean tribes = false;
        for (BlockPos pos : halves) {
            tribes |= markIfTribes(level.getBlockEntity(pos));
        }
        // Marked for everyone, since opening uses up the loot table; only survival players are watched.
        if (tribes && !player.isCreative() && !player.isSpectator()) {
            CLICKED.put(player.getUUID(), halves);
        } else {
            CLICKED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            List<BlockPos> chests = CLICKED.remove(player.getUUID());
            if (chests != null) {
                WATCHED.put(player.getUUID(), new Watch(chests, count(player.serverLevel(), chests)));
            }
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            check(player);
        }
    }

    @SubscribeEvent
    public static void onClose(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            check(player);
            WATCHED.remove(player.getUUID());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || player.isCreative() || event.isCanceled()) {
            return;
        }
        BlockEntity chest = player.serverLevel().getBlockEntity(event.getPos());
        if (!markIfTribes(chest)) {
            return;
        }
        // Not yet opened, or still holding something: an emptied one is only wood.
        boolean full = chest instanceof RandomizableContainerBlockEntity loot && pendingTable(loot) != null
                || !count(player.serverLevel(), List.of(event.getPos())).isEmpty();
        if (full) {
            steal(player, event.getPos());
        }
    }

    private static boolean markIfTribes(BlockEntity chest) {
        if (!(chest instanceof RandomizableContainerBlockEntity loot)) {
            return false;
        }
        if (loot.getPersistentData().getBoolean(MARK)) {
            return true;
        }
        ResourceLocation table = pendingTable(loot);
        if (table == null) {
            return false;
        }
        // Nobody is left in an abandoned camp to mind.
        if (!table.getNamespace().equals(KingsAndMonsters.MODID) || !table.getPath().startsWith("chests/ogre_")
                || table.getPath().startsWith("chests/ogre_abandoned")) {
            return false;
        }
        loot.getPersistentData().putBoolean(MARK, true);
        loot.setChanged();
        return true;
    }

    /** The loot table a container has not yet unpacked, or null. */
    private static ResourceLocation pendingTable(BlockEntity chest) {
        String table = chest.saveWithoutMetadata().getString("LootTable");
        return table.isEmpty() ? null : ResourceLocation.tryParse(table);
    }

    private static List<BlockPos> halves(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            Direction other = ChestBlock.getConnectedDirection(state);
            return List.of(pos.immutable(), pos.relative(other));
        }
        return List.of(pos.immutable());
    }

    private static Map<Item, Integer> count(ServerLevel level, List<BlockPos> chests) {
        Map<Item, Integer> counts = new HashMap<>();
        for (BlockPos pos : chests) {
            // A container that has not been opened yet would unpack its loot just by being read.
            if (level.getBlockEntity(pos) instanceof Container chest
                    && !(chest instanceof RandomizableContainerBlockEntity loot && pendingTable(loot) != null)) {
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    ItemStack stack = chest.getItem(slot);
                    if (!stack.isEmpty()) {
                        counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
                    }
                }
            }
        }
        return counts;
    }

    /** Whether anything is now missing from the watched chest; putting things in and taking them back is fine. */
    private static void check(ServerPlayer player) {
        Watch watch = WATCHED.get(player.getUUID());
        if (watch == null) {
            return;
        }
        Map<Item, Integer> now = count(player.serverLevel(), watch.chests());
        for (var held : watch.before().entrySet()) {
            if (now.getOrDefault(held.getKey(), 0) < held.getValue()) {
                WATCHED.remove(player.getUUID());
                steal(player, watch.chests().get(0));
                return;
            }
        }
    }

    private static void steal(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        // One theft at a time: emptying a chest is not a stack of penalties.
        if (TributeManager.isProvoked(level, player.getUUID())) {
            return;
        }
        var camp = TributeManager.findNearestCamp(level, pos, Config.TRIBUTE_CAMP_KILL_RADIUS.get() * 4);
        if (camp.isPresent() && TributeManager.isAbandonedCamp(level, camp.get())) {
            return;
        }
        camp.ifPresent(origin -> OutpostEvents.punishTheft(level, player, pos, origin));
        if (!TributeManager.isProvoked(level, player.getUUID())) {
            TributeManager.provoke(level, player);
        }
        player.sendSystemMessage(Component.translatable("message.kingsandmonsters.tribe_theft")
                .withStyle(ChatFormatting.RED));
        answer(level, player);
    }

    /** The ogres near enough to see it go straight for the thief. */
    private static void answer(ServerLevel level, Player thief) {
        List<OgreGrunt> ogres = new ArrayList<>(level.getEntitiesOfClass(OgreGrunt.class,
                thief.getBoundingBox().inflate(ANSWER_RANGE),
                ogre -> !(ogre instanceof OgreLord) && !(ogre instanceof PlagueOgre) && !ogre.isArmyAlly()));
        for (OgreGrunt ogre : ogres) {
            if (ogre.hasLineOfSight(thief) || ogre.distanceToSqr(thief) < 100.0) {
                ogre.setTarget(thief);
            }
        }
    }
}
