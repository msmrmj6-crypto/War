# War

A Fabric mod for Minecraft 1.21.11: spawn an army of AI combat bots, send them after
real players solo, or split them into up to 4 teams and have them fight each other (and
any real player who joins a team).

This is a from-scratch project — it does not reuse or depend on any other mod's code.

## Commands

All commands require operator permission (permission level 2).

### Spawn bots without a team ("mercenaries")

```
/ww <lt|mt|ht> spawn <count> <class> [diamond|netherite]
```

- `lt` / `mt` / `ht` — difficulty tier (low / medium / high). Scales health, damage and
  speed; `ht` is noticeably stronger than `lt`.
- `<count>` — how many bots to spawn (1-200), e.g. `50`.
- `<class>` — which weapon class: `macespear`, `maceultra`, or `sword`.
- `[diamond|netherite]` — optional, defaults to `diamond`. Controls the bot's armor and
  weapon material.

Example: `/ww ht spawn 50 macespear diamond`

These bots spawn passive — they won't attack anyone until you activate them:

```
/ww ak
```

Activates **your own** mercenary bots (the ones you personally spawned). Once active,
they attack any real player they can see — including you. Play alone and only you are
nearby, so only you get attacked; bring a friend along and both of you are targets. They
do **not** single out "the owner" specially — any real player is fair game, which is
what makes solo-testing-your-own-army work the same as a real fight.

### Team vs. team

```
/ww team <1-4> <lt|mt|ht> spawn <count> <class> [diamond|netherite]
```

Same as above, but the bots are assigned to a team (1 through 4) instead of being
ownerless mercenaries.

Example: `/ww team 1 ht spawn 40 maceultra netherite`

To set two teams against each other:

```
/ww team <A> ak <B>
```

Example: `/ww team 1 ak 2` — Team 1 and Team 2 are now at war. This is mutual: Team 2's
bots will immediately start targeting Team 1's bots (and any real player registered to
Team 1) too, not just the other way around.

### Put a real player on a team

```
/team <1-4> <playerName>
```

Example: `/team 2 Steve` — Steve is now considered a member of Team 2. If Team 2 is at
war with Team 1, Team 1's bots will treat Steve as an enemy and attack him on sight, and
Team 2's bots will leave him alone.

## Bot classes

The class system is open-ended on purpose (per the original request: "not just mace,
also sword and more"). Each class is one enum constant in `WarBotClass` plus one
`CombatBrain` implementation:

- **macespear** — reach-focused mace fighter: holds at range, lunges in with a forward
  dash + thrust.
- **maceultra** — the heavy-hitter "boss" variant: jumps, comes down with a falling
  smash (bonus damage scales with fall distance) and a strong knockback follow-up.
- **sword** — sword + shield fighter. Specifically watches for an enemy mace-wielder
  jumping overhead (5+ blocks above it) and raises its shield to block the smash,
  instead of just standing there and eating it.

Adding a new class later is two steps: add a constant to `WarBotClass`, write a new
`CombatBrain` implementation in `com.war.mod.combat`, done.

## Known limitations / fixed-by-design

- **No fire/burn bug.** `WarBotEntity.isFireImmune()` is hard-coded `true`, and no gear
  in `LoadoutFactory` carries Fire Aspect. Bots can't catch fire and won't ever hand out
  burn damage — this directly addresses the complaint about the original mod's sword.
- **Team membership is in-memory**, not saved to disk (see `TeamManager`'s class
  comment for why, and what to change if you want it to survive a server restart).

See `BUILD_NOTES.md` before your first build — there are a handful of Minecraft API
calls that need a quick sanity check against the real 1.21.11 jar.
