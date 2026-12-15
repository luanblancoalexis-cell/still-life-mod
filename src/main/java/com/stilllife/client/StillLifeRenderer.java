package com.stilllife.client;

import com.stilllife.StillLifeMod;
import com.stilllife.entity.StillLifeEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class StillLifeRenderer extends MobRenderer<StillLifeEntity, StillLifeModel<StillLifeEntity>> {
    private static final ResourceLocation TEXTURE = StillLifeMod.id("textures/entity/still_life_player.png");

    public StillLifeRenderer(EntityRendererProvider.Context context) {
        super(context, new StillLifeModel<>(context.bakeLayer(StillLifeModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(StillLifeEntity entity) {
        return TEXTURE;
    }
}
