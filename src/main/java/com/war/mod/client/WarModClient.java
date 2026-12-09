package com.war.mod.client;

import com.war.mod.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.ZombieEntityRenderer;

/**
 * Client-side setup. WarBotEntity extends ZombieEntity so it inherits the zombie body
 * model and equipment rendering "for free" - we just need to tell the client to use the
 * same renderer for our custom entity type. Without this the client crashes with an NPE
 * the moment a WarBotEntity enters render distance, because every registered EntityType
 * needs its own renderer factory.
 */
public final class WarModClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.WAR_BOT, ZombieEntityRenderer::new);
	}
}
