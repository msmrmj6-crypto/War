package com.war.mod.entity;

/**
 * The "diamond" / "netherite" keyword the user wants after `spawn`, controlling what
 * armor + weapon material the bot is equipped with. Netherite is the rarer/better tier.
 */
public enum GearMaterial {
	DIAMOND("diamond"),
	NETHERITE("netherite");

	public final String id;

	GearMaterial(String id) {
		this.id = id;
	}

	public static GearMaterial fromId(String id) {
		for (GearMaterial mat : values()) {
			if (mat.id.equalsIgnoreCase(id)) {
				return mat;
			}
		}
		return null;
	}

	public static String validIds() {
		return "diamond, netherite";
	}
}
