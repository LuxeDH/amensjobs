package com.amensjobs.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.amensjobs.AmensJobs;

public class RenderLumberjack extends RenderBiped {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        AmensJobs.MODID,
        "textures/entity/lumberjack.png");

    public RenderLumberjack() {
        super(new ModelBiped(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
