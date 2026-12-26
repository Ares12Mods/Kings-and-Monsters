package com.kingsandmonsters.item;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.entity.MudsnoutBoar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Lets the horn bring a tame Mudsnout from any distance. A saved copy of each owner's boar is kept with
 * the world; if the boar is not loaded nearby the copy is brought out beside the owner, and the boar left
 * behind is dropped when its area next loads. Each boar carries a generation number to tell the two apart.
 */
@EventBusSubscriber(modid = KingsAndMonsters.MODID)
public final class MudsnoutRecallTracker {
    // Where 2.1.0 noted a boar, still read for boars that have not been loaded since.
    private static final String UUID_TAG = "KingsAndMonstersMudsnoutRecallUuid";
    private static final String DIMENSION_TAG = "KingsAndMonstersMudsnoutRecallDimension";
    private static final String X_TAG = "KingsAndMonstersMudsnoutRecallX";
    private static final String Y_TAG = "KingsAndMonstersMudsnoutRecallY";
    private static final String Z_TAG = "KingsAndMonstersMudsnoutRecallZ";
    private static final String GENERATION_TAG = "KingsAndMonstersRecallGeneration";
    private static final int LOAD_TIMEOUT_TICKS = 200;
    private static final int TICKET_RADIUS = 2;
    private static final TicketType<UUID> RECALL_TICKET = TicketType.create(
            "kingsandmonsters_mudsnout_recall", Comparator.comparing(UUID::toString), LOAD_TIMEOUT_TICKS);
    private static final Map<UUID, PendingRecall> PENDING = new HashMap<>();

    private MudsnoutRecallTracker() {}

    /** The boar last ridden is the one remembered; otherwise whichever was noted first, until it dies. */
    public static void remember(MudsnoutBoar boar, ServerPlayer owner) {
        Records records = records(owner.server);
        Kept known = records.byOwner.get(owner.getUUID());
        if (known != null && !known.boarId().equals(boar.getUUID()) && boar.getControllingPassenger() != owner) {
            return;
        }
        records.byOwner.put(owner.getUUID(), new Kept(boar.getUUID(), snapshot(boar)));
        records.setDirty();
    }

    private static CompoundTag snapshot(MudsnoutBoar boar) {
        CompoundTag tag = boar.saveWithoutId(new CompoundTag());
        tag.putString("id", EntityType.getKey(boar.getType()).toString());
        // Riders and leads stay where they are; copying them would make two of each.
        tag.remove("Passengers");
        tag.remove("leash");
        return tag;
    }

    /**
     * Brings the remembered boar to {@code destination} from its saved copy, for when it is not loaded in the
     * owner's dimension. A boar loaded in another dimension is copied as it is now and the original removed.
     */
    public static boolean recallFromCopy(ServerPlayer owner, BlockPos destination) {
        Records records = records(owner.server);
        Kept kept = records.byOwner.get(owner.getUUID());
        if (kept == null) {
            return false;
        }
        UUID boarId = kept.boarId();
        CompoundTag tag = kept.copy().copy();
        MudsnoutBoar original = null;
        for (ServerLevel other : owner.server.getAllLevels()) {
            if (other.getEntity(boarId) instanceof MudsnoutBoar boar && boar.isAlive()) {
                if (boar.isVehicle() || !boar.isOwner(owner)) {
                    return false;
                }
                original = boar;
                tag = snapshot(boar);
            }
        }
        int generation = records.generations.getOrDefault(boarId, 0) + 1;
        ServerLevel level = owner.serverLevel();
        Entity loaded = EntityType.loadEntityRecursive(tag, level, entity -> {
            entity.moveTo(destination.getX() + 0.5, destination.getY(), destination.getZ() + 0.5,
                    entity.getYRot(), entity.getXRot());
            return entity;
        });
        if (!(loaded instanceof MudsnoutBoar boar)) {
            return false;
        }
        boar.getPersistentData().putInt(GENERATION_TAG, generation);
        if (original != null) {
            original.discard();
        }
        records.generations.put(boarId, generation);
        records.setDirty();
        if (!level.addFreshEntity(boar)) {
            return false;
        }
        remember(boar, owner);
        return true;
    }

    /** A boar left behind by an earlier recall is not let back into the world. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof MudsnoutBoar boar
                && isStale(level, boar)) {
            event.setCanceled(true);
        }
    }

    private static boolean isStale(ServerLevel level, MudsnoutBoar boar) {
        return boar.getPersistentData().getInt(GENERATION_TAG)
                < records(level.getServer()).generations.getOrDefault(boar.getUUID(), 0);
    }

    /** The copy is brought up to date as the boar's area unloads. */
    @SubscribeEvent
    static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof MudsnoutBoar boar)
                || !boar.isAlive() || !boar.isTamed() || isStale(level, boar)) {
            return;
        }
        Records records = records(level.getServer());
        records.byOwner.replaceAll((owner, kept) -> kept.boarId().equals(boar.getUUID())
                ? new Kept(kept.boarId(), snapshot(boar)) : kept);
        records.setDirty();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof MudsnoutBoar boar && boar.level() instanceof ServerLevel level) {
            Records records = records(level.getServer());
            if (records.byOwner.values().removeIf(kept -> kept.boarId().equals(boar.getUUID()))) {
                records.setDirty();
            }
        }
    }

    /**
     * Loads an unloaded Mudsnout over subsequent server ticks. Entity sections can arrive after the
     * synchronous chunk request, so an immediate UUID lookup is not reliable at long range.
     */
    public static boolean queueRememberedRecall(ServerPlayer owner, BlockPos destination) {
        var data = owner.getPersistentData();
        if (!data.hasUUID(UUID_TAG)
                || !data.getString(DIMENSION_TAG).equals(owner.serverLevel().dimension().location().toString())) {
            return false;
        }
        BlockPos source = new BlockPos(data.getInt(X_TAG), data.getInt(Y_TAG), data.getInt(Z_TAG));
        PendingRecall pending = new PendingRecall(owner.getUUID(), data.getUUID(UUID_TAG),
                owner.serverLevel().dimension(), source, destination.immutable(), LOAD_TIMEOUT_TICKS);
        PendingRecall previous = PENDING.put(owner.getUUID(), pending);
        if (previous != null) {
            var previousLevel = owner.server.getLevel(previous.dimension());
            if (previousLevel != null) {
                removeTicket(previousLevel, previous);
            }
        }
        ChunkPos chunk = new ChunkPos(source);
        owner.serverLevel().getChunkSource().addRegionTicket(RECALL_TICKET, chunk, TICKET_RADIUS, owner.getUUID());
        return true;
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        Iterator<Map.Entry<UUID, PendingRecall>> iterator = PENDING.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, PendingRecall> entry = iterator.next();
            PendingRecall pending = entry.getValue();
            ServerPlayer owner = event.getServer().getPlayerList().getPlayer(pending.ownerId());
            var level = event.getServer().getLevel(pending.dimension());
            if (owner == null || level == null) {
                if (level != null) {
                    removeTicket(level, pending);
                }
                iterator.remove();
                continue;
            }

            Entity entity = level.getEntity(pending.boarId());
            if (entity instanceof MudsnoutBoar boar && boar.isAlive() && boar.isTamed() && boar.isOwner(owner)) {
                if (boar.isVehicle()) {
                    owner.displayClientMessage(Component.translatable(
                            "message.kingsandmonsters.boar_horn.ridden"), true);
                } else {
                    boar.stopRiding();
                    boar.teleportTo(pending.destination().getX() + 0.5, pending.destination().getY(),
                            pending.destination().getZ() + 0.5);
                    boar.getNavigation().stop();
                    boar.setTarget(null);
                    remember(boar, owner);
                    owner.displayClientMessage(Component.translatable(
                            "message.kingsandmonsters.boar_horn.recalled"), true);
                }
                removeTicket(level, pending);
                iterator.remove();
            } else if (pending.ticksLeft() <= 1) {
                owner.displayClientMessage(Component.translatable(
                        "message.kingsandmonsters.boar_horn.none"), true);
                removeTicket(level, pending);
                iterator.remove();
            } else {
                entry.setValue(pending.withTicksLeft(pending.ticksLeft() - 1));
            }
        }
    }

    private static void removeTicket(ServerLevel level, PendingRecall pending) {
        level.getChunkSource().removeRegionTicket(RECALL_TICKET, new ChunkPos(pending.source()),
                TICKET_RADIUS, pending.ownerId());
    }

    private record PendingRecall(UUID ownerId, UUID boarId, ResourceKey<Level> dimension,
                                 BlockPos source, BlockPos destination, int ticksLeft) {
        private PendingRecall withTicksLeft(int value) {
            return new PendingRecall(ownerId, boarId, dimension, source, destination, value);
        }
    }

    /** Drops state tied to a world that has closed, so it cannot leak into the next one opened in this session. */
    public static void resetState() {
        PENDING.clear();
    }
    private record Kept(UUID boarId, CompoundTag copy) {}

    private static Records records(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(Records::new, Records::load), "kingsandmonsters_boar_recall");
    }

    private static final class Records extends SavedData {
        private final Map<UUID, Kept> byOwner = new HashMap<>();
        private final Map<UUID, Integer> generations = new HashMap<>();

        private static Records load(CompoundTag tag, HolderLookup.Provider provider) {
            Records records = new Records();
            for (Tag raw : tag.getList("Boars", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) raw;
                records.byOwner.put(entry.getUUID("Owner"),
                        new Kept(entry.getUUID("Boar"), entry.getCompound("Copy")));
            }
            for (Tag raw : tag.getList("Generations", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) raw;
                records.generations.put(entry.getUUID("Boar"), entry.getInt("Generation"));
            }
            return records;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            ListTag boars = new ListTag();
            byOwner.forEach((owner, kept) -> {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("Owner", owner);
                entry.putUUID("Boar", kept.boarId());
                entry.put("Copy", kept.copy());
                boars.add(entry);
            });
            tag.put("Boars", boars);
            ListTag counts = new ListTag();
            generations.forEach((boar, generation) -> {
                CompoundTag entry = new CompoundTag();
                entry.putUUID("Boar", boar);
                entry.putInt("Generation", generation);
                counts.add(entry);
            });
            tag.put("Generations", counts);
            return tag;
        }
    }
}
