package com.war.mod;

import com.war.mod.commands.TeamCommand;
import com.war.mod.commands.WwCommand;
import com.war.mod.entity.ModEntities;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

public class WarMod implements ModInitializer {

	public static final String MOD_ID = "war";

	@Override
	public void onInitialize() {
		ModEntities.init();
		FabricDefaultAttributeRegistry.register(ModEntities.WAR_BOT, com.war.mod.entity.WarBotEntity.createWarBotAttributes());

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			WwCommand.register(dispatcher);
			TeamCommand.register(dispatcher);
		});
	}
}
