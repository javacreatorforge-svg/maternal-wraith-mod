package com.redstonedev.iheardittoo.client.model;

import com.redstonedev.iheardittoo.IHeardItToo;
import com.redstonedev.iheardittoo.entity.MaternalWraithEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib3.model.AnimatedGeoModel;

public class MaternalWraithModel extends AnimatedGeoModel<MaternalWraithEntity> {
    private static final ResourceLocation MODEL =
            new ResourceLocation(IHeardItToo.MODID, "geo/mt_wrath.geo.json");
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(IHeardItToo.MODID, "textures/entity/mt_wrath.png");
    private static final ResourceLocation ANIM =
            new ResourceLocation(IHeardItToo.MODID, "animations/mt_wrath.animation.json");

    @Override public ResourceLocation getModelResource(MaternalWraithEntity e)     { return MODEL; }
    @Override public ResourceLocation getTextureResource(MaternalWraithEntity e)   { return TEXTURE; }
    @Override public ResourceLocation getAnimationResource(MaternalWraithEntity e) { return ANIM; }
}
