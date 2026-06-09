package com.redstonedev.iheardittoo.init;

import com.redstonedev.iheardittoo.IHeardItToo;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, IHeardItToo.MODID);

    public static final RegistryObject<ForgeSpawnEggItem> MATERNAL_WRAITH_SPAWN_EGG =
            ITEMS.register("maternal_wraith_spawn_egg", () -> new ForgeSpawnEggItem(
                    ModEntities.MATERNAL_WRAITH, 0x20141a, 0x7a1f1f,
                    new Item.Properties().tab(CreativeModeTab.TAB_MISC)));
}
