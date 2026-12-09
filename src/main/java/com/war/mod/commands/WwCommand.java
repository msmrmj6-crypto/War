package com.war.mod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.war.mod.entity.GearMaterial;
import com.war.mod.entity.ModEntities;
import com.war.mod.entity.WarBotClass;
import com.war.mod.entity.WarBotEntity;
import com.war.mod.entity.WarTier;
import com.war.mod.team.TeamManager;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Registers everything under `/ww`:
 *   /ww <lt|mt|ht> spawn <count> <class> [diamond|netherite]   - plain mercenary bots
 *   /ww ak                                                      - unleash your mercenaries on any real player
 *   /ww team <1-4> <lt|mt|ht> spawn <count> <class> [gear]      - spawn bots into a team
 *   /ww team <A> ak <B>                                         - declare war between two teams (mutual)
 */
public final class WwCommand {

	private static final GearMaterial DEFAULT_GEAR = GearMaterial.DIAMOND;

	private WwCommand() {
	}

	public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
		dispatcher.register(literal("ww")
				.requires(source -> CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK).test(source))

				.then(literal("ak").executes(WwCommand::activateTeamless))

				.then(literal("team")
						.then(argument("teamId", IntegerArgumentType.integer(1, 4))
								.then(literal("ak")
										.then(argument("enemyTeamId", IntegerArgumentType.integer(1, 4))
												.executes(WwCommand::declareWar)))
								.then(argument("tier", StringArgumentType.word())
										.then(literal("spawn")
												.then(argument("count", IntegerArgumentType.integer(1, 200))
														.then(argument("class", StringArgumentType.word())
																.executes(ctx -> spawn(ctx, true, DEFAULT_GEAR))
																.then(argument("gear", StringArgumentType.word())
																		.executes(ctx -> spawn(ctx, true, null)))))))))

				.then(argument("tier", StringArgumentType.word())
						.then(literal("spawn")
								.then(argument("count", IntegerArgumentType.integer(1, 200))
										.then(argument("class", StringArgumentType.word())
												.executes(ctx -> spawn(ctx, false, DEFAULT_GEAR))
												.then(argument("gear", StringArgumentType.word())
														.executes(ctx -> spawn(ctx, false, null)))))))
		);
	}

	private static int spawn(CommandContext<ServerCommandSource> ctx, boolean teamed, GearMaterial fixedGear) {
		ServerCommandSource source = ctx.getSource();

		int teamId = teamed ? IntegerArgumentType.getInteger(ctx, "teamId") : 0;
		String tierId = StringArgumentType.getString(ctx, "tier");
		int count = IntegerArgumentType.getInteger(ctx, "count");
		String classId = StringArgumentType.getString(ctx, "class");
		GearMaterial gear = fixedGear;
		if (gear == null) {
			String gearId = StringArgumentType.getString(ctx, "gear");
			gear = GearMaterial.fromId(gearId);
			if (gear == null) {
				source.sendError(Text.literal("Unknown gear '" + gearId + "'. Valid gear: " + GearMaterial.validIds() + "."));
				return 0;
			}
		}

		WarTier tier = WarTier.fromId(tierId);
		if (tier == null) {
			source.sendError(Text.literal("Unknown tier '" + tierId + "'. Valid tiers: " + WarTier.validIds() + "."));
			return 0;
		}

		WarBotClass botClass = WarBotClass.fromId(classId);
		if (botClass == null) {
			source.sendError(Text.literal("Unknown bot class '" + classId + "'. Valid classes: " + WarBotClass.validIds() + "."));
			return 0;
		}

		ServerWorld world = source.getWorld();
		Vec3d origin = source.getPosition();
		ServerPlayerEntity executor = source.getPlayer();
		java.util.UUID ownerUuid = executor != null ? executor.getUuid() : null;

		for (int i = 0; i < count; i++) {
			WarBotEntity bot = new WarBotEntity(ModEntities.WAR_BOT, world);
			// Scatter spawns a little so a 50-bot army doesn't all spawn stacked on
			// one block.
			double angle = (2 * Math.PI / Math.max(1, count)) * i;
			double radius = 1.5 + (i % 5);
			double x = origin.x + Math.cos(angle) * radius;
			double z = origin.z + Math.sin(angle) * radius;
			bot.refreshPositionAndAngles(x, origin.y, z, 0.0f, 0.0f);

			bot.configure(botClass, tier, teamId, ownerUuid, gear);
			world.spawnEntity(bot);
		}

		String teamNote = teamed ? (" (team " + teamId + ")") : "";
		GearMaterial finalGear = gear;
		source.sendFeedback(() -> Text.literal(
				"Spawned " + count + " " + botClass.id + " bot(s), tier " + tier.id + ", " + finalGear.id + " gear" + teamNote + "."
		), true);
		return count;
	}

	private static int activateTeamless(CommandContext<ServerCommandSource> ctx) {
		ServerCommandSource source = ctx.getSource();
		ServerPlayerEntity executor = source.getPlayer();
		if (executor == null) {
			source.sendError(Text.literal("Only a player can run /ww ak."));
			return 0;
		}

		ServerWorld world = source.getWorld();
		int activated = 0;
		for (net.minecraft.entity.Entity entity : world.iterateEntities()) {
			if (entity instanceof WarBotEntity bot
					&& !bot.hasTeam()
					&& executor.getUuid().equals(bot.getOwnerUuid())) {
				bot.setAggressive(true);
				activated++;
			}
		}

		int finalActivated = activated;
		source.sendFeedback(() -> Text.literal(
				"Activated " + finalActivated + " bot(s). They will now attack any real player they can see."
		), true);
		return activated;
	}

	private static int declareWar(CommandContext<ServerCommandSource> ctx) {
		ServerCommandSource source = ctx.getSource();
		int teamA = IntegerArgumentType.getInteger(ctx, "teamId");
		int teamB = IntegerArgumentType.getInteger(ctx, "enemyTeamId");

		if (teamA == teamB) {
			source.sendError(Text.literal("A team cannot go to war with itself."));
			return 0;
		}

		TeamManager.get(source.getWorld()).declareWar(teamA, teamB);
		source.sendFeedback(() -> Text.literal("Team " + teamA + " and Team " + teamB + " are now at war!"), true);
		return 1;
	}
}
