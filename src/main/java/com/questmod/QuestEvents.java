package com.questmod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
        bar.setName(Component.literal("❄ ").withStyle(ChatFormatting.WHITE)
                .append(text)
                .append(Component.literal(" ❄").withStyle(ChatFormatting.WHITE)));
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
            case QUEST -> BossEvent.BossBarColor.PINK;
        };
    }

    private static Component title(ServerPlayer player, Zone zone, Quest quest, int progress, int seconds) {
        String stars = "★".repeat(level(player)) + "☆".repeat(3 - level(player));
        return Component.literal(stars + " ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(zone.title + ": ").withStyle(ChatFormatting.AQUA))
                .append(Component.literal(quest.text() + " ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal(progress + "/" + quest.goal()).withStyle(ChatFormatting.GREEN))
                .append(Component.literal(seconds < 0 ? "  ∞"
                                : String.format("  ⌛ %d:%02d", seconds / 60, seconds % 60))
                        .withStyle(seconds >= 0 && seconds <= 60 ? ChatFormatting.RED : ChatFormatting.GRAY));
    }

    // ---------- сохранение ----------

    private static final String SAVE_KEY = "questmod";
    private static final int START_DELAY = 5 * 60; // первые 5 минут без заданий

    private static final int BREAK_TIME = 2 * 60; // перерыв между заданиями

    private static final int MAX_STRIKES = 10; // после стольких провалов остаётся полсердца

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
    static CompoundTag stats(ServerPlayer player) {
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
        if (quest != null && (zone == Zone.QUEST || quest.level() == level(player))
                && !(peaceful && isMonsterQuest(quest))) return quest;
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
                .filter(q -> zone == Zone.QUEST || (q.zone() == zone && q.level() == level))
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
                + quest.text() + " — " + quest.goal() + " шт."
                + (zone == Zone.QUEST ? " без ограничения времени." : " за " + quest.minutes() + " мин."))
                .withStyle(ChatFormatting.GOLD));
        return quest;
    }

    // ---------- награда и наказание ----------

    private record Prize(Item item, int count, String text, int level) {}

    private static final List<Prize> PRIZES = List.of(
            new Prize(Items.COOKED_PORKCHOP, 2, "2 жареные свинины", 1),
            new Prize(Items.POPPY, 6, "6 маков", 1),
            new Prize(Items.BREAD, 4, "4 хлеба", 1),
            new Prize(Items.APPLE, 5, "5 яблок", 1),
            new Prize(Items.TORCH, 24, "24 факела", 1),
            new Prize(Items.ARROW, 16, "16 стрел", 1),
            new Prize(Items.COOKED_BEEF, 4, "4 стейка", 2),
            new Prize(Items.IRON_INGOT, 4, "4 железных слитка", 2),
            new Prize(Items.EMERALD, 5, "5 изумрудов", 2),
            new Prize(Items.GOLDEN_CARROT, 6, "6 золотых морковок", 2),
            new Prize(Items.EXPERIENCE_BOTTLE, 8, "8 пузырьков опыта", 2),
            new Prize(Items.DIAMOND, 2, "2 алмаза", 3),
            new Prize(Items.GOLDEN_APPLE, 2, "2 золотых яблока", 3),
            new Prize(Items.ENDER_PEARL, 4, "4 эндер-жемчуга", 3));

    private static void reward(ServerPlayer player) {
        stats(player).putInt("done", stats(player).getInt("done") + 1);
        int level = level(player);
        List<Prize> pool = PRIZES.stream().filter(p -> p.level() <= level).toList();
        Prize prize = pool.get(player.getRandom().nextInt(pool.size()));
        ItemStack stack = new ItemStack(prize.item(), prize.count());
        player.getInventory().add(stack);
        if (!stack.isEmpty()) player.drop(stack, false);
        player.sendSystemMessage(Component.literal("Задание выполнено! Приз: " + prize.text())
                .withStyle(ChatFormatting.GREEN));
        heal(player);
    }

    private static void punish(ServerPlayer player) {
        stats(player).putInt("failed", stats(player).getInt("failed") + 1);
        int ticks = 60 * 20; // 60 секунд
        String text;
        switch (player.getRandom().nextInt(6)) {
            case 0 -> {
                effect(player, MobEffects.MOVEMENT_SLOWDOWN, ticks);
                effect(player, MobEffects.DIG_SLOWDOWN, ticks);
                text = "замедление и усталость";
            }
            case 1 -> {
                effect(player, MobEffects.WEAKNESS, ticks);
                text = "слабость";
            }
            case 2 -> {
                effect(player, MobEffects.HUNGER, ticks / 2);
                text = "голод";
            }
            case 3 -> {
                effect(player, MobEffects.CONFUSION, ticks / 3);
                text = "тошнота";
            }
            case 4 -> {
                effect(player, MobEffects.BLINDNESS, ticks / 3);
                text = "слепота";
            }
            default -> {
                effect(player, MobEffects.POISON, ticks / 6);
                text = "отравление";
            }
        }
        player.sendSystemMessage(Component.literal("Задание провалено! Наказание: " + text + ".")
                .withStyle(ChatFormatting.RED));
        strike(player);
    }

    private static void effect(ServerPlayer player, Holder<MobEffect> type, int ticks) {
        player.addEffect(new MobEffectInstance(type, ticks, 0));
    }

    // ---------- сердца ----------
    // curse: 0 - всё в порядке, 1 - полсердца, 2 - пять сердец

    private static void strike(ServerPlayer player) {
        CompoundTag stats = stats(player);
        if (stats.getInt("curse") == 1) return;
        int strikes = stats.getInt("strikes") + 1;
        if (strikes >= MAX_STRIKES) {
            stats.putInt("strikes", 0);
            stats.putInt("curse", 1);
            applyHealth(player);
            player.sendSystemMessage(Component.literal(
                    "Провалено 10 заданий! У вас осталось полсердца. Выполните задание, чтобы вернуть 5 сердец.")
                    .withStyle(ChatFormatting.DARK_RED));
        } else {
            stats.putInt("strikes", strikes);
            player.sendSystemMessage(Component.literal("Провалов: " + strikes + " из " + MAX_STRIKES)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** Выполненное задание возвращает сначала 5 сердец, следующее - все 10. */
    private static void heal(ServerPlayer player) {
        CompoundTag stats = stats(player);
        int curse = stats.getInt("curse");
        if (curse == 1) {
            stats.putInt("curse", 2);
            applyHealth(player);
            player.setHealth(10.0F);
            player.sendSystemMessage(Component.literal(
                    "Вам вернули 5 сердец! Ещё одно задание вернёт все 10.").withStyle(ChatFormatting.GREEN));
        } else if (curse == 2) {
            stats.putInt("curse", 0);
            AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.setBaseValue(20.0);
            player.setHealth(20.0F);
            player.sendSystemMessage(Component.literal("Все сердца вернулись!")
                    .withStyle(ChatFormatting.GREEN));
        }
    }

    /** Вызывается постоянно, чтобы наказание не пропадало после смерти. */
    private static void applyHealth(ServerPlayer player) {
        int curse = stats(player).getInt("curse");
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (curse == 0 || health == null) return;
        float max = curse == 1 ? 1.0F : 10.0F;
        health.setBaseValue(max);
        if (player.getHealth() > max) player.setHealth(max);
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
                && (Zone.of(player) == Zone.QUEST || stats(player).getInt("pause") <= 0);
    }

    private static boolean survival(ServerPlayer player) {
        return !player.isCreative() && !player.isSpectator() && player.isAlive();
    }

    private static void advance(ServerPlayer player, Quest quest) {
        Zone zone = Zone.of(player);
        CompoundTag tag = data(player, zone);
        int progress = tag.getInt("progress") + 1;
        tag.putInt("progress", progress);
        if (progress >= quest.goal()) {
            reward(player);
            if (zone == Zone.QUEST) {
                tag.putString("last", quest.id());
                tag.remove("id");
            } else {
                startBreak(player, quest);
            }
        }
    }

    // ---------- таймер ----------

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (Portals.PENDING.remove(player.getUUID())) Portals.travel(player);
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
        applyHealth(player);

        int pause = stats(player).getInt("pause");
        if (pause > 0 && Zone.of(player) != Zone.QUEST) {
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
        if (zone == Zone.QUEST) {
            // Мир заданий: арена под задание, без таймера и перерывов
            Arena.update(player, quest);
            int done = tag.getInt("progress");
            showBar(player, title(player, zone, quest, done, -1),
                    done / (float) quest.goal(), color(zone), BossEvent.BossBarOverlay.NOTCHED_10);
            return;
        }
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
            if (pause > 0 && Zone.of(player) != Zone.QUEST) {
                player.sendSystemMessage(Component.literal(String.format(
                        "Перерыв: следующее задание через %d:%02d. Выполнено: %d, провалено: %d, до потери сердец: %d",
                        pause / 60, pause % 60, stats(player).getInt("done"),
                        stats(player).getInt("failed"),
                        MAX_STRIKES - stats(player).getInt("strikes"))));
                return 1;
            }
            Zone zone = Zone.of(player);
            Quest quest = current(player, zone);
            CompoundTag tag = data(player, zone);
            int seconds = tag.getInt("seconds");
            player.sendSystemMessage(Component.literal(zone.title + ": " + quest.text() + " "
                    + tag.getInt("progress") + "/" + quest.goal()
                    + (zone == Zone.QUEST ? ", без ограничения времени"
                    : ", осталось " + (seconds / 60) + " мин. " + (seconds % 60) + " сек.")));
            player.sendSystemMessage(Component.literal("Уровень: " + levelName(level(player))
                    + ". Выполнено: " + stats(player).getInt("done")
                    + ", провалено: " + stats(player).getInt("failed")
                    + ", до потери сердец: " + (MAX_STRIKES - stats(player).getInt("strikes"))));
            return 1;
        }));
    }
}
