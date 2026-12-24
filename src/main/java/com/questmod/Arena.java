package com.questmod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/** Арена в мире заданий: в ней появляется всё, что нужно для текущего задания. */
public final class Arena {
    private static final int FLOOR = 54;  // уровень пола
    private static final int RADIUS = 10;

    private Arena() {}

    /** Вызывается раз в секунду, пока игрок в мире заданий. */
    static void update(ServerPlayer player, Quest quest) {
        CompoundTag stats = QuestEvents.stats(player);
        if (!stats.contains("arenaX")) {
            stats.putInt("arenaX", player.getBlockX());
            stats.putInt("arenaZ", player.getBlockZ());
        }
        BlockPos center = new BlockPos(stats.getInt("arenaX"), FLOOR, stats.getInt("arenaZ"));
        if (player.distanceToSqr(center.getX(), center.getY(), center.getZ()) > 40 * 40) return;
        ServerLevel level = player.serverLevel();

        if (!quest.id().equals(stats.getString("arenaQuest"))) {
            stats.putString("arenaQuest", quest.id());
            build(level, center, quest);
            giveSupplies(player, quest);
        }
        if (player.tickCount % 60 == 0 && quest.type() == Quest.Type.MINE) fill(level, center, player, quest);
        if (quest.type() == Quest.Type.KILL || quest.type() == Quest.Type.BREED) spawn(level, center, quest);
    }

    private static boolean water(Quest quest) {
        return quest.type() == Quest.Type.FISH
                || (quest.mob() != null && quest.mob().getCategory() == MobCategory.WATER_CREATURE);
    }

    private static boolean portalPart(int dx, int dz) {
        return dz == -3 && dx >= -2 && dx <= 1;
    }

    private static AABB box(BlockPos center) {
        return new AABB(center).inflate(RADIUS + 2, 14, RADIUS + 2);
    }

    /** Перестраивает арену: пол и стены зависят от зоны задания. */
    private static void build(ServerLevel level, BlockPos center, Quest quest) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box(center))) {
            mob.discard();
        }
        Block floor = switch (quest.zone()) {
            case SURFACE -> Blocks.GRASS_BLOCK;
            case MINE -> Blocks.STONE;
            case NETHER -> Blocks.NETHERRACK;
            case END -> Blocks.END_STONE;
            case QUEST -> Blocks.SNOW_BLOCK;
        };
        Block wall = switch (quest.zone()) {
            case NETHER -> Blocks.RED_STAINED_GLASS;
            case END -> Blocks.PURPLE_STAINED_GLASS;
            case MINE -> Blocks.GRAY_STAINED_GLASS;
            default -> Blocks.GLASS;
        };
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                if (portalPart(dx, dz)) continue;
                BlockPos ground = center.offset(dx, 0, dz);
                boolean edge = Math.abs(dx) == RADIUS || Math.abs(dz) == RADIUS;
                boolean pool = water(quest) && dx >= 4 && dx <= 8 && dz >= -2 && dz <= 2;
                for (int dy = -2; dy <= 0; dy++) {
                    Block block = pool ? Blocks.WATER : floor;
                    level.setBlock(ground.above(dy), block.defaultBlockState(), 18);
                }
                for (int dy = 1; dy <= 8; dy++) {
                    BlockState state = Blocks.AIR.defaultBlockState();
                    if (edge && dy <= 4) {
                        boolean lamp = dy == 3 && (dx + dz) % 4 == 0;
                        state = (lamp ? Blocks.SEA_LANTERN : wall).defaultBlockState();
                    }
                    level.setBlock(ground.above(dy), state, 18);
                }
            }
        }
    }

    /** Подбирает блок, который засчитывается в это задание. */
    private static BlockState sample(Quest quest) {
        for (Block block : BuiltInRegistries.BLOCK) {
            BlockState state = block instanceof CropBlock crop
                    ? crop.getStateForAge(crop.getMaxAge())
                    : block.defaultBlockState();
            if (state.isAir() || !quest.block().test(state)) continue;
            if (state.hasProperty(BlockStateProperties.PERSISTENT)) {
                state = state.setValue(BlockStateProperties.PERSISTENT, true);
            }
            return state;
        }
        return null;
    }

    private static void fill(ServerLevel level, BlockPos center, ServerPlayer player, Quest quest) {
        BlockState target = sample(quest);
        if (target == null) return;
        for (int dx = -9; dx <= 9; dx += 2) {
            for (int dz = -9; dz <= 9; dz += 2) {
                if (Math.abs(dx) <= 2 && dz >= -4 && dz <= 1) continue; // место у портала
                if (water(quest) && dx >= 3) continue;
                BlockPos pos = center.offset(dx, 1, dz);
                if (!level.getBlockState(pos).isAir()) continue;
                if (player.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) < 4) continue;
                place(level, pos, target);
            }
        }
    }

    /** Ставит блок, а растениям подбирает подходящую почву. */
    private static void place(ServerLevel level, BlockPos pos, BlockState target) {
        if (!target.canSurvive(level, pos)) {
            Block[] soils = {Blocks.GRASS_BLOCK, Blocks.SAND, Blocks.FARMLAND, Blocks.MYCELIUM,
                    Blocks.END_STONE, Blocks.SOUL_SAND, Blocks.CRIMSON_NYLIUM};
            for (Block soil : soils) {
                level.setBlock(pos.below(), soil.defaultBlockState(), 18);
                if (target.canSurvive(level, pos)) break;
            }
            if (!target.canSurvive(level, pos)) {
                // тростнику нужна вода рядом с почвой
                level.setBlock(pos.below(), Blocks.SAND.defaultBlockState(), 18);
                level.setBlock(pos.below().east(), Blocks.WATER.defaultBlockState(), 18);
            }
        }
        level.setBlock(pos, target, 18);
    }

    /** Держит на арене несколько нужных мобов. */
    private static void spawn(ServerLevel level, BlockPos center, Quest quest) {
        EntityType<?> type = quest.mob();
        boolean breed = quest.type() == Quest.Type.BREED;
        int alive = level.getEntities(type, box(center), Entity::isAlive).size();
        int ready = level.getEntities(type, box(center),
                e -> e.isAlive() && e instanceof Animal animal && animal.getAge() == 0).size();
        if (breed ? (ready >= 4 || alive >= 20) : alive >= 5) return;

        int x = level.random.nextInt(13) - 6;
        int z = level.random.nextInt(5) + 3;
        BlockPos pos = center.offset(x, 1, z);
        if (water(quest)) pos = center.offset(6, -1, 0);
        if (type == EntityType.GHAST || type == EntityType.PHANTOM) pos = center.offset(x, 6, z);
        Entity entity = type.spawn(level, pos, MobSpawnType.MOB_SUMMONED);
        if (entity instanceof Mob mob) mob.setPersistenceRequired();
    }

    private static void giveSupplies(ServerPlayer player, Quest quest) {
        if (quest.type() == Quest.Type.FISH) {
            give(player, new ItemStack(Items.FISHING_ROD));
        }
        if (quest.type() == Quest.Type.BREED) {
            Item food = Items.WHEAT;
            if (quest.mob() == EntityType.PIG || quest.mob() == EntityType.RABBIT) food = Items.CARROT;
            if (quest.mob() == EntityType.CHICKEN) food = Items.WHEAT_SEEDS;
            give(player, new ItemStack(food, Math.min(64, quest.goal() * 2)));
        }
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        player.getInventory().add(stack);
        if (!stack.isEmpty()) player.drop(stack, false);
    }
}
