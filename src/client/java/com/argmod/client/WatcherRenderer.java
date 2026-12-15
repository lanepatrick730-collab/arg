package com.argmod.client;

import com.argmod.ArgHorrorMod;
import com.argmod.WatcherEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class WatcherRenderer extends MobRenderer<WatcherEntity, WatcherRenderState, WatcherModel> {
    private static final Identifier TEXTURE = ArgHorrorMod.id("textures/entity/watcher.png");

    public WatcherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WatcherModel(ctx.bakeLayer(WatcherModel.LAYER)), 0.5f);
    }

    @Override
    public WatcherRenderState createRenderState() { return new WatcherRenderState(); }

    @Override
    public void extractRenderState(WatcherEntity e, WatcherRenderState s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.pose = e.getWatcherPose().ordinal();
        s.isUpsideDown = e.getWatcherPose().ceiling; // flips the whole model for the ceiling poses
    }

    @Override
    public Identifier getTextureLocation(WatcherRenderState s) { return TEXTURE; }
}
