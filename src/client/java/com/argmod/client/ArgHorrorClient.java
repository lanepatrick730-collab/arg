package com.argmod.client;

import com.argmod.ArgHorrorMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class ArgHorrorClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(WatcherModel.LAYER, WatcherModel::createBodyLayer);
        EntityRendererRegistry.register(ArgHorrorMod.WATCHER, WatcherRenderer::new);
        LeaveLock.registerCommands();
    }
}
