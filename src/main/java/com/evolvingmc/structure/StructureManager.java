package com.evolvingmc.structure;

import com.evolvingmc.EvolvingMC;
import com.evolvingmc.block.ModBlocks;
import com.evolvingmc.mutation.MutationManager;
import com.evolvingmc.mutation.MutationType;
import com.evolvingmc.stage.WorldEvolutionData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashSet;
import java.util.Set;

/** 轻量随机小遗迹：在玩家附近未访问区域生成，每个区块最多一个并持久化记录。 */
public final class StructureManager {
    private static final int MIN_DISTANCE = 28;
    private static final int MAX_DISTANCE = 52;
    private static final ResourceKey<LootTable> SUPPLY_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(EvolvingMC.MODID, "chests/supply_cache"));
    private static final ResourceKey<LootTable> OUTPOST_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(EvolvingMC.MODID, "chests/ruined_outpost"));
    private static final ResourceKey<LootTable> SHRINE_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(EvolvingMC.MODID, "chests/hollow_shrine"));

    private StructureManager() {
    }

    public static final class Data extends SavedData {
        private final Set<Long> generatedChunks = new HashSet<>();
        private final java.util.Map<Long, BlockPos> chestPositions = new java.util.HashMap<>();
        private final Set<Long> claimedChests = new HashSet<>();

        public static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Data::new, Data::load),
                    "evolvingmc_structures_" + level.dimension().location().getPath());
        }

        private static Data load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            Data data = new Data();
            for (long value : tag.getLongArray("GeneratedChunks")) {
                data.generatedChunks.add(value);
            }
            CompoundTag chests = tag.getCompound("ChestPositions");
            for (String key : chests.getAllKeys()) {
                data.chestPositions.put(Long.parseLong(key), BlockPos.of(chests.getLong(key)));
            }
            for (long value : tag.getLongArray("ClaimedChests")) {
                data.claimedChests.add(value);
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
            tag.putLongArray("GeneratedChunks", generatedChunks.stream().mapToLong(Long::longValue).toArray());
            CompoundTag chests = new CompoundTag();
            chestPositions.forEach((chunk, pos) -> chests.putLong(Long.toString(chunk), pos.asLong()));
            tag.put("ChestPositions", chests);
            tag.putLongArray("ClaimedChests", claimedChests.stream().mapToLong(Long::longValue).toArray());
            return tag;
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!com.evolvingmc.config.ModConfig.ENABLED.get()
                || !(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 0) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || player.isCreative() || player.isSpectator()) {
            return;
        }
        Data data = Data.get(level);
        if (level.random.nextFloat() > 0.20F) {
            return;
        }
        double angle = level.random.nextDouble() * Math.PI * 2;
        int distance = MIN_DISTANCE + level.random.nextInt(MAX_DISTANCE - MIN_DISTANCE + 1);
        BlockPos center = player.blockPosition().offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
        ChunkPos chunk = new ChunkPos(center);
        long chunkKey = chunk.toLong();
        if (data.generatedChunks.contains(chunkKey) || !level.isLoaded(center)
                || com.evolvingmc.environment.EnvironmentManager.isProtected(level, center)) {
            return;
        }
        BlockPos surface = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, center);
        if (surface.getY() < level.getSeaLevel() || surface.getY() > 110) {
            return;
        }
        BlockState ground = level.getBlockState(surface.below());
        if (!ground.is(Blocks.GRASS_BLOCK) && !ground.is(Blocks.SAND) && !ground.is(Blocks.STONE)
                && !ground.is(Blocks.DIRT) && !ground.is(Blocks.PODZOL)) {
            return;
        }
        if (!canGenerateFootprint(level, surface, 3)) {
            return;
        }
        int type = level.random.nextInt(10);
        if (type < 4) {
            generateSupply(level, surface);
        } else if (type < 8) {
            generateOutpost(level, surface);
        } else {
            generateShrine(level, surface);
        }
        data.generatedChunks.add(chunkKey);
        data.setDirty();
    }

    private static void prepareFloor(ServerLevel level, BlockPos center, int radius, BlockState floor) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos pos = center.offset(x, -1, z);
                BlockState existing = level.getBlockState(pos);
                if (canReplaceNatural(existing)) {
                    level.setBlock(pos, floor, 3);
                }
                BlockPos above = pos.above();
                BlockState aboveState = level.getBlockState(above);
                if (!aboveState.isAir() && canReplaceNatural(aboveState)) {
                    level.setBlock(above, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static boolean canGenerateFootprint(ServerLevel level, BlockPos center, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos column = center.offset(x, 0, z);
                if (com.evolvingmc.environment.EnvironmentManager.isProtected(level, column)) {
                    return false;
                }
                for (int y = -1; y <= 3; y++) {
                    BlockState state = level.getBlockState(column.above(y));
                    if (state.hasBlockEntity() || state.is(Blocks.CHEST) || state.is(Blocks.BARREL)
                            || state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.FURNACE)
                            || !level.getBlockState(column.above(4)).isAir()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean canReplaceNatural(BlockState state) {
        if (state.isAir() || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)
                || state.is(Blocks.STONE) || state.is(Blocks.SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.PODZOL)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.MOSS_BLOCK)) {
            return true;
        }
        // 其他方块（包括所有玩家设施）均保留，不做统一清空。
        return false;
    }

    private static void chest(ServerLevel level, BlockPos pos, ResourceKey<LootTable> table) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 3);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.setLootTable(table, level.random.nextLong());
        }
        Data data = Data.get(level);
        data.chestPositions.put(new ChunkPos(pos).toLong(), pos.immutable());
        data.setDirty();
    }

    public static BlockPos nearestUnclaimed(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD) {
            return null;
        }
        Data data = Data.get(level);
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (var entry : data.chestPositions.entrySet()) {
            BlockPos pos = entry.getValue();
            if (data.claimedChests.contains(pos.asLong())) {
                continue;
            }
            double distance = pos.distSqr(player.blockPosition());
            if (distance < best) {
                best = distance;
                nearest = pos;
            }
        }
        return nearest;
    }

    public static void markChestOpened(ServerPlayer player, BlockPos pos) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        Data data = Data.get(level);
        if (!data.chestPositions.containsValue(pos) || data.claimedChests.contains(pos.asLong())) {
            return;
        }
        if (data.claimedChests.add(pos.asLong())) {
            data.setDirty();
            if (pos.distSqr(player.blockPosition()) <= 16 * 16) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                        "message.evolvingmc.ruin_cleared").withStyle(net.minecraft.ChatFormatting.GOLD));
                player.getInventory().add(new net.minecraft.world.item.ItemStack(
                        com.evolvingmc.item.ModItems.MUTATION_TISSUE.get(), 1));
            }
        }
    }

    private static void generateSupply(ServerLevel level, BlockPos center) {
        prepareFloor(level, center, 2, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
        level.setBlock(center, Blocks.OAK_PLANKS.defaultBlockState(), 3);
        level.setBlock(center.above(), Blocks.OAK_FENCE.defaultBlockState(), 3);
        level.setBlock(center.above(2), Blocks.OAK_PLANKS.defaultBlockState(), 3);
        level.setBlock(center.east(), Blocks.OAK_LOG.defaultBlockState(), 3);
        level.setBlock(center.west(), Blocks.OAK_LOG.defaultBlockState(), 3);
        chest(level, center.south().above(), SUPPLY_LOOT);
        if (level.random.nextBoolean()) {
            level.setBlock(center.north().above(), Blocks.BARREL.defaultBlockState(), 3);
        }
    }

    private static void generateOutpost(ServerLevel level, BlockPos center) {
        prepareFloor(level, center, 3, Blocks.COBBLESTONE.defaultBlockState());
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                BlockPos pos = center.offset(x, 0, z);
                if (edge && !(z == 2 && Math.abs(x) <= 0)) {
                    level.setBlock(pos, Blocks.COBBLESTONE_WALL.defaultBlockState(), 3);
                    if ((x + z) % 2 == 0) {
                        level.setBlock(pos.above(), Blocks.COBBLESTONE_WALL.defaultBlockState(), 3);
                    }
                }
                if (level.random.nextInt(9) == 0 && !edge) {
                    level.setBlock(pos, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 3);
                }
            }
        }
        chest(level, center.north(2), OUTPOST_LOOT);
        int guards = 2 + level.random.nextInt(3);
        for (int i = 0; i < guards; i++) {
            spawnGuard(level, center.offset(level.random.nextInt(5) - 2, 1, level.random.nextInt(5) - 2), false);
        }
    }

    private static void generateShrine(ServerLevel level, BlockPos center) {
        prepareFloor(level, center, 3, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                BlockPos pillar = center.offset(x, 0, z);
                level.setBlock(pillar, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
                level.setBlock(pillar.above(), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
                level.setBlock(pillar.above(2), Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), 3);
            }
        }
        level.setBlock(center.above(), ModBlocks.CREEPING_FLESH.get().defaultBlockState(), 3);
        chest(level, center.north().above(), SHRINE_LOOT);
        spawnGuard(level, center.south(2).above(), true);
        if (level.random.nextBoolean()) {
            spawnGuard(level, center.east(2).above(), false);
        }
    }

    private static void spawnGuard(ServerLevel level, BlockPos pos, boolean elite) {
        Mob mob = elite ? EntityType.ZOMBIE.create(level) : (level.random.nextBoolean()
                ? EntityType.SKELETON.create(level) : EntityType.ZOMBIE.create(level));
        if (mob == null) {
            return;
        }
        mob.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        if (elite) {
            MutationManager.apply(mob, level.random.nextBoolean() ? MutationType.SHIELD : MutationType.STALKER,
                    WorldEvolutionData.get(level).stage(), true);
            mob.setPersistenceRequired();
        }
        level.addFreshEntity(mob);
    }
}
