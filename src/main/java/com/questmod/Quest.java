package com.questmod;

import java.util.function.Predicate;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Одно задание. */
public record Quest(String id, Zone zone, Type type, String text, int goal, int minutes,
                    Predicate<BlockState> block, EntityType<?> mob) {

    public enum Type { MINE, KILL, BREED, FISH }

    static Quest mine(String id, Zone zone, String text, int goal, int minutes, Predicate<BlockState> block) {
        return new Quest(id, zone, Type.MINE, text, goal, minutes, block, null);
    }

    static Quest kill(String id, Zone zone, String text, int goal, int minutes, EntityType<?> mob) {
        return new Quest(id, zone, Type.KILL, text, goal, minutes, null, mob);
    }

    static Quest breed(String id, Zone zone, String text, int goal, int minutes, EntityType<?> mob) {
        return new Quest(id, zone, Type.BREED, text, goal, minutes, null, mob);
    }

    static Quest fish(String id, Zone zone, String text, int goal, int minutes) {
        return new Quest(id, zone, Type.FISH, text, goal, minutes, null, null);
    }
}
