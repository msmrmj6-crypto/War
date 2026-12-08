package com.war.mod.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.war.mod.team.TeamManager;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * `/team <1-4> <playerName>` - registers a real, currently-online player as a member
 * of that team, so team-vs-team bots (and `/ww team <A> ak <B>`) treat them as part of
 * that side rather than as a neutral bystander.
 */
public final class TeamCommand {

	private TeamCommand() {
	}

	public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
		dispatcher.register(literal("team")
				.requires(source -> CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK).test(source))
				.then(argument("teamId", IntegerArgumentType.integer(1, 4))
						.then(argument("playerName", StringArgumentType.word())
								.executes(TeamCommand::joinTeam))));
	}

	private static int joinTeam(CommandContext<ServerCommandSource> ctx) {
		ServerCommandSource source = ctx.getSource();
		int teamId = IntegerArgumentType.getInteger(ctx, "teamId");
		String playerName = StringArgumentType.getString(ctx, "playerName");

		ServerPlayerEntity target = source.getServer().getPlayerManager().getPlayer(playerName);
		if (target == null) {
			source.sendError(Text.literal("Player '" + playerName + "' is not online."));
			return 0;
		}

		TeamManager.get(source.getWorld()).setPlayerTeam(target.getUuid(), teamId);
		source.sendFeedback(() -> Text.literal(target.getName().getString() + " has joined Team " + teamId + "."), true);
		return 1;
	}
}
