package com.war.mod.combat;

import com.war.mod.entity.WarBotEntity;
import net.minecraft.entity.LivingEntity;

/**
 * Per-class combat tactics. One instance of a CombatBrain implementation is attached to
 * each WarBotEntity depending on its WarBotClass, and is ticked every server tick while
 * the bot has a target.
 */
public interface CombatBrain {

	/** Called every tick while the bot has a live target: positioning, cooldown ticking, special moves. */
	void updateTactics(WarBotEntity bot, LivingEntity target);

	/** Called when the bot is in range and its attack cooldown is ready. */
	void executeAttack(WarBotEntity bot, LivingEntity target);

	/** Preferred melee engagement range in blocks. */
	double getAttackRange();

	/** Ticks between attacks once in range. */
	int getCooldownTicks();
}
