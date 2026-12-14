package com.war.mod.entity;

import com.war.mod.ai.ShieldReactGoal;
import com.war.mod.ai.WarBotAttackGoal;
import com.war.mod.ai.WarBotTargetGoal;
import com.war.mod.combat.CombatBrain;
import com.war.mod.loadout.LoadoutFactory;
import com.war.mod.team.TeamManager;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.Uuids;
import net.minecraft.world.World;

import java.util.UUID;

/**
 * The core AI combat bot. Deliberately subclasses ZombieEntity so we inherit a working
 * body model/skin, equipment rendering, pathfinding and attribute set for free, and only
 * replace its brain (goals) and gear. Everything combat-specific (what weapon it uses,
 * how it fights, whether it carries a shield) is delegated to a WarBotClass + its
 * CombatBrain, so new classes can be added without touching this file.
 */
public class WarBotEntity extends ZombieEntity {

	private WarBotClass botClass = WarBotClass.SWORD;
	private WarTier tier = WarTier.MT;
	private CombatBrain combatBrain = botClass.createBrain(this);

	/** 0 = no team (a "mercenary" bot spawned with plain /ww spawn). 1-4 = team id. */
	private int team = 0;

	/** Who spawned this bot, used for teamless /ww ak scoping. */
	private UUID ownerUuid;

	/** Teamless bots only: set true by /ww ak, makes them hunt any real player. */
	private boolean aggressive = false;

	private int attackCooldown = 0;

	public WarBotEntity(EntityType<? extends WarBotEntity> entityType, World world) {
		super(entityType, world);
		this.setPersistent();
	}

	public static DefaultAttributeContainer.Builder createWarBotAttributes() {
		return ZombieEntity.createZombieAttributes();
	}

	@Override
	protected void initGoals() {
		// Deliberately NOT calling super.initGoals(): we don't want vanilla Zombie
		// goals (its own melee attack goal, door breaking, etc.) fighting with our
		// own CombatBrain-driven attack goal below.
		this.goalSelector.add(0, new SwimGoal(this));
		this.goalSelector.add(1, new ShieldReactGoal(this));
		this.goalSelector.add(2, new WarBotAttackGoal(this));
		this.goalSelector.add(6, new WanderAroundGoal(this, 0.6));
		this.goalSelector.add(7, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
		this.goalSelector.add(8, new LookAroundGoal(this));

		this.targetSelector.add(1, new WarBotTargetGoal(this));
	}

	/** Fixes the "bots catch fire / burn the player" complaint from the original mod at the source. */
	@Override
	public boolean isFireImmune() {
		return true;
	}

	@Override
	public boolean canImmediatelyDespawn(double distanceSquared) {
		return false; // these bots are placed deliberately, they should not vanish
	}

	// --- player-like sounds (it looks like a player now, so it shouldn't moan/hiss like
	// the ZombieEntity it's built on under the hood) ---

	@Override
	protected SoundEvent getAmbientSound() {
		return null; // zombies groan periodically even when idle; a player makes no such noise
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ENTITY_PLAYER_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.ENTITY_PLAYER_DEATH;
	}

	@Override
	protected SoundEvent getSplashSound() {
		return SoundEvents.ENTITY_PLAYER_SPLASH;
	}

	@Override
	protected SoundEvent getSwimSound() {
		return SoundEvents.ENTITY_PLAYER_SWIM;
	}

	// --- configuration, called right after spawning ---

	public void configure(WarBotClass botClass, WarTier tier, int team, UUID ownerUuid, com.war.mod.entity.GearMaterial gear) {
		this.botClass = botClass;
		this.tier = tier;
		this.team = team;
		this.ownerUuid = ownerUuid;
		this.combatBrain = botClass.createBrain(this);
		this.applyTierStats();
		if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
			LoadoutFactory.equip(serverWorld, this, botClass, gear);
		}
	}

	private void applyTierStats() {
		var maxHealth = this.getAttributeInstance(EntityAttributes.MAX_HEALTH);
		if (maxHealth != null) {
			maxHealth.setBaseValue(maxHealth.getBaseValue() * tier.healthMultiplier);
			this.setHealth(this.getMaxHealth());
		}
		var movementSpeed = this.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
		if (movementSpeed != null) {
			movementSpeed.setBaseValue(movementSpeed.getBaseValue() * tier.speedMultiplier);
		}
		var attackDamage = this.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
		if (attackDamage != null) {
			attackDamage.setBaseValue(attackDamage.getBaseValue() * tier.damageMultiplier);
		}
	}

	// --- accessors used by goals / brains / commands ---

	public WarBotClass getBotClass() {
		return botClass;
	}

	public WarTier getTier() {
		return tier;
	}

	public CombatBrain getCombatBrain() {
		return combatBrain;
	}

	public int getTeam() {
		return team;
	}

	public boolean hasTeam() {
		return team > 0;
	}

	public UUID getOwnerUuid() {
		return ownerUuid;
	}

	public boolean isAggressive() {
		return aggressive;
	}

	public void setAggressive(boolean aggressive) {
		this.aggressive = aggressive;
	}

	public boolean canAttackNow() {
		return attackCooldown <= 0;
	}

	public void tickAttackCooldown() {
		if (attackCooldown > 0) attackCooldown--;
	}

	public void resetAttackCooldown() {
		attackCooldown = combatBrain.getPostAttackCooldownTicks();
	}

	/** Wraps the base melee attack (damage, knockback, enchantments) so combat brains don't need protected access. */
	public boolean performBaseAttack(LivingEntity target) {
		if (this.getEntityWorld() instanceof ServerWorld serverWorld) {
			return this.tryAttack(serverWorld, target);
		}
		return false;
	}

	/** True if `other` belongs to a team that is currently at war with this bot's team. */
	public boolean isEnemyOf(WarBotEntity other) {
		if (this.team <= 0 || other.team <= 0 || this.team == other.team) {
			return false;
		}
		if (!(this.getEntityWorld() instanceof ServerWorld serverWorld)) {
			return false;
		}
		return TeamManager.get(serverWorld).areAtWar(this.team, other.team);
	}

	@Override
	protected void writeCustomData(WriteView view) {
		super.writeCustomData(view);
		view.putString("WarBotClass", botClass.id);
		view.putString("WarTier", tier.id);
		view.putInt("WarTeam", team);
		view.putBoolean("WarAggressive", aggressive);
		if (ownerUuid != null) {
			view.put("WarOwner", Uuids.CODEC, ownerUuid);
		}
	}

	@Override
	protected void readCustomData(ReadView view) {
		super.readCustomData(view);
		WarBotClass savedClass = WarBotClass.fromId(view.getString("WarBotClass", WarBotClass.SWORD.id));
		WarTier savedTier = WarTier.fromId(view.getString("WarTier", WarTier.MT.id));
		this.botClass = savedClass != null ? savedClass : WarBotClass.SWORD;
		this.tier = savedTier != null ? savedTier : WarTier.MT;
		this.team = view.getInt("WarTeam", 0);
		this.aggressive = view.getBoolean("WarAggressive", false);
		view.read("WarOwner", Uuids.CODEC).ifPresent(uuid -> this.ownerUuid = uuid);
		this.combatBrain = this.botClass.createBrain(this);
	}
}
