package com.war.mod.combat;

import com.war.mod.entity.WarBotEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.WindChargeEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/**
 * Plain "Mace": the basic mace fighter, distinct from the two specialist variants.
 * It still plays the real-player "wind charge self-launch -> smash" combo, but with
 * none of MaceSpear's lunge-dash closing-in and none of MaceUltra's heavier windup/
 * aerial-bounce follow-through - it just walks in normally (vanilla pathing) and uses
 * the wind charge purely to set up an occasional smash once it's already close.
 */
public class MaceBrain implements CombatBrain {

	private static final double ATTACK_RANGE = 3.2;
	private static final int COOLDOWN_TICKS = 20;

	private static final int WIND_CHARGE_COOLDOWN_TICKS = 60; // ~3s between self-launches
	private static final double WIND_CHARGE_TRIGGER_DISTANCE = 3.2; // must be close enough to follow up with the mace
	private static final double SMASH_HEIGHT_BONUS_PER_BLOCK = 0.6;
	private static final double MAX_SMASH_BONUS_DAMAGE = 8.0;
	private static final double SMASH_FALL_THRESHOLD = 1.0;

	private int windChargeCooldown = 0;

	public MaceBrain(WarBotEntity bot) {
	}

	@Override
	public void updateTactics(WarBotEntity bot, LivingEntity target) {
		if (windChargeCooldown > 0) {
			windChargeCooldown--;
		}

		double distance = bot.distanceTo(target);
		if (windChargeCooldown == 0 && bot.isOnGround() && distance <= WIND_CHARGE_TRIGGER_DISTANCE) {
			launchSelfWithWindCharge(bot);
			windChargeCooldown = WIND_CHARGE_COOLDOWN_TICKS;
		}

		bot.getLookControl().lookAt(target, 30.0f, 30.0f);
	}

	/** Self-launch via Wind Charge, same technique real players use to set up a Mace smash. */
	private void launchSelfWithWindCharge(WarBotEntity bot) {
		if (!(bot.getEntityWorld() instanceof ServerWorld serverWorld)) {
			return;
		}
		WindChargeEntity charge = new WindChargeEntity(
				serverWorld, bot.getX(), bot.getY() + 0.1, bot.getZ(), new Vec3d(0.0, -0.6, 0.0)
		);
		serverWorld.spawnEntity(charge);
	}

	@Override
	public void executeAttack(WarBotEntity bot, LivingEntity target) {
		bot.swingHand(Hand.MAIN_HAND);

		double fallDistance = Math.max(0.0, bot.fallDistance);
		boolean smash = fallDistance >= SMASH_FALL_THRESHOLD;
		double bonus = smash ? Math.min(MAX_SMASH_BONUS_DAMAGE, fallDistance * SMASH_HEIGHT_BONUS_PER_BLOCK) : 0.0;

		boolean hit = bot.performBaseAttack(target);

		if (hit && bonus > 0 && bot.getEntityWorld() instanceof ServerWorld serverWorld) {
			target.damage(serverWorld, bot.getDamageSources().mobAttack(bot), (float) bonus);
		}

		if (hit && bot.getEntityWorld() instanceof ServerWorld) {
			Vec3d push = target.getEntityPos().subtract(bot.getEntityPos()).normalize()
					.multiply(0.3, smash ? 0.2 : 0.08, 0.3);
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
