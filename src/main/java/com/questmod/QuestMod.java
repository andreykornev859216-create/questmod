package com.questmod;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;

@Mod(QuestMod.ID)
public class QuestMod {
    public static final String ID = "questmod";

    public QuestMod() {
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onKill);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onBreak);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onPlace);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onFish);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onBreed);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onCommands);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onClone);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onLogout);
    }
}
