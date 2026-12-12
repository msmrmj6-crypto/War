package com.war.mod.client;

import com.war.mod.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/**
 * Client-side setup. WarBotEntity renders as a player-look NPC (see WarBotRenderer)
 * instead of a zombie, holding and swinging its weapon the way a real player does.
 */
public final class WarModClient implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(ModEntities.WAR_BOT, WarBotRenderer::new);
	}
}
