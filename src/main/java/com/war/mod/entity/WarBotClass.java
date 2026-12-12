package com.war.mod.entity;

import com.war.mod.combat.CombatBrain;
import com.war.mod.combat.MaceBrain;
import com.war.mod.combat.MaceSpearBrain;
import com.war.mod.combat.MaceUltraBrain;
import com.war.mod.combat.SwordBrain;

/**
 * The weapon "class" a bot fights with. This is deliberately an open list (per the
 * user's request: "not just mace, also sword and more") - add a new constant here and
 * a matching CombatBrain implementation in com.war.mod.combat to extend it.
 */
public enum WarBotClass {
	MACE("mace"),
	MACE_SPEAR("macespear"),
	MACE_ULTRA("maceultra"),
	SWORD("sword");

	public final String id;

	WarBotClass(String id) {
		this.id = id;
	}

	public static WarBotClass fromId(String id) {
		for (WarBotClass cls : values()) {
			if (cls.id.equalsIgnoreCase(id)) {
				return cls;
			}
		}
		return null;
	}

	public static String validIds() {
		StringBuilder sb = new StringBuilder();
		for (WarBotClass cls : values()) {
			if (sb.length() > 0) sb.append(", ");
			sb.append(cls.id);
		}
		return sb.toString();
	}

	public CombatBrain createBrain(WarBotEntity bot) {
		return switch (this) {
			case MACE -> new MaceBrain(bot);
			case MACE_SPEAR -> new MaceSpearBrain(bot);
			case MACE_ULTRA -> new MaceUltraBrain(bot);
			case SWORD -> new SwordBrain(bot);
		};
	}

	/** Whether this class carries a shield in the offhand and should react to overhead mace threats. */
	public boolean usesShield() {
		return this == SWORD;
	}
}
