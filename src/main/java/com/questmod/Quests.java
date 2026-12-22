package com.questmod;

import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;

/**
 * Список всех заданий. Чтобы добавить своё, допишите строку:
 * уникальный id, зона, текст, сколько нужно, сколько минут, цель.
 */
public final class Quests {
    public static final List<Quest> ALL = List.of(
        // ПОВЕРХНОСТЬ
        Quest.mine("s_logs", Zone.SURFACE, "Сруби брёвна", 24, 10, s -> s.is(BlockTags.LOGS)),
        Quest.mine("s_wheat", Zone.SURFACE, "Собери спелую пшеницу", 16, 20,
                s -> s.getBlock() == Blocks.WHEAT && ((CropBlock) Blocks.WHEAT).isMaxAge(s)),
        Quest.mine("s_sand", Zone.SURFACE, "Накопай песка", 32, 10, s -> s.is(Blocks.SAND)),
        Quest.kill("s_zombie", Zone.SURFACE, "Убей зомби", 7, 20, EntityType.ZOMBIE),
        Quest.kill("s_skeleton", Zone.SURFACE, "Убей скелетов", 5, 20, EntityType.SKELETON),
        Quest.kill("s_spider", Zone.SURFACE, "Убей пауков", 5, 20, EntityType.SPIDER),
        Quest.breed("s_cows", Zone.SURFACE, "Разведи коров (телят)", 3, 15, EntityType.COW),
        Quest.fish("s_fish", Zone.SURFACE, "Вылови что-нибудь удочкой", 6, 12),

        // ШАХТА
        Quest.mine("m_coal", Zone.MINE, "Добудь угольную руду", 16, 12, s -> s.is(BlockTags.COAL_ORES)),
        Quest.mine("m_iron", Zone.MINE, "Добудь железную руду", 10, 15, s -> s.is(BlockTags.IRON_ORES)),
        Quest.mine("m_copper", Zone.MINE, "Добудь медную руду", 12, 12, s -> s.is(BlockTags.COPPER_ORES)),
        Quest.mine("m_stone", Zone.MINE, "Накопай камня или сланца", 64, 8, s -> s.is(BlockTags.BASE_STONE_OVERWORLD)),
        Quest.mine("m_redstone", Zone.MINE, "Добудь редстоуновую руду", 8, 18, s -> s.is(BlockTags.REDSTONE_ORES)),
        Quest.kill("m_zombie", Zone.MINE, "Убей зомби в пещерах", 6, 15, EntityType.ZOMBIE),
        Quest.kill("m_creeper", Zone.MINE, "Убей криперов", 3, 18, EntityType.CREEPER),

        // НЕЗЕР
        Quest.mine("n_quartz", Zone.NETHER, "Добудь кварцевую руду", 20, 12, s -> s.is(Blocks.NETHER_QUARTZ_ORE)),
        Quest.mine("n_glow", Zone.NETHER, "Сломай блоки светокамня", 8, 15, s -> s.is(Blocks.GLOWSTONE)),
        Quest.mine("n_rack", Zone.NETHER, "Накопай незерака", 64, 8, s -> s.is(Blocks.NETHERRACK)),
        Quest.kill("n_piglin", Zone.NETHER, "Убей зомби-пиглинов", 5, 15, EntityType.ZOMBIFIED_PIGLIN),
        Quest.kill("n_hoglin", Zone.NETHER, "Убей хоглинов", 3, 20, EntityType.HOGLIN),

        // ЭНД
        Quest.mine("e_stone", Zone.END, "Накопай эндерняка", 64, 10, s -> s.is(Blocks.END_STONE)),
        Quest.mine("e_chorus", Zone.END, "Сломай стебли хоруса", 24, 20, s -> s.is(Blocks.CHORUS_PLANT)),
        Quest.kill("e_enderman", Zone.END, "Убей эндерменов", 6, 15, EntityType.ENDERMAN)
    );

    private Quests() {}
}
