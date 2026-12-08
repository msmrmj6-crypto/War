package com.war.mod.entity;

/**
 * Difficulty tier for a spawned bot. Mirrors the lt/mt/ht naming the user asked for
 * ("يختلف صعوبته"): each tier scales health, damage and attack speed up from the last.
 */
public enum WarTier {
	LT("lt", 0.75f, 0.85f, 1.0f),
	MT("mt", 1.0f, 1.0f, 1.0f),
	HT("ht", 1.5f, 1.3f, 1.15f);

	public final String id;
	public final float healthMultiplier;
	public final float damageMultiplier;
	public final float speedMultiplier;

	WarTier(String id, float healthMultiplier, float damageMultiplier, float speedMultiplier) {
		this.id = id;
		this.healthMultiplier = healthMultiplier;
		this.damageMultiplier = damageMultiplier;
		this.speedMultiplier = speedMultiplier;
	}

	public static WarTier fromId(String id) {
		for (WarTier tier : values()) {
			if (tier.id.equalsIgnoreCase(id)) {
				return tier;
			}
		}
		return null;
	}

	public static String validIds() {
		StringBuilder sb = new StringBuilder();
		for (WarTier tier : values()) {
			if (sb.length() > 0) sb.append(", ");
			sb.append(tier.id);
		}
		return sb.toString();
	}
}
