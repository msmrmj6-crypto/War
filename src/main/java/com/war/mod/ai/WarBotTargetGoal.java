package com.war.mod.ai;

import com.war.mod.entity.WarBotEntity;
import com.war.mod.team.TeamManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Decides who a bot should fight, per the rules the user described:
 *  - Teamless bot, not yet activated: targets no one (stands down).
 *  - Teamless bot, activated via `/ww ak`: targets any real player it can see
 *    (not bots) - solo play attacks just you, multiple real players nearby all
 *    become targets since the mod doesn't special-case "your friend".
 *  - Team bot: targets real players who joined an enemy team (via `/team`) and
 *    enemy-team bots, for any team this bot's team is currently at war with
 *    (declared by `/ww team <A> ak <B>`).
 */
public class WarBotTargetGoal extends Goal {

	private static final double SCAN_RADIUS = 24.0;
	private final WarBotEntity bot;
	private int rescanCooldown = 0;

	public WarBotTargetGoal(WarBotEntity bot) {
		this.bot = bot;
		this.setControls(EnumSet.of(Control.TARGET));
	}

	@Override
	public boolean canStart() {
		if (rescanCooldown-- > 0) {
			return bot.getTarget() != null && bot.getTarget().isAlive();
		}
		rescanCooldown = 10;

		if (!(bot.getEntityWorld() instanceof ServerWorld serverWorld)) {
			return false;
		}

		LivingEntity candidate = findTarget(serverWorld);
		if (candidate != null) {
			bot.setTarget(candidate);
			return true;
		}
		return false;
	}

	@Override
	public boolean shouldContinue() {
		LivingEntity target = bot.getTarget();
		return target != null && target.isAlive() && bot.squaredDistanceTo(target) < (SCAN_RADIUS * 2) * (SCAN_RADIUS * 2);
	}

	private LivingEntity findTarget(ServerWorld world) {
		Box area = bot.getBoundingBox().expand(SCAN_RADIUS);

		if (bot.hasTeam()) {
			TeamManager teams = TeamManager.get(world);
			List<LivingEntity> candidates = world.getEntitiesByClass(LivingEntity.class, area,
					entity -> entity != bot && entity.isAlive() && isEnemy(entity, teams));
			return nearest(candidates);
		}

		if (!bot.isAggressive()) {
			return null;
		}

		// Per spec: once activated with `/ww ak`, teamless bots attack ANY real
		// player they can see - including the player who spawned/activated them.
		// That is the whole point of the command (solo play: only you are nearby,
		// so only you get attacked; with a friend nearby, both of you do).
		List<PlayerEntity> players = world.getEntitiesByClass(PlayerEntity.class, area,
				player -> player.isAlive() && !player.isSpectator() && !player.isCreative());
		return nearest(players);
	}

	private boolean isEnemy(LivingEntity entity, TeamManager teams) {
		if (entity instanceof WarBotEntity otherBot) {
			return otherBot.hasTeam() && teams.areAtWar(bot.getTeam(), otherBot.getTeam());
		}
		if (entity instanceof PlayerEntity player) {
			int playerTeam = teams.getPlayerTeam(player.getUuid());
			return playerTeam > 0 && teams.areAtWar(bot.getTeam(), playerTeam);
		}
		return false;
	}

	private <T extends LivingEntity> T nearest(List<T> candidates) {
		return candidates.stream()
				.min(Comparator.comparingDouble(bot::squaredDistanceTo))
				.orElse(null);
	}
}
