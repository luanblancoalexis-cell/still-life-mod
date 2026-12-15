package com.stilllife.client;

import com.stilllife.StillLifeMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class StillLifeClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(StillLifeModel.LAYER_LOCATION, StillLifeModel::createBodyLayer);
        EntityRenderers.register(StillLifeMod.STILL_LIFE_PLAYER, StillLifeRenderer::new);
    }
}
