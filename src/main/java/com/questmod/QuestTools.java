package com.questmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;

/** Инструменты, которые выдаются на время задания в мире заданий. */
public final class QuestTools {
    private static final String MARK = "questmod_tool"; // в метке хранится номер задания

    private QuestTools() {}

    static boolean isQuestItem(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).contains(MARK);
    }

    private static String questOf(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(MARK);
    }

    /** Инструменты (без расходников), нужные для задания. */
    private static List<Item> tools(Quest quest, BlockState target) {
        List<Item> list = new ArrayList<>();
        if (quest.type() == Quest.Type.FISH) list.add(Items.FISHING_ROD);
        if (quest.type() == Quest.Type.KILL) {
            list.add(Items.DIAMOND_SWORD);
            if (flies(quest)) list.add(Items.BOW);
        }
        if (quest.type() == Quest.Type.MINE && target != null) {
            if (target.is(BlockTags.MINEABLE_WITH_PICKAXE)) list.add(Items.DIAMOND_PICKAXE);
            else if (target.is(BlockTags.MINEABLE_WITH_AXE)) list.add(Items.DIAMOND_AXE);
            else if (target.is(BlockTags.MINEABLE_WITH_SHOVEL)) list.add(Items.DIAMOND_SHOVEL);
            else if (target.is(BlockTags.MINEABLE_WITH_HOE) || target.getBlock() instanceof CropBlock) {
                list.add(Items.DIAMOND_HOE);
            } else if (target.is(BlockTags.WOOL)) list.add(Items.SHEARS);
            else list.add(Items.DIAMOND_SWORD);
        }
        return list;
    }

    private static boolean flies(Quest quest) {
        EntityType<?> mob = quest.mob();
        return mob == EntityType.GHAST || mob == EntityType.BLAZE || mob == EntityType.PHANTOM;
    }

    /** Новое задание: старое забираем и выдаём всё нужное. */
    static void giveAll(ServerPlayer player, Quest quest, BlockState target) {
        removeIf(player, null);
        for (Item item : tools(quest, target)) {
            give(player, quest, new ItemStack(item));
        }
        if (quest.type() == Quest.Type.KILL && flies(quest)) {
            give(player, quest, new ItemStack(Items.ARROW, 64));
        }
        if (quest.type() == Quest.Type.BREED) {
            Item food = Items.WHEAT;
            if (quest.mob() == EntityType.PIG || quest.mob() == EntityType.RABBIT) food = Items.CARROT;
            if (quest.mob() == EntityType.CHICKEN) food = Items.WHEAT_SEEDS;
            give(player, quest, new ItemStack(food, Math.min(64, quest.goal() * 2)));
        }
    }

    /** Если инструмент выбросили или он пропал, выдаём снова. */
    static void restoreTools(ServerPlayer player, Quest quest, BlockState target) {
        Inventory inventory = player.getInventory();
        for (Item item : tools(quest, target)) {
            ItemStack carried = player.containerMenu.getCarried();
            boolean has = isQuestItem(carried) && carried.is(item);
            for (int i = 0; i < inventory.getContainerSize() && !has; i++) {
                ItemStack stack = inventory.getItem(i);
                has = isQuestItem(stack) && stack.is(item);
            }
            if (!has) give(player, quest, new ItemStack(item));
        }
    }

    private static void give(ServerPlayer player, Quest quest, ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        tag.putString(MARK, quest.id());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal("Задание: ").append(stack.getItem().getDescription()));
        if (stack.isDamageableItem()) stack.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        if (!player.getInventory().add(stack)) {
            player.displayClientMessage(Component.literal("Освободите место в инвентаре!"), true);
        }
    }

    /** Забирает вещи от закончившихся заданий, а вне мира заданий - все выданные. */
    static void clean(ServerPlayer player) {
        String active = null;
        if (Zone.of(player) == Zone.QUEST) {
            active = QuestEvents.stats(player).getCompound(Zone.QUEST.name()).getString("id");
        }
        removeIf(player, active);
    }

    /** Убирает все выданные вещи, кроме вещей задания keep. */
    private static void removeIf(ServerPlayer player, String keep) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (isQuestItem(stack) && !questOf(stack).equals(keep)) inventory.setItem(i, ItemStack.EMPTY);
        }
        ItemStack carried = player.containerMenu.getCarried();
        if (isQuestItem(carried) && !questOf(carried).equals(keep)) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
    }

    /** Выданную вещь нельзя выбросить или потерять: на земле она сразу исчезает. */
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity item && isQuestItem(item.getItem())) {
            event.setCanceled(true);
        }
    }
}
