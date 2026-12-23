package com.questmod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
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

    // Полоса вверху экрана, своя у каждого игрока
    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    private QuestEvents() {}

    // ---------- полоса с заданием ----------

    private static void showBar(ServerPlayer player, Component text, float filled,
                                BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
        ServerBossEvent bar = BARS.computeIfAbsent(player.getUUID(),
                id -> new ServerBossEvent(text, color, overlay));
        bar.setName(text);
        bar.setColor(color);
        bar.setOverlay(overlay);
        bar.setProgress(Math.max(0.0F, Math.min(1.0F, filled)));
        bar.addPlayer(player);
    }

    private static void hideBar(UUID id) {
        ServerBossEvent bar = BARS.remove(id);
        if (bar != null) bar.removeAllPlayers();
    }

    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        hideBar(event.getEntity().getUUID());
    }

    private static BossEvent.BossBarColor color(Zone zone) {
        return switch (zone) {
            case SURFACE -> BossEvent.BossBarColor.GREEN;
            case MINE -> BossEvent.BossBarColor.YELLOW;
            case NETHER -> BossEvent.BossBarColor.RED;
            case END -> BossEvent.BossBarColor.PURPLE;
        };
    }

    private static Component title(ServerPlayer player, Zone zone, Quest quest, int progress, int seconds) {
        String stars = "★".repeat(level(player)) + "☆".repeat(3 - level(player));
        return Component.literal(stars + " ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(zone.title + ": ").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(quest.text() + " ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal(progress + "/" + quest.goal()).withStyle(ChatFormatting.GREEN))
                .append(Component.literal(String.format("  ⌛ %d:%02d", seconds / 60, seconds % 60))
                        .withStyle(seconds <= 60 ? ChatFormatting.RED : ChatFormatting.GRAY));
    }

    // ---------- сохранение ----------

    private static final String SAVE_KEY = "questmod";
    private static final int START_DELAY = 5 * 60; // первые 5 минут без заданий

    private static final int BREAK_TIME = 2 * 60; // перерыв между заданиями

    private static final Set<Item> IRON_TOOLS = Set.of(
            Items.IRON_PICKAXE, Items.IRON_SWORD, Items.IRON_AXE);
    private static final Set<Item> DIAMOND_TOOLS = Set.of(
            Items.DIAMOND_PICKAXE, Items.DIAMOND_SWORD, Items.DIAMOND_AXE,
            Items.NETHERITE_PICKAXE, Items.NETHERITE_SWORD, Items.NETHERITE_AXE);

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
        hideBar(event.getOriginal().getUUID());
        CompoundTag old = event.getOriginal().getPersistentData();
        if (old.contains(SAVE_KEY)) {
            event.getEntity().getPersistentData().put(SAVE_KEY, old.getCompound(SAVE_KEY).copy());
        }
    }

    /** Общий прогресс игрока: время, уровень, сколько заданий выполнено. */
    private static CompoundTag stats(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        CompoundTag kept = root.getCompound(SAVE_KEY);
        root.put(SAVE_KEY, kept);
        return kept;
    }

    private static int level(ServerPlayer player) {
        return Math.max(1, stats(player).getInt("level"));
    }

    private static String levelName(int level) {
        return level == 3 ? "алмазный" : level == 2 ? "железный" : "начальный";
    }

    /** Уровень по лучшему инструменту. Один раз достигнутый уровень не понижается. */
    private static void updateLevel(ServerPlayer player) {
        int found = 1;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            Item item = inventory.getItem(i).getItem();
            if (DIAMOND_TOOLS.contains(item)) found = 3;
            else if (IRON_TOOLS.contains(item)) found = Math.max(found, 2);
        }
        if (found > level(player)) {
            stats(player).putInt("level", found);
            player.sendSystemMessage(Component.literal("Новый уровень: " + levelName(found)
                    + "! Задания стали сложнее.").withStyle(ChatFormatting.AQUA));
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
        if (quest != null && quest.level() == level(player) && !(peaceful && isMonsterQuest(quest))) return quest;
        String id = tag.getString("id");
        return assign(player, zone, id.isEmpty() ? tag.getString("last") : id);
    }

    private static boolean isMonsterQuest(Quest q) {
        EntityType<?> mob = q.mob();
        return q.type() == Quest.Type.KILL && mob.getCategory() == MobCategory.MONSTER;
    }

    private static Quest assign(ServerPlayer player, Zone zone, String previous) {
        boolean peaceful = player.level().getDifficulty() == Difficulty.PEACEFUL;
        int level = level(player);
        List<Quest> suitable = Quests.ALL.stream()
                .filter(q -> q.zone() == zone && q.level() == level)
                .filter(q -> !(peaceful && isMonsterQuest(q)))
                .toList();
        List<Quest> fresh = suitable.stream().filter(q -> !q.id().equals(previous)).toList();
        // Если подходящее задание всего одно, повторяем его
        List<Quest> pool = fresh.isEmpty() ? suitable : fresh;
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
        stats(player).putInt("done", stats(player).getInt("done") + 1);
        boolean pork = player.getRandom().nextBoolean();
        ItemStack stack = pork ? new ItemStack(Items.COOKED_PORKCHOP, 2) : new ItemStack(Items.POPPY, 6);
        player.getInventory().add(stack);
        if (!stack.isEmpty()) player.drop(stack, false);
        player.sendSystemMessage(Component.literal("Задание выполнено! Приз: "
                + (pork ? "2 жареные свинины" : "6 маков")).withStyle(ChatFormatting.GREEN));
    }

    private static void punish(ServerPlayer player) {
        stats(player).putInt("failed", stats(player).getInt("failed") + 1);
        int ticks = 60 * 20; // 60 секунд
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, ticks, 0));
        player.sendSystemMessage(Component.literal("Задание провалено! Замедление и усталость на 1 минуту.")
                .withStyle(ChatFormatting.RED));
    }

    /** Закрывает задание и начинает перерыв. Новое выдастся после него. */
    private static void startBreak(ServerPlayer player, Quest quest) {
        CompoundTag tag = data(player, quest.zone());
        tag.putString("last", quest.id());
        tag.remove("id");
        stats(player).putInt("pause", BREAK_TIME);
    }

    private static boolean plays(ServerPlayer player) {
        return survival(player) && stats(player).getInt("played") >= START_DELAY
                && stats(player).getInt("pause") <= 0;
    }

    private static boolean survival(ServerPlayer player) {
        return !player.isCreative() && !player.isSpectator() && player.isAlive();
    }

    private static void advance(ServerPlayer player, Quest quest) {
        CompoundTag tag = data(player, quest.zone());
        int progress = tag.getInt("progress") + 1;
        tag.putInt("progress", progress);
        if (progress >= quest.goal()) {
            reward(player);
            startBreak(player, quest);
        }
    }

    // ---------- таймер ----------

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0) return;
        if (!survival(player)) {
            hideBar(player.getUUID());
            return;
        }

        int played = stats(player).getInt("played");
        if (played < START_DELAY) {
            stats(player).putInt("played", played + 1);
            int left = START_DELAY - played - 1;
            showBar(player, Component.literal(String.format("⌛ Задания начнутся через %d:%02d",
                    left / 60, left % 60)).withStyle(ChatFormatting.AQUA),
                    (played + 1) / (float) START_DELAY,
                    BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
            return;
        }
        updateLevel(player);

        int pause = stats(player).getInt("pause");
        if (pause > 0) {
            stats(player).putInt("pause", pause - 1);
            showBar(player, Component.literal(String.format("Перерыв: следующее задание через %d:%02d",
                    pause / 60, pause % 60)).withStyle(ChatFormatting.AQUA),
                    pause / (float) BREAK_TIME,
                    BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
            return;
        }

        // Время идёт только у задания той зоны, где игрок находится
        Zone zone = Zone.of(player);
        Quest quest = current(player, zone);
        CompoundTag tag = data(player, zone);
        int seconds = tag.getInt("seconds") - 1;
        tag.putInt("seconds", seconds);
        if (seconds <= 0) {
            punish(player);
            startBreak(player, quest);
            return;
        }
        int progress = tag.getInt("progress");
        showBar(player, title(player, zone, quest, progress, seconds),
                progress / (float) quest.goal(), color(zone), BossEvent.BossBarOverlay.NOTCHED_10);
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
            int played = stats(player).getInt("played");
            if (played < START_DELAY) {
                int left = START_DELAY - played;
                player.sendSystemMessage(Component.literal(String.format(
                        "Задания начнутся через %d:%02d", left / 60, left % 60)));
                return 1;
            }
            int pause = stats(player).getInt("pause");
            if (pause > 0) {
                player.sendSystemMessage(Component.literal(String.format(
                        "Перерыв: следующее задание через %d:%02d. Выполнено: %d, провалено: %d",
                        pause / 60, pause % 60, stats(player).getInt("done"),
                        stats(player).getInt("failed"))));
                return 1;
            }
            Zone zone = Zone.of(player);
            Quest quest = current(player, zone);
            CompoundTag tag = data(player, zone);
            int seconds = tag.getInt("seconds");
            player.sendSystemMessage(Component.literal(zone.title + ": " + quest.text() + " "
                    + tag.getInt("progress") + "/" + quest.goal() + ", осталось "
                    + (seconds / 60) + " мин. " + (seconds % 60) + " сек."));
            player.sendSystemMessage(Component.literal("Уровень: " + levelName(level(player))
                    + ". Выполнено: " + stats(player).getInt("done")
                    + ", провалено: " + stats(player).getInt("failed")));
            return 1;
        }));
    }
}
