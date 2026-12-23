package com.questmod;

import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;

/**
 * Список всех заданий. Чтобы добавить своё, допишите строку:
 * уникальный id, зона, уровень (1, 2 или 3), текст, сколько нужно, сколько минут, цель.
 */
public final class Quests {
    public static final List<Quest> ALL = List.of(
        // ПОВЕРХНОСТЬ, уровень 1 (дерево и камень)
        Quest.kill("s1_cow", Zone.SURFACE, 1, "Убей коров", 5, 10, EntityType.COW),
        Quest.kill("s1_sheep", Zone.SURFACE, 1, "Убей овец", 5, 10, EntityType.SHEEP),
        Quest.kill("s1_pig", Zone.SURFACE, 1, "Убей свиней", 5, 10, EntityType.PIG),
        Quest.mine("s1_logs", Zone.SURFACE, 1, "Сруби брёвна", 20, 10, s -> s.is(BlockTags.LOGS)),
        Quest.mine("s1_sand", Zone.SURFACE, 1, "Накопай песка", 24, 10, s -> s.is(Blocks.SAND)),

        // ПОВЕРХНОСТЬ, уровень 2 (железо)
        Quest.kill("s2_zombie", Zone.SURFACE, 2, "Убей зомби", 8, 20, EntityType.ZOMBIE),
        Quest.kill("s2_skeleton", Zone.SURFACE, 2, "Убей скелетов", 7, 20, EntityType.SKELETON),
        Quest.kill("s2_spider", Zone.SURFACE, 2, "Убей пауков", 7, 20, EntityType.SPIDER),
        Quest.mine("s2_wheat", Zone.SURFACE, 2, "Собери спелую пшеницу", 24, 20, s -> s.getBlock() == Blocks.WHEAT && ((CropBlock) Blocks.WHEAT).isMaxAge(s)),
        Quest.breed("s2_cows", Zone.SURFACE, 2, "Разведи коров (телят)", 4, 15, EntityType.COW),
        Quest.fish("s2_fish", Zone.SURFACE, 2, "Вылови что-нибудь удочкой", 8, 12),

        // ПОВЕРХНОСТЬ, уровень 3 (алмазы и незерит)
        Quest.kill("s3_creeper", Zone.SURFACE, 3, "Убей криперов", 8, 20, EntityType.CREEPER),
        Quest.kill("s3_enderman", Zone.SURFACE, 3, "Убей эндерменов", 5, 25, EntityType.ENDERMAN),
        Quest.kill("s3_witch", Zone.SURFACE, 3, "Убей ведьм", 2, 30, EntityType.WITCH),
        Quest.mine("s3_logs", Zone.SURFACE, 3, "Сруби брёвна", 96, 12, s -> s.is(BlockTags.LOGS)),
        Quest.mine("s3_wheat", Zone.SURFACE, 3, "Собери спелую пшеницу", 48, 25, s -> s.getBlock() == Blocks.WHEAT && ((CropBlock) Blocks.WHEAT).isMaxAge(s)),

        // ШАХТА, уровень 1
        Quest.mine("m1_coal", Zone.MINE, 1, "Добудь угольную руду", 10, 12, s -> s.is(BlockTags.COAL_ORES)),
        Quest.mine("m1_copper", Zone.MINE, 1, "Добудь медную руду", 8, 12, s -> s.is(BlockTags.COPPER_ORES)),
        Quest.mine("m1_stone", Zone.MINE, 1, "Накопай камня или сланца", 48, 8, s -> s.is(BlockTags.BASE_STONE_OVERWORLD)),
        Quest.mine("m1_iron", Zone.MINE, 1, "Добудь железную руду", 5, 15, s -> s.is(BlockTags.IRON_ORES)),

        // ШАХТА, уровень 2
        Quest.mine("m2_iron", Zone.MINE, 2, "Добудь железную руду", 16, 15, s -> s.is(BlockTags.IRON_ORES)),
        Quest.mine("m2_gold", Zone.MINE, 2, "Добудь золотую руду", 8, 20, s -> s.is(BlockTags.GOLD_ORES)),
        Quest.mine("m2_redstone", Zone.MINE, 2, "Добудь редстоуновую руду", 10, 18, s -> s.is(BlockTags.REDSTONE_ORES)),
        Quest.mine("m2_diamond", Zone.MINE, 2, "Добудь алмазную руду", 3, 25, s -> s.is(BlockTags.DIAMOND_ORES)),
        Quest.kill("m2_zombie", Zone.MINE, 2, "Убей зомби в пещерах", 8, 15, EntityType.ZOMBIE),

        // ШАХТА, уровень 3
        Quest.mine("m3_diamond", Zone.MINE, 3, "Добудь алмазную руду", 10, 25, s -> s.is(BlockTags.DIAMOND_ORES)),
        Quest.mine("m3_obsidian", Zone.MINE, 3, "Добудь обсидиан", 14, 20, s -> s.is(Blocks.OBSIDIAN)),
        Quest.mine("m3_stone", Zone.MINE, 3, "Накопай камня или сланца", 192, 10, s -> s.is(BlockTags.BASE_STONE_OVERWORLD)),
        Quest.kill("m3_creeper", Zone.MINE, 3, "Убей криперов", 7, 20, EntityType.CREEPER),
        Quest.kill("m3_skeleton", Zone.MINE, 3, "Убей скелетов в пещерах", 12, 18, EntityType.SKELETON),

        // НЕЗЕР, уровень 1
        Quest.mine("n1_rack", Zone.NETHER, 1, "Накопай незерака", 32, 8, s -> s.is(Blocks.NETHERRACK)),
        Quest.mine("n1_quartz", Zone.NETHER, 1, "Добудь кварцевую руду", 8, 12, s -> s.is(Blocks.NETHER_QUARTZ_ORE)),
        Quest.kill("n1_piglin", Zone.NETHER, 1, "Убей зомби-пиглинов", 2, 15, EntityType.ZOMBIFIED_PIGLIN),

        // НЕЗЕР, уровень 2
        Quest.mine("n2_quartz", Zone.NETHER, 2, "Добудь кварцевую руду", 24, 12, s -> s.is(Blocks.NETHER_QUARTZ_ORE)),
        Quest.mine("n2_glow", Zone.NETHER, 2, "Сломай блоки светокамня", 10, 15, s -> s.is(Blocks.GLOWSTONE)),
        Quest.kill("n2_piglin", Zone.NETHER, 2, "Убей зомби-пиглинов", 6, 15, EntityType.ZOMBIFIED_PIGLIN),
        Quest.kill("n2_hoglin", Zone.NETHER, 2, "Убей хоглинов", 3, 20, EntityType.HOGLIN),

        // НЕЗЕР, уровень 3
        Quest.mine("n3_debris", Zone.NETHER, 3, "Добудь древние обломки", 2, 30, s -> s.is(Blocks.ANCIENT_DEBRIS)),
        Quest.mine("n3_quartz", Zone.NETHER, 3, "Добудь кварцевую руду", 64, 20, s -> s.is(Blocks.NETHER_QUARTZ_ORE)),
        Quest.kill("n3_blaze", Zone.NETHER, 3, "Убей ифритов", 6, 30, EntityType.BLAZE),
        Quest.kill("n3_wither", Zone.NETHER, 3, "Убей визер-скелетов", 4, 30, EntityType.WITHER_SKELETON),

        // ЭНД, уровень 1
        Quest.mine("e1_stone", Zone.END, 1, "Накопай эндерняка", 32, 10, s -> s.is(Blocks.END_STONE)),
        Quest.kill("e1_enderman", Zone.END, 1, "Убей эндерменов", 2, 15, EntityType.ENDERMAN),

        // ЭНД, уровень 2
        Quest.mine("e2_stone", Zone.END, 2, "Накопай эндерняка", 96, 12, s -> s.is(Blocks.END_STONE)),
        Quest.kill("e2_enderman", Zone.END, 2, "Убей эндерменов", 7, 15, EntityType.ENDERMAN),

        // ЭНД, уровень 3
        Quest.mine("e3_chorus", Zone.END, 3, "Сломай стебли хоруса", 32, 25, s -> s.is(Blocks.CHORUS_PLANT)),
        Quest.kill("e3_enderman", Zone.END, 3, "Убей эндерменов", 14, 20, EntityType.ENDERMAN),
        Quest.kill("e3_shulker", Zone.END, 3, "Убей шалкеров", 4, 30, EntityType.SHULKER)
    );

    private Quests() {}
}
