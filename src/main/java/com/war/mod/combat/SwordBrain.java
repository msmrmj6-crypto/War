package com.war.mod.combat;

import com.war.mod.entity.WarBotEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

import java.util.List;

/**
 * Plain sword + shield fighter. This is the class the user specifically asked to be
 * "smart about shields": it watches for a mace-wielding enemy jumping overhead and
 * raises its shield to block the incoming smash, instead of just eating the hit like
 * the bug they described in the old mod.
 *
 * Shield-raise rule (as specified): if an enemy is seen above this bot's head by at
 * least 5 blocks AND that enemy is holding a Mace, raise the shield.
 */
public class SwordBrain implements CombatBrain {

	private static final double ATTACK_RANGE = 3.0;
	private static final int COOLDOWN_TICKS = 14;
	private static final double OVERHEAD_THREAT_HEIGHT = 5.0;
	private static final double SHIELD_SCAN_RADIUS = 8.0;

	public SwordBrain(WarBotEntity bot) {
	}

	@Override
	public void updateTactics(WarBotEntity bot, LivingEntity target) {
		bot.getLookControl().lookAt(target, 30.0f, 30.0f);

		if (shouldRaiseShield(bot)) {
			if (!bot.isUsingItem()) {
				bot.setCurrentHand(Hand.OFF_HAND);
			}
		} else if (bot.isUsingItem() && bot.getActiveHand() == Hand.OFF_HAND) {
			bot.stopUsingItem();
		}
	}

	@Override
	public void executeAttack(WarBotEntity bot, LivingEntity target) {
		// Don't swing mid-block - a bot holding its shield up should finish riding out
		// the threat before it commits to an attack, same as a careful human player.
		if (bot.isUsingItem() && bot.getActiveHand() == Hand.OFF_HAND) {
			return;
		}
		bot.swingHand(Hand.MAIN_HAND);
		bot.performBaseAttack(target);
	}

	@Override
	public double getAttackRange() {
		return ATTACK_RANGE;
	}

	@Override
	public int getCooldownTicks() {
		return COOLDOWN_TICKS;
	}

	/**
	 * Looks for any enemy (real player, or an enemy-team bot) within range that is
	 * currently at least OVERHEAD_THREAT_HEIGHT blocks above this bot and wielding a
	 * Mace - i.e. a jump-smash about to land - and raises the shield in response.
	 */
	private boolean shouldRaiseShield(WarBotEntity bot) {
		if (!(bot.getEntityWorld() instanceof ServerWorld)) {
			return false;
		}

		List<LivingEntity> nearby = bot.getEntityWorld().getEntitiesByClass(
				LivingEntity.class,
				bot.getBoundingBox().expand(SHIELD_SCAN_RADIUS, SHIELD_SCAN_RADIUS, SHIELD_SCAN_RADIUS),
				entity -> entity != bot && entity.isAlive()
		);

		for (LivingEntity entity : nearby) {
			boolean isRelevantEnemy = entity instanceof PlayerEntity
					|| (entity instanceof WarBotEntity otherBot && otherBot.isEnemyOf(bot));
			if (!isRelevantEnemy) {
				continue;
			}

			double heightAbove = entity.getY() - bot.getY();
			boolean wieldingMace = entity.getMainHandStack().isOf(Items.MACE);

			if (heightAbove >= OVERHEAD_THREAT_HEIGHT && wieldingMace) {
				return true;
			}
		}
		return false;
	}
}
