package com.war.mod.combat;

import com.war.mod.entity.WarBotEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/**
 * "Mace Ultra": the heavy-hitting mace variant, modeled on vanilla mace play - jump,
 * come down on the target, and follow up with a knockback smash. This is the "boss"
 * tier bot the user asked for: fewer, slower hits, but each one is meant to hurt and to
 * bounce the bot straight back into the air for the next one.
 */
public class MaceUltraBrain implements CombatBrain {

	private static final double ATTACK_RANGE = 3.2;
	private static final int COOLDOWN_TICKS = 28; // slower than MaceSpear - each hit counts more
	private static final double SMASH_HEIGHT_BONUS_PER_BLOCK = 0.9;
	private static final double MAX_SMASH_BONUS_DAMAGE = 14.0;

	private int jumpWindupCooldown = 0;

	public MaceUltraBrain(WarBotEntity bot) {
	}

	@Override
	public void updateTactics(WarBotEntity bot, LivingEntity target) {
		if (jumpWindupCooldown > 0) {
			jumpWindupCooldown--;
		}

		double distance = bot.distanceTo(target);
		boolean grounded = bot.isOnGround();

		// Periodically jump to set up a falling smash, the way the real vanilla Mace
		// rewards jump -> fall -> hit. Only when reasonably close so it doesn't just
		// hop randomly while chasing from afar.
		if (grounded && jumpWindupCooldown == 0 && distance <= ATTACK_RANGE + 1.5) {
			bot.getJumpControl().setActive();
			bot.addVelocity(0.0, 0.35, 0.0);
			bot.velocityDirty = true;
			jumpWindupCooldown = 50;
		}

		bot.getLookControl().lookAt(target, 30.0f, 30.0f);
	}

	@Override
	public void executeAttack(WarBotEntity bot, LivingEntity target) {
		bot.swingHand(Hand.MAIN_HAND);

		double fallDistance = Math.max(0.0, bot.fallDistance);
		double bonus = Math.min(MAX_SMASH_BONUS_DAMAGE, fallDistance * SMASH_HEIGHT_BONUS_PER_BLOCK);

		boolean hit = bot.performBaseAttack(target);

		if (hit && bonus > 0 && bot.getEntityWorld() instanceof ServerWorld serverWorld) {
			target.damage(serverWorld, bot.getDamageSources().mobAttack(bot), (float) bonus);
		}

		if (hit && bot.getEntityWorld() instanceof ServerWorld) {
			// Smash knockback + a self-bounce back into the air, echoing the "aerial
			// bounce" combo the original bot design was going for.
			Vec3d push = target.getEntityPos().subtract(bot.getEntityPos()).normalize().multiply(0.6, 0.35, 0.6);
			target.addVelocity(push.x, push.y, push.z);
			target.velocityDirty = true;

			bot.addVelocity(0.0, 0.5, 0.0);
			bot.velocityDirty = true;
		}
	}

	@Override
	public double getAttackRange() {
		return ATTACK_RANGE;
	}

	@Override
	public int getCooldownTicks() {
		return COOLDOWN_TICKS;
	}
}
