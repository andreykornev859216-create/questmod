package com.questmod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Зажигание портала и перенос между мирами. */
public final class Portals {
    public static final ResourceKey<Level> WORLD = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(QuestMod.ID, "quest_world"));
    private static final ResourceKey<Enchantment> FLAME = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(QuestMod.ID, "quest_flame"));

    static final Set<UUID> PENDING = new HashSet<>();
    private static final int FLOOR = 55; // высота земли в мире заданий

    private Portals() {}

    // ---------- зажигание ----------

    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.FLINT_AND_STEEL) || event.getFace() == null) return;
        if (stack.getEnchantments().keySet().stream().noneMatch(h -> h.is(FLAME))) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Level level = event.getLevel();
        BlockPos start = event.getPos().relative(event.getFace());
        if (light(level, start, Direction.Axis.X) || light(level, start, Direction.Axis.Z)) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(event.getHand()));
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean empty(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.FIRE);
    }

    private static boolean frame(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.OBSIDIAN);
    }

    /** Ищет рамку из обсидиана как у портала в Незер (внутри от 2x3). */
    private static boolean light(Level level, BlockPos start, Direction.Axis axis) {
        Direction right = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        BlockPos corner = start;
        for (int i = 0; i < 21 && empty(level, corner.below()); i++) corner = corner.below();
        for (int i = 0; i < 21 && empty(level, corner.relative(right.getOpposite())); i++) {
            corner = corner.relative(right.getOpposite());
        }
        int width = 0;
        while (width < 22 && empty(level, corner.relative(right, width))) width++;
        int height = 0;
        while (height < 22 && empty(level, corner.above(height))) height++;
        if (width < 2 || width > 21 || height < 3 || height > 21) return false;

        for (int x = 0; x < width; x++) {
            BlockPos column = corner.relative(right, x);
            if (!frame(level, column.below()) || !frame(level, column.above(height))) return false;
            for (int y = 0; y < height; y++) {
                if (!empty(level, column.above(y))) return false;
            }
        }
        for (int y = 0; y < height; y++) {
            if (!frame(level, corner.relative(right, -1).above(y))
                    || !frame(level, corner.relative(right, width).above(y))) return false;
        }
        BlockState portal = QuestMod.PORTAL.get().defaultBlockState().setValue(QuestPortalBlock.AXIS, axis);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                level.setBlock(corner.relative(right, x).above(y), portal, 18);
            }
        }
        return true;
    }

    // ---------- перенос ----------

    static void travel(ServerPlayer player) {
        CompoundTag data = QuestEvents.stats(player);
        if (player.level().dimension() == WORLD) {
            goBack(player, data);
            return;
        }
        ServerLevel target = player.server.getLevel(WORLD);
        if (target == null) {
            player.sendSystemMessage(Component.literal("Мир заданий не найден. Создайте новый мир."));
            return;
        }
        data.putString("backWorld", player.level().dimension().location().toString());
        data.putDouble("backX", player.getX());
        data.putDouble("backY", player.getY());
        data.putDouble("backZ", player.getZ());

        BlockPos arrival = new BlockPos(player.getBlockX(), FLOOR, player.getBlockZ());
        target.getChunk(arrival);
        buildReturnPortal(target, arrival);
        data.putInt("arenaX", arrival.getX());
        data.putInt("arenaZ", arrival.getZ());
        data.remove("arenaQuest");
        player.teleportTo(target, arrival.getX() + 0.5, FLOOR, arrival.getZ() + 0.5, player.getYRot(), 0);
        player.sendSystemMessage(Component.literal("❄ Добро пожаловать в мир заданий! ❄"));
    }

    private static void goBack(ServerPlayer player, CompoundTag data) {
        ServerLevel target = null;
        ResourceLocation id = ResourceLocation.tryParse(data.getString("backWorld"));
        if (id != null && data.contains("backX")) {
            target = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        }
        if (target != null) {
            player.teleportTo(target, data.getDouble("backX"), data.getDouble("backY"),
                    data.getDouble("backZ"), player.getYRot(), 0);
        } else {
            ServerLevel overworld = player.server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5,
                    player.getYRot(), 0);
        }
    }

    /** Обратный портал в трёх блоках от точки появления. */
    private static void buildReturnPortal(ServerLevel level, BlockPos arrival) {
        BlockPos base = arrival.offset(-1, 0, -3);
        if (level.getBlockState(base).is(QuestMod.PORTAL.get())) return;
        for (BlockPos pos : BlockPos.betweenClosed(arrival.offset(-1, 0, -2), arrival.offset(1, 2, 0))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        for (int x = -1; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                boolean edge = x == -1 || x == 2 || y == -1 || y == 3;
                if (edge) level.setBlock(base.offset(x, y, 0), Blocks.OBSIDIAN.defaultBlockState(), 18);
            }
        }
        BlockState portal = QuestMod.PORTAL.get().defaultBlockState();
        for (int x = 0; x <= 1; x++) {
            for (int y = 0; y <= 2; y++) {
                level.setBlock(base.offset(x, y, 0), portal, 18);
            }
        }
    }
}
