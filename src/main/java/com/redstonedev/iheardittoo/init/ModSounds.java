package com.redstonedev.iheardittoo.init;

import com.redstonedev.iheardittoo.IHeardItToo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, IHeardItToo.MODID);

    public static final RegistryObject<SoundEvent> CHASE_THEME = register("chase_theme");

    /** Plays randomly during gameplay (never on spawn). */
    public static final List<RegistryObject<SoundEvent>> RANDOM_SOUNDS = new ArrayList<>();
    static {
        RANDOM_SOUNDS.add(register("wraith1"));
        RANDOM_SOUNDS.add(register("wraith2"));
        RANDOM_SOUNDS.add(register("wraith3"));
        RANDOM_SOUNDS.add(register("wraith4"));
        RANDOM_SOUNDS.add(register("scream"));
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> new SoundEvent(new ResourceLocation(IHeardItToo.MODID, name)));
    }
}
