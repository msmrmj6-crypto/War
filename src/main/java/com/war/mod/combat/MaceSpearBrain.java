package com.war.mod.combat;

import com.war.mod.entity.WarBotEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.WindChargeEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * "Mace Spear": a reach-focused mace fighter. Favors keeping its distance at the edge
 * of its range and lunging in with a forward dash + thrust rather than standing toe to
 * toe, which reads as more "professional" than a bot that just walks straight in.
 *
 * Also plays the real-player "wind charge jump -> mace smash" combo: it periodically
 * shoots a Wind Charge straight down at its own feet to launch itself into the air
 * (same trick real players use), then cashes that fall distance in as bonus smash
 * damage on its next hit, same formula idea as MaceUltra's jump-smash but on a smaller
 * scale since Spear is the faster/lighter variant.
 *
 * "Spear swap": a real Mace player avoids sitting through the Mace's full post-hit
 * cooldown on a plain non-smash hit by swapping to another weapon and back. We mirror
 * the net effect of that trick directly on the cooldown: a grounded poke only pays
 * half the normal recovery time, while a committed jump-smash still pays it in full.
 */
public class MaceSpearBrain implements CombatBrain {

	private static final double ATTACK_RANGE = 4.0; // longer "spear" reach than a plain sword's ~3 blocks
	private static final int COOLDOWN_TICKS = 16;
	private static final double LUNGE_TRIGGER_DISTANCE = 3.2;

	private static final int WIND_CHARGE_COOLDOWN_TICKS = 60; // ~3s between self-launches
	private static final double WIND_CHARGE_TRIGGER_DISTANCE = 4.5;
	private static final double SMASH_HEIGHT_BONUS_PER_BLOCK = 0.6;
	private static final double MAX_SMASH_BONUS_DAMAGE = 8.0;
	private static final double SMASH_FALL_THRESHOLD = 1.0;

	private int lungeCooldown = 0;
	private int windChargeCooldown = 0;
	private boolean lastAttackWasSmash = false;
	private int consecutivePokes = 0;

	public MaceSpearBrain(WarBotEntity bot) {
	}

	@Override
	public void updateTactics(WarBotEntity bot, LivingEntity target) {
		if (lungeCooldown > 0) {
			lungeCooldown--;
		}
		if (windChargeCooldown > 0) {
			windChargeCooldown--;
		}

		double distance = bot.distanceTo(target);

		if (windChargeCooldown == 0 && bot.isOnGround() && distance <= WIND_CHARGE_TRIGGER_DISTANCE) {
			launchSelfWithWindCharge(bot);
			windChargeCooldown = WIND_CHARGE_COOLDOWN_TICKS;
		} else if (lungeCooldown == 0 && distance <= LUNGE_TRIGGER_DISTANCE && distance > 1.5) {
			// Lunge in from just outside melee range instead of ambling up - reads as a
			// deliberate strike rather than a mob shuffling toward the player.
			Vec3d toTarget = target.getEntityPos().subtract(bot.getEntityPos()).normalize();
			bot.addVelocity(toTarget.x * 0.55, 0.12, toTarget.z * 0.55);
			bot.velocityDirty = true;
			lungeCooldown = 30;
		}

		bot.getLookControl().lookAt(target, 30.0f, 30.0f);
	}

	/** Self-launch via Wind Charge, same technique real players use to set up a Mace smash. */
	private void launchSelfWithWindCharge(WarBotEntity bot) {
		if (!(bot.getEntityWorld() instanceof ServerWorld serverWorld)) {
			return;
		}
		// Aimed straight down at its own feet so it detonates almost instantly beneath
		// the bot - the explosion knockback is what launches it upward.
		WindChargeEntity charge = new WindChargeEntity(
				serverWorld, bot.getX(), bot.getY() + 0.1, bot.getZ(), new Vec3d(0.0, -0.6, 0.0)
		);
		serverWorld.spawnEntity(charge);
	}

	@Override
	public void executeAttack(WarBotEntity bot, LivingEntity target) {
		bot.swingHand(net.minecraft.util.Hand.MAIN_HAND);

		double fallDistance = Math.max(0.0, bot.fallDistance);
		boolean smash = fallDistance >= SMASH_FALL_THRESHOLD;
		double bonus = smash ? Math.min(MAX_SMASH_BONUS_DAMAGE, fallDistance * SMASH_HEIGHT_BONUS_PER_BLOCK) : 0.0;

		boolean hit = bot.performBaseAttack(target);

		if (hit && bonus > 0 && bot.getEntityWorld() instanceof ServerWorld serverWorld) {
			target.damage(serverWorld, bot.getDamageSources().mobAttack(bot), (float) bonus);
		}

		if (hit && bot.getEntityWorld() instanceof ServerWorld) {
			// A shove on every landed hit sells the "thrust" feel of a spear - a bigger
			// one on a jump-smash landing.
			Vec3d push = target.getEntityPos().subtract(bot.getEntityPos()).normalize()
					.multiply(0.35, smash ? 0.25 : 0.1, 0.35);
			target.addVelocity(push.x, push.y, push.z);
			target.velocityDirty = true;
		}

		this.lastAttackWasSmash = smash;
		// A smash is the committed hit, so it resets the swap streak; consecutive
		// plain pokes get progressively faster, same as a player getting into the
		// rhythm of swapping weapons back and forth.
		this.consecutivePokes = smash ? 0 : Math.min(this.consecutivePokes + 1, 3);
	}

	@Override
	public double getAttackRange() {
		return ATTACK_RANGE;
	}

	@Override
	public int getCooldownTicks() {
		return COOLDOWN_TICKS;
	}

	@Override
	public int getPostAttackCooldownTicks() {
		// "Spear swap": a plain grounded poke doesn't commit the bot to the Mace's full
		// recovery window, but a committed jump-smash still pays the full cooldown.
		// Getting into a swap rhythm (several pokes in a row) shaves a bit more off
		// each time, down to a floor so it never becomes free.
		if (lastAttackWasSmash) {
			return COOLDOWN_TICKS;
		}
		double swapFactor = 0.5 - (0.08 * consecutivePokes); // 0.5 -> 0.42 -> 0.34 -> 0.26
		return Math.max(4, (int) Math.round(COOLDOWN_TICKS * swapFactor));
	}
}
