package com.war.mod.loadout;

import com.war.mod.entity.GearMaterial;
import com.war.mod.entity.WarBotClass;
import com.war.mod.entity.WarBotEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;

/**
 * Builds and equips a bot's gear. Deliberately does not apply any enchantments (no
 * Sharpness, and critically no Fire Aspect) - that was the exact bug the user wants
 * gone ("السيف اللي عندهم لا يعطيك حرق او يحرقك"), and WarBotEntity.isFireImmune()
 * backs this up at the entity level so even a future added enchant can't cause it.
 */
public final class LoadoutFactory {

	private LoadoutFactory() {
	}

	public static void equip(ServerWorld world, WarBotEntity bot, WarBotClass botClass, GearMaterial gear) {
		equipArmor(bot, gear);
		equipWeapon(bot, botClass, gear);

		// Don't let bots drop their gear when killed - keeps repeated army fights from
		// littering the world/inventories with loot nobody asked for.
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			bot.setEquipmentDropChance(slot, 0.0f);
		}
	}

	private static void equipArmor(WarBotEntity bot, GearMaterial gear) {
		boolean netherite = gear == GearMaterial.NETHERITE;
		bot.equipStack(EquipmentSlot.HEAD, new ItemStack(netherite ? Items.NETHERITE_HELMET : Items.DIAMOND_HELMET));
		bot.equipStack(EquipmentSlot.CHEST, new ItemStack(netherite ? Items.NETHERITE_CHESTPLATE : Items.DIAMOND_CHESTPLATE));
		bot.equipStack(EquipmentSlot.LEGS, new ItemStack(netherite ? Items.NETHERITE_LEGGINGS : Items.DIAMOND_LEGGINGS));
		bot.equipStack(EquipmentSlot.FEET, new ItemStack(netherite ? Items.NETHERITE_BOOTS : Items.DIAMOND_BOOTS));
	}

	private static void equipWeapon(WarBotEntity bot, WarBotClass botClass, GearMaterial gear) {
		boolean netherite = gear == GearMaterial.NETHERITE;

		switch (botClass) {
			case MACE, MACE_SPEAR, MACE_ULTRA -> bot.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.MACE));
			case SWORD -> {
				bot.equipStack(EquipmentSlot.MAINHAND, new ItemStack(netherite ? Items.NETHERITE_SWORD : Items.DIAMOND_SWORD));
				bot.equipStack(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
			}
		}
	}
}
