package com.war.mod.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModEntities {

	public static final RegistryKey<EntityType<?>> WAR_BOT_KEY =
			RegistryKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of("war", "war_bot"));

	public static final EntityType<WarBotEntity> WAR_BOT = Registry.register(
			Registries.ENTITY_TYPE,
			WAR_BOT_KEY,
			FabricEntityTypeBuilder.<WarBotEntity>createMob()
					.spawnGroup(SpawnGroup.MISC)
					.entityFactory(WarBotEntity::new)
					.dimensions(EntityDimensions.fixed(0.6f, 1.95f))
					.trackRangeBlocks(64)
					.build(WAR_BOT_KEY)
	);

	private ModEntities() {
	}

	public static void init() {
		// no-op: referencing this class is enough to trigger the static registration
		// above; this method just gives WarMod an explicit, readable call site.
	}
}
