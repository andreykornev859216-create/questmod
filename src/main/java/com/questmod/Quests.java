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
        Quest.kill("e3_shulker", Zone.END, 3, "Убей шалкеров", 4, 30, EntityType.SHULKER),

        // ДОПОЛНИТЕЛЬНЫЕ ЗАДАНИЯ
        Quest.kill("x1_chicken", Zone.SURFACE, 1, "Убей куриц", 6, 10, EntityType.CHICKEN),
        Quest.mine("x1_dirt", Zone.SURFACE, 1, "Накопай земли", 32, 8, s -> s.is(Blocks.DIRT)),
        Quest.mine("x1_leaves", Zone.SURFACE, 1, "Сломай листву", 30, 8, s -> s.is(BlockTags.LEAVES)),
        Quest.mine("x1_flowers", Zone.SURFACE, 1, "Собери маленькие цветы", 8, 12, s -> s.is(BlockTags.SMALL_FLOWERS)),
        Quest.mine("x2_gravel", Zone.SURFACE, 2, "Накопай гравия", 32, 12, s -> s.is(Blocks.GRAVEL)),
        Quest.mine("x2_cane", Zone.SURFACE, 2, "Собери сахарный тростник", 16, 15, s -> s.is(Blocks.SUGAR_CANE)),
        Quest.mine("x2_pumpkin", Zone.SURFACE, 2, "Собери тыквы", 6, 25, s -> s.is(Blocks.PUMPKIN)),
        Quest.mine("x3_melon", Zone.SURFACE, 3, "Сломай арбузы", 8, 30, s -> s.is(Blocks.MELON)),
        Quest.kill("x3_zombie", Zone.SURFACE, 3, "Убей зомби", 20, 25, EntityType.ZOMBIE),
        Quest.kill("x3_skeleton", Zone.SURFACE, 3, "Убей скелетов", 15, 25, EntityType.SKELETON),
        Quest.mine("x1_dripstone", Zone.MINE, 1, "Накопай камня", 32, 8, s -> s.is(Blocks.STONE)),
        Quest.kill("x1_zombie", Zone.MINE, 1, "Убей зомби в пещерах", 3, 15, EntityType.ZOMBIE),
        Quest.mine("x2_lapis", Zone.MINE, 2, "Добудь лазуритовую руду", 6, 20, s -> s.is(BlockTags.LAPIS_ORES)),
        Quest.kill("x2_spider", Zone.MINE, 2, "Убей пауков в пещерах", 6, 18, EntityType.SPIDER),
        Quest.kill("x2_skeleton", Zone.MINE, 2, "Убей скелетов в пещерах", 7, 18, EntityType.SKELETON),
        Quest.mine("x3_gold", Zone.MINE, 3, "Добудь золотую руду", 16, 25, s -> s.is(BlockTags.GOLD_ORES)),
        Quest.kill("x3_zombie_m", Zone.MINE, 3, "Убей зомби в пещерах", 18, 20, EntityType.ZOMBIE),
        Quest.mine("x1_soul", Zone.NETHER, 1, "Накопай песка душ", 12, 15, s -> s.is(Blocks.SOUL_SAND)),
        Quest.mine("x1_basalt", Zone.NETHER, 1, "Накопай базальта", 24, 12, s -> s.is(Blocks.BASALT)),
        Quest.mine("x2_gold", Zone.NETHER, 2, "Добудь незерскую золотую руду", 16, 15, s -> s.is(Blocks.NETHER_GOLD_ORE)),
        Quest.mine("x2_black", Zone.NETHER, 2, "Накопай чернита", 40, 15, s -> s.is(Blocks.BLACKSTONE)),
        Quest.kill("x2_magma", Zone.NETHER, 2, "Убей магмовые кубы", 5, 20, EntityType.MAGMA_CUBE),
        Quest.kill("x3_ghast", Zone.NETHER, 3, "Убей гастов", 2, 30, EntityType.GHAST),
        Quest.kill("x3_piglin", Zone.NETHER, 3, "Убей зомби-пиглинов", 15, 20, EntityType.ZOMBIFIED_PIGLIN),
        Quest.mine("x1_obsidian_e", Zone.END, 1, "Накопай эндерняка", 16, 10, s -> s.is(Blocks.END_STONE)),
        Quest.mine("x2_chorus", Zone.END, 2, "Сломай стебли хоруса", 16, 20, s -> s.is(Blocks.CHORUS_PLANT)),
        Quest.mine("x3_purpur", Zone.END, 3, "Добудь пурпурные блоки", 32, 30, s -> s.is(Blocks.PURPUR_BLOCK))
    );

    private Quests() {}
}
