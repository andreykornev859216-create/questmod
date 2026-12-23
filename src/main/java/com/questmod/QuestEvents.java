package com.questmod;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CropBlock;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;

public final class QuestEvents {
    // Блоки, поставленные игроками: за их ломание прогресс не даётся.
    // Список очищается после перезапуска игры.
    private static final Set<GlobalPos> PLACED = new HashSet<>();

    private QuestEvents() {}

    // ---------- сохранение ----------

    private static final String SAVE_KEY = "questmod";

    private static CompoundTag data(ServerPlayer player, Zone zone) {
        CompoundTag root = player.getPersistentData();
        CompoundTag kept = root.getCompound(SAVE_KEY);
        root.put(SAVE_KEY, kept);
        CompoundTag tag = kept.getCompound(zone.name());
        kept.put(zone.name(), tag);
        return tag;
    }

    /** Переносит задания на нового персонажа после смерти или выхода из Энда. */
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(SAVE_KEY)) {
            event.getEntity().getPersistentData().put(SAVE_KEY, old.getCompound(SAVE_KEY).copy());
        }
    }

    private static Quest find(String id) {
        for (Quest q : Quests.ALL) {
            if (q.id().equals(id)) return q;
        }
        return null;
    }

    /** Текущее задание зоны; если его нет, выдаёт новое. */
    private static Quest current(ServerPlayer player, Zone zone) {
        CompoundTag tag = data(player, zone);
        Quest quest = find(tag.getString("id"));
        boolean peaceful = player.level().getDifficulty() == Difficulty.PEACEFUL;
        if (quest != null && !(peaceful && isMonsterQuest(quest))) return quest;
        return assign(player, zone, tag.getString("id"));
    }

    private static boolean isMonsterQuest(Quest q) {
        EntityType<?> mob = q.mob();
        return q.type() == Quest.Type.KILL && mob.getCategory() == MobCategory.MONSTER;
    }

    private static Quest assign(ServerPlayer player, Zone zone, String previous) {
        boolean peaceful = player.level().getDifficulty() == Difficulty.PEACEFUL;
        List<Quest> pool = Quests.ALL.stream()
                .filter(q -> q.zone() == zone && !q.id().equals(previous))
                .filter(q -> !(peaceful && isMonsterQuest(q)))
                .toList();
        Quest quest = pool.get(player.getRandom().nextInt(pool.size()));
        CompoundTag tag = data(player, zone);
        tag.putString("id", quest.id());
        tag.putInt("progress", 0);
        tag.putInt("seconds", quest.minutes() * 60);
        player.sendSystemMessage(Component.literal("Новое задание (" + zone.title + "): "
                + quest.text() + " — " + quest.goal() + " шт. за " + quest.minutes() + " мин.")
                .withStyle(ChatFormatting.GOLD));
        return quest;
    }

    // ---------- награда и наказание ----------

    private static void reward(ServerPlayer player) {
        boolean pork = player.getRandom().nextBoolean();
        ItemStack stack = pork ? new ItemStack(Items.COOKED_PORKCHOP, 2) : new ItemStack(Items.POPPY, 6);
        player.getInventory().add(stack);
        if (!stack.isEmpty()) player.drop(stack, false);
        player.sendSystemMessage(Component.literal("Задание выполнено! Приз: "
                + (pork ? "2 жареные свинины" : "6 маков")).withStyle(ChatFormatting.GREEN));
    }

    private static void punish(ServerPlayer player) {
        int ticks = 60 * 20; // 60 секунд
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 0));
        player.sendSystemMessage(Component.literal("Задание провалено! Замедление и усталость на 1 минуту.")
                .withStyle(ChatFormatting.RED));
    }

    private static boolean plays(ServerPlayer player) {
        return !player.isCreative() && !player.isSpectator() && player.isAlive();
    }

    private static void advance(ServerPlayer player, Quest quest) {
        CompoundTag tag = data(player, quest.zone());
        int progress = tag.getInt("progress") + 1;
        tag.putInt("progress", progress);
        if (progress >= quest.goal()) {
            reward(player);
            assign(player, quest.zone(), quest.id());
        }
    }

    // ---------- таймер ----------

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0 || !plays(player)) return;

        // Время идёт только у задания той зоны, где игрок находится
        Zone zone = Zone.of(player);
        Quest quest = current(player, zone);
        CompoundTag tag = data(player, zone);
        int seconds = tag.getInt("seconds") - 1;
        tag.putInt("seconds", seconds);
        if (seconds <= 0) {
            punish(player);
            assign(player, zone, quest.id());
            return;
        }
        player.displayClientMessage(Component.literal(String.format("%s: %s %d/%d | %d:%02d",
                zone.title, quest.text(), tag.getInt("progress"), quest.goal(),
                seconds / 60, seconds % 60)), true);
    }

    // ---------- прогресс ----------

    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !plays(player)) return;
        GlobalPos pos = GlobalPos.of(player.level().dimension(), event.getPos());
        boolean placed = PLACED.remove(pos);
        if (placed && !(event.getState().getBlock() instanceof CropBlock)) return;
        Quest quest = current(player, Zone.of(player));
        if (quest.type() == Quest.Type.MINE && quest.block().test(event.getState())) {
            advance(player, quest);
        }
    }

    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PLACED.add(GlobalPos.of(player.level().dimension(), event.getPos().immutable()));
        }
    }

    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !plays(player)) return;
        Quest quest = current(player, Zone.of(player));
        if (quest.type() == Quest.Type.KILL && event.getEntity().getType() == quest.mob()) {
            advance(player, quest);
        }
    }

    public static void onBreed(BabyEntitySpawnEvent event) {
        if (!(event.getCausedByPlayer() instanceof ServerPlayer player) || !plays(player)) return;
        Quest quest = current(player, Zone.of(player));
        if (quest.type() == Quest.Type.BREED && event.getParentA().getType() == quest.mob()) {
            advance(player, quest);
        }
    }

    public static void onFish(ItemFishedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !plays(player)) return;
        Quest quest = current(player, Zone.of(player));
        if (quest.type() == Quest.Type.FISH) advance(player, quest);
    }

    // ---------- команда /quest ----------

    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("quest").executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            Zone zone = Zone.of(player);
            Quest quest = current(player, zone);
            CompoundTag tag = data(player, zone);
            int seconds = tag.getInt("seconds");
            player.sendSystemMessage(Component.literal(zone.title + ": " + quest.text() + " "
                    + tag.getInt("progress") + "/" + quest.goal() + ", осталось "
                    + (seconds / 60) + " мин. " + (seconds % 60) + " сек."));
            return 1;
        }));
    }
}
