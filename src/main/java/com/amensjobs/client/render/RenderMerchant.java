package com.amensjobs.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import com.amensjobs.AmensJobs;

public class RenderMerchant extends RenderBiped {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        AmensJobs.MODID,
        "textures/entity/merchant.png");

    public RenderMerchant() {
        super(new ModelBiped(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
