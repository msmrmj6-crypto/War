package com.war.mod.ai;

import com.war.mod.entity.WarBotEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Drives the bot toward its current target and delegates positioning/attacking to the
 * bot's CombatBrain, instead of using vanilla's one-size-fits-all melee goal. This is
 * what lets MaceUltra jump-smash, MaceSpear lunge, and Sword hang back and shield
 * differently, while sharing the same goal plumbing.
 */
public class WarBotAttackGoal extends Goal {

	private final WarBotEntity bot;

	public WarBotAttackGoal(WarBotEntity bot) {
		this.bot = bot;
		this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
	}

	@Override
	public boolean canStart() {
		LivingEntity target = bot.getTarget();
		return target != null && target.isAlive();
	}

	@Override
	public boolean shouldContinue() {
		return canStart();
	}

	@Override
	public void stop() {
		bot.setSprinting(false);
	}

	@Override
	public void tick() {
		LivingEntity target = bot.getTarget();
		if (target == null) return;

		bot.getCombatBrain().updateTactics(bot, target);
		bot.tickAttackCooldown();

		double range = bot.getCombatBrain().getAttackRange();
		double distanceSq = bot.squaredDistanceTo(target);

		if (distanceSq <= range * range) {
			bot.getNavigation().stop();
			bot.setSprinting(false); // closing in to swing, not running anymore
			if (bot.canAttackNow() && bot.getVisibilityCache().canSee(target)) {
				bot.getCombatBrain().executeAttack(bot, target);
				bot.resetAttackCooldown();
			}
		} else {
			// Sprint while actually chasing so it moves and sounds like a real player
			// running at an enemy instead of shuffling toward them.
			bot.setSprinting(distanceSq > (range * 2.0) * (range * 2.0));
			bot.getNavigation().startMovingTo(target, tier_SpeedModifier());
		}
	}

	// Mace Ultra deliberately moves a little slower on approach (it relies on jump
	// timing, not footspeed) - MaceSpear/Sword close distance at full pace.
	private double tier_SpeedModifier() {
		return switch (bot.getBotClass()) {
			case MACE_ULTRA -> 1.1;
			case MACE_SPEAR -> 1.25;
			case MACE -> 1.15;
			case SWORD -> 1.15;
		};
	}
}
