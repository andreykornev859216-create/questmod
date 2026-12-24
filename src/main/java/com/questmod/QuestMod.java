package com.questmod;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(QuestMod.ID)
public class QuestMod {
    public static final String ID = "questmod";

    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    public static final RegistryObject<Block> PORTAL = BLOCKS.register("quest_portal",
            () -> new QuestPortalBlock(BlockBehaviour.Properties.of()
                    .noCollission().strength(-1.0F).lightLevel(state -> 11).noLootTable()));

    public QuestMod(FMLJavaModLoadingContext context) {
        BLOCKS.register(context.getModEventBus());
        MinecraftForge.EVENT_BUS.addListener(Portals::onUse);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onKill);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onBreak);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onPlace);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onFish);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onBreed);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onCommands);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onClone);
        MinecraftForge.EVENT_BUS.addListener(QuestEvents::onLogout);
        MinecraftForge.EVENT_BUS.addListener(QuestTools::onEntityJoin);
    }
}
