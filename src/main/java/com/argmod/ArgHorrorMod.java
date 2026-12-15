package com.argmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public class ArgHorrorMod implements ModInitializer {
    public static final String MOD_ID = "argmod";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    public static final ResourceKey<EntityType<?>> WATCHER_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, id("watcher"));

    // MISC (not MONSTER) so it does not get deleted on Peaceful difficulty.
    public static final EntityType<WatcherEntity> WATCHER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, WATCHER_KEY,
            EntityType.Builder.of(WatcherEntity::new, MobCategory.MISC)
                    .sized(0.8f, 2.6f)
                    .clientTrackingRange(10)
                    .build(WATCHER_KEY));

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(WATCHER, WatcherEntity.createAttributes());
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                WatcherCommands.register(dispatcher));
    }
}
