# Build notes — read this before your first `./gradlew build`

This project was written entirely in a sandboxed environment with **no network access**
to Maven Central, Fabric's Maven, or Mojang's servers — only GitHub and a couple of
package registries were reachable. That means none of this code has been compiled or
run against the real Minecraft 1.21.11 + Fabric API jars. It's written carefully and
consistently with current (late-2025/2026-era) Fabric/Yarn conventions, but you should
expect to fix a small number of compile errors on the first real build. This file is a
map of exactly where to look.

## 1. Versions in `gradle.properties`

`yarn_mappings` and `fabric_version` are best-effort placeholders. Check
https://fabricmc.net/develop/ for the exact Yarn build for 1.21.11, and
https://modrinth.com/mod/fabric-api/versions for the matching Fabric API version, and
update `gradle.properties` accordingly.

## 2. `EntityAttributes` constant names (`WarBotEntity.applyTierStats`)

Code uses `EntityAttributes.MAX_HEALTH`, `EntityAttributes.MOVEMENT_SPEED`,
`EntityAttributes.ATTACK_DAMAGE`. Some Minecraft versions around the 1.21 cycle
renamed these from the older `GENERIC_MAX_HEALTH` / `GENERIC_MOVEMENT_SPEED` /
`GENERIC_ATTACK_DAMAGE` style. If the compiler can't find these constants, check
`net.minecraft.entity.attribute.EntityAttributes` in your decompiled sources/IDE
autocomplete and swap in whichever names that build actually uses.

## 3. `NbtCompound` getters with defaults (`WarBotEntity.readCustomDataFromNbt`)

Code calls `nbt.getString("key", default)`, `nbt.getInt("key", default)`,
`nbt.getBoolean("key", default)`. NBT read methods changed shape a few times around
1.20.5+ (some versions return `Optional<T>` instead of taking a default parameter). If
these don't compile, the fix is mechanical: either use the `Optional`-returning form
(`nbt.getString("key").orElse(default)`) or whatever your exact version's equivalent is.

## 4. `FabricEntityTypeBuilder.trackRangeBlocks(int)` (`ModEntities`)

Some Fabric API versions name this `trackRangeChunks(int)` instead (block count vs.
chunk count). If it doesn't compile, swap the method name — it only affects how far
away the entity stays loaded/synced to clients, not game logic, so either is safe.

## 5. `ServerCommandSource.getPlayer()` (`WwCommand`, `TeamCommand`)

Used as the nullable "may or may not have been run by a player" accessor. If your
version only exposes `getPlayerOrThrow()` (which throws `CommandSyntaxException`
instead of returning null), wrap the call in a try/catch or check
`source.getEntity() instanceof ServerPlayerEntity` instead.

## 6. `World.iterateEntities()` (`WwCommand.activateTeamless`)

Used to scan all loaded entities in the world for `/ww ak`. This method has existed on
`World`/`ServerWorld` across recent versions, but if it's missing/renamed, replace it
with `world.getEntitiesByClass(WarBotEntity.class, box, predicate)` using a very large
bounding box (e.g. centered on the executor with a few-thousand-block radius), same
pattern already used elsewhere in this codebase (`WarBotTargetGoal`).

## 7. Enchantment system

Deliberately **not used anywhere** in this codebase (`LoadoutFactory` equips plain,
unenchanted gear). This was the single riskiest, most version-fragile API in the whole
project (enchantments became fully data-driven/registry-based in 1.20.5+, with a fairly
involved application API), so it was skipped entirely rather than guessed at. If you
want enchanted gear, that's the first thing to add once you can compile-and-fix
iteratively against the real jar — look at how `net.minecraft.enchantment.EnchantmentHelper`
and `RegistryKeys.ENCHANTMENT` are used elsewhere in your Minecraft version's sources for
the exact pattern.

## 8. Team persistence

`TeamManager` intentionally keeps team membership and war declarations in memory only
(resets on restart) rather than using Minecraft's `PersistentState`/Codec saved-data
API, which is the other high-risk, frequently-changed API surface. See the class-level
comment in `TeamManager.java` for the reasoning and what to change if you want
persistence.

## General approach if something doesn't compile

Everything funnels through a small number of classes (`WarBotEntity`, `LoadoutFactory`,
`WwCommand`, `TeamManager`), so a compile error should point at one isolated spot, not
ripple through the project. Fix the signature/name to match your exact 1.21.11 jar and
move on — the logic around it (team math, combat tactics, command parsing) doesn't
depend on Minecraft's internals and shouldn't need to change.
