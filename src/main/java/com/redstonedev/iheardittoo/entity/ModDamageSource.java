package com.redstonedev.iheardittoo.entity;

import net.minecraft.world.damagesource.DamageSource;

/** Exposes the protected DamageSource constructor so we can give a custom death message. */
public class ModDamageSource extends DamageSource {
    public ModDamageSource(String msgId) { super(msgId); }
    public static final DamageSource MATERNAL_WRAITH = new ModDamageSource("maternal_wraith").bypassArmor();
}
