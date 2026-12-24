package com.questmod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/** Где сейчас игрок: от этого зависит, какие задания он получает. */
public enum Zone {
    SURFACE("Поверхность"),
    MINE("Шахта"),
    NETHER("Незер"),
    END("Энд"),
    QUEST("Мир заданий");

    public final String title;

    Zone(String title) {
        this.title = title;
    }

    public static Zone of(ServerPlayer player) {
        Level level = player.level();
        if (level.dimension() == Level.NETHER) return NETHER;
        if (level.dimension() == Level.END) return END;
        if (level.dimension() == Portals.WORLD) return QUEST;
        BlockPos head = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        // Шахта: ниже 55 блока и над головой нет неба
        if (head.getY() < 55 && !level.canSeeSky(head)) return MINE;
        return SURFACE;
    }
}
