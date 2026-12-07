package com.evolvingmc.environment;

import com.evolvingmc.block.ModBlocks;
import com.evolvingmc.config.ModConfig;
import com.evolvingmc.stage.EvolutionStage;
import com.evolvingmc.stage.WorldEvolutionData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 裂殖区、玩家建设保护和镇域锚。所有方块修改均在服务端主线程执行。 */
public final class EnvironmentManager {
    private static int tickCounter;

    private EnvironmentManager() {
    }

    public static final class Data extends SavedData {
        private final Set<Long> playerChunks = new HashSet<>();
        private final Set<BlockPos> anchors = new HashSet<>();
        private final Set<BlockPos> cocoons = new HashSet<>();
        private final java.util.Map<BlockPos, Integer> hatchCounts = new java.util.HashMap<>();
        private final java.util.Map<BlockPos, Long> nextHatch = new java.util.HashMap<>();

        public static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load),
                    "evolvingmc_environment_" + level.dimension().location().getPath());
        }

        private static Data load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            Data data = new Data();
            for (long chunk : tag.getLongArray("PlayerChunks")) {
                data.playerChunks.add(chunk);
            }
            ListTag anchors = tag.getList("Anchors", Tag.TAG_LONG);
            for (Tag value : anchors) {
                data.anchors.add(BlockPos.of(((net.minecraft.nbt.LongTag) value).getAsLong()));
            }
            ListTag cocoons = tag.getList("Cocoons", Tag.TAG_LONG);
            for (Tag value : cocoons) {
                data.cocoons.add(BlockPos.of(((net.minecraft.nbt.LongTag) value).getAsLong()));
            }
            CompoundTag hatches = tag.getCompound("HatchCounts");
            for (String key : hatches.getAllKeys()) {
                data.hatchCounts.put(BlockPos.of(Long.parseLong(key)), hatches.getInt(key));
            }
            CompoundTag cooldowns = tag.getCompound("NextHatch");
            for (String key : cooldowns.getAllKeys()) {
                data.nextHatch.put(BlockPos.of(Long.parseLong(key)), cooldowns.getLong(key));
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            tag.putLongArray("PlayerChunks", playerChunks.stream().mapToLong(Long::longValue).toArray());
            ListTag anchorList = new ListTag();
            anchors.forEach(pos -> anchorList.add(net.minecraft.nbt.LongTag.valueOf(pos.asLong())));
            tag.put("Anchors", anchorList);
            ListTag cocoonList = new ListTag();
            cocoons.forEach(pos -> cocoonList.add(net.minecraft.nbt.LongTag.valueOf(pos.asLong())));
            tag.put("Cocoons", cocoonList);
            CompoundTag hatches = new CompoundTag();
            hatchCounts.forEach((pos, count) -> hatches.putInt(Long.toString(pos.asLong()), count));
            tag.put("HatchCounts", hatches);
            CompoundTag cooldowns = new CompoundTag();
            nextHatch.forEach((pos, time) -> cooldowns.putLong(Long.toString(pos.asLong()), time));
            tag.put("NextHatch", cooldowns);
            return tag;
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ServerPlayer) {
            Data data = Data.get(level);
            data.playerChunks.add(ChunkPos.asLong(event.getPos()));
            if (event.getPlacedBlock().is(ModBlocks.WARD_ANCHOR.get())) {
                data.anchors.add(event.getPos().immutable());
            }
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Data data = Data.get(level);
            data.playerChunks.add(ChunkPos.asLong(event.getPos()));
            if (event.getState().is(ModBlocks.WARD_ANCHOR.get())) {
                data.anchors.remove(event.getPos());
            }
            if (event.getState().is(ModBlocks.COCOON.get())) {
                data.cocoons.remove(event.getPos());
            }
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!ModConfig.ENABLED.get() || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        if (++tickCounter % 200 != 0) {
            return;
        }
        EvolutionStage stage = WorldEvolutionData.get(level).stage();
        if (stage.id() < EvolutionStage.HUNTING.id() || stage == EvolutionStage.BALANCE) {
            return;
        }
        Data data = Data.get(level);
        data.anchors.removeIf(pos -> level.isLoaded(pos) && !level.getBlockState(pos).is(ModBlocks.WARD_ANCHOR.get()));
        data.cocoons.removeIf(pos -> level.isLoaded(pos) && !level.getBlockState(pos).is(ModBlocks.COCOON.get()));
        if (data.cocoons.size() >= ModConfig.MAX_COCOONS.get()) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative()) {
                continue;
            }
            if (level.getRandom().nextInt(5) != 0 || isProtected(data, player.blockPosition())) {
                continue;
            }
            trySpawnGrowth(level, player.blockPosition().offset(
                    level.getRandom().nextInt(41) - 20, 0, level.getRandom().nextInt(41) - 20), data);
            break;
        }
    }

    private static void trySpawnGrowth(ServerLevel level, BlockPos center, Data data) {
        BlockPos ground = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, center);
        if (!level.isLoaded(ground) || isProtected(data, ground)) {
            return;
        }
        BlockState below = level.getBlockState(ground.below());
        if (!below.is(Blocks.GRASS_BLOCK) && !below.is(Blocks.DIRT) && !below.is(Blocks.STONE)) {
            return;
        }
        int changed = 0;
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x * x + z * z > 7 || changed >= 7) {
                    continue;
                }
                BlockPos pos = ground.offset(x, -1, z);
                if (level.getBlockState(pos).is(Blocks.GRASS_BLOCK) && level.getRandom().nextFloat() < 0.35F) {
                    level.setBlock(pos, ModBlocks.CREEPING_FLESH.get().defaultBlockState(), 3);
                    changed++;
                }
            }
        }
        BlockPos cocoonPos = ground;
        if (changed > 0 && level.getBlockState(cocoonPos).isAir()) {
            level.setBlock(cocoonPos, ModBlocks.COCOON.get().defaultBlockState(), 3);
            data.cocoons.add(cocoonPos);
            data.setDirty();
        }
    }

    public static boolean isProtected(Data data, BlockPos pos) {
        if (ModConfig.PROTECT_PLAYER_CHUNKS.get() && data.playerChunks.contains(ChunkPos.asLong(pos))) {
            return true;
        }
        int radiusSqr = ModConfig.WARD_RADIUS.get() * ModConfig.WARD_RADIUS.get();
        for (BlockPos anchor : data.anchors) {
            if (anchor.distSqr(pos) <= radiusSqr) {
                return true;
            }
        }
        return false;
    }

    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        return isProtected(Data.get(level), pos);
    }

    public static void hatchCocoon(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0 || !level.isLoaded(pos)) {
            return;
        }
        Data data = Data.get(level);
        int hatches = data.hatchCounts.getOrDefault(pos, 0);
        long nextAllowed = data.nextHatch.getOrDefault(pos, 0L);
        if (hatches >= 3 || level.getGameTime() < nextAllowed || isProtected(data, pos)) {
            return;
        }
        data.hatchCounts.put(pos, hatches + 1);
        data.nextHatch.put(pos, level.getGameTime() + 2400L);
        data.setDirty();
        Zombie zombie = EntityType.ZOMBIE.create(level);
        if (zombie == null) {
            return;
        }
        zombie.moveTo(pos.getX() + 0.5D, pos.getY() + 0.2D, pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
        zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        level.addFreshEntity(zombie);
        com.evolvingmc.mutation.MutationManager.apply(zombie, com.evolvingmc.mutation.MutationType.STALKER,
                WorldEvolutionData.get(level).stage(), true);
        zombie.setPersistenceRequired();
    }
}
