package com.redstonedev.iheardittoo;

import com.mojang.logging.LogUtils;
import com.redstonedev.iheardittoo.client.ClientSetup;
import com.redstonedev.iheardittoo.entity.MaternalWraithEntity;
import com.redstonedev.iheardittoo.event.ForgeEvents;
import com.redstonedev.iheardittoo.init.ModEntities;
import com.redstonedev.iheardittoo.init.ModItems;
import com.redstonedev.iheardittoo.init.ModSounds;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(IHeardItToo.MODID)
public class IHeardItToo {
    public static final String MODID = "i_heard_it_too";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IHeardItToo() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModSounds.SOUND_EVENTS.register(modBus);
        modBus.addListener(this::commonSetup);
        modBus.addListener(this::clientSetup);
        modBus.addListener(this::attributes);
        MinecraftForge.EVENT_BUS.register(new ForgeEvents());
    }

    private void commonSetup(final FMLCommonSetupEvent e) { LOGGER.info("I Heard It Too loaded."); }
    private void clientSetup(final FMLClientSetupEvent e) { ClientSetup.onClientSetup(e); }
    private void attributes(final EntityAttributeCreationEvent e) {
        e.put(ModEntities.MATERNAL_WRAITH.get(), MaternalWraithEntity.createAttributes().build());
    }
}
