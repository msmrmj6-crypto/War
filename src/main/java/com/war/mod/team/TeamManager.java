package com.war.mod.team;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Tracks which team (1-4) each real player has joined via `/team`, and which team pairs
 * are currently at war (declared via `/ww team <A> ak <B>`).
 *
 * NOTE: kept in memory per-server rather than using Minecraft's PersistentState/Codec
 * saved-data API on purpose. That API's exact shape changes between versions and is
 * the single riskiest thing to get byte-perfect without being able to compile against
 * the real 1.21.11 jar in this environment (see BUILD_NOTES.md). This trades "team
 * membership resets on server restart" for "compiles reliably". If you want it to
 * survive restarts, that's the first thing to swap in once you can build & test
 * locally - everything else in the mod only talks to this class through the methods
 * below, so the swap is isolated to this one file.
 */
public class TeamManager {

	private static final Map<MinecraftServer, TeamManager> INSTANCES = new WeakHashMap<>();

	private final Map<UUID, Integer> playerTeams = new HashMap<>();
	private final Set<Long> atWarPairs = new HashSet<>();

	public static TeamManager get(ServerWorld world) {
		return INSTANCES.computeIfAbsent(world.getServer(), server -> new TeamManager());
	}

	public void setPlayerTeam(UUID playerUuid, int team) {
		if (team <= 0) {
			playerTeams.remove(playerUuid);
		} else {
			playerTeams.put(playerUuid, team);
		}
	}

	/** Returns 0 if the player hasn't joined a team. */
	public int getPlayerTeam(UUID playerUuid) {
		return playerTeams.getOrDefault(playerUuid, 0);
	}

	/** Declares war between two teams. Mutual by design: per the user's spec, team B
	 *  retaliating against team A (and anyone registered to team A, players included)
	 *  is automatic once war is declared either way - there is no one-sided war. */
	public void declareWar(int teamA, int teamB) {
		atWarPairs.add(pairKey(teamA, teamB));
	}

	public boolean areAtWar(int teamA, int teamB) {
		if (teamA == teamB) return false;
		return atWarPairs.contains(pairKey(teamA, teamB));
	}

	private static long pairKey(int a, int b) {
		int lo = Math.min(a, b);
		int hi = Math.max(a, b);
		return ((long) lo << 32) | (hi & 0xffffffffL);
	}
}
