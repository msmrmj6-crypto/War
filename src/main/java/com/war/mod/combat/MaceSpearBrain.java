package com.war.mod.combat;

import com.war.mod.entity.WarBotEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * "Mace Spear": a reach-focused mace fighter. Favors keeping its distance at the edge
 * of its range and lunging in with a forward dash + thrust rather than standing toe to
 * toe, which reads as more "professional" than a bot that just walks straight in.
 */
public class MaceSpearBrain implements CombatBrain {

	private static final double ATTACK_RANGE = 4.0; // longer "spear" reach than a plain sword's ~3 blocks
	private static final int COOLDOWN_TICKS = 16;
	private static final double LUNGE_TRIGGER_DISTANCE = 3.2;

	private int lungeCooldown = 0;

	public MaceSpearBrain(WarBotEntity bot) {
	}

	@Override
	public void updateTactics(WarBotEntity bot, LivingEntity target) {
		if (lungeCooldown > 0) {
			lungeCooldown--;
		}

		double distance = bot.distanceTo(target);
		// Lunge in from just outside melee range instead of ambling up - reads as a
		// deliberate strike rather than a mob shuffling toward the player.
		if (lungeCooldown == 0 && distance <= LUNGE_TRIGGER_DISTANCE && distance > 1.5) {
			Vec3d toTarget = target.getEntityPos().subtract(bot.getEntityPos()).normalize();
			bot.addVelocity(toTarget.x * 0.55, 0.12, toTarget.z * 0.55);
			bot.velocityDirty = true;
			lungeCooldown = 30;
		}

		bot.getLookControl().lookAt(target, 30.0f, 30.0f);
	}

	@Override
	public void executeAttack(WarBotEntity bot, LivingEntity target) {
		bot.swingHand(net.minecraft.util.Hand.MAIN_HAND);
		boolean hit = bot.performBaseAttack(target);

		if (hit && bot.getEntityWorld() instanceof ServerWorld) {
			// A light shove on every landed hit sells the "thrust" feel of a spear.
			Vec3d push = target.getEntityPos().subtract(bot.getEntityPos()).normalize().multiply(0.35, 0.1, 0.35);
			target.addVelocity(push.x, push.y, push.z);
			target.velocityDirty = true;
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
