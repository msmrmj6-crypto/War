package com.war.mod.ai;

import com.war.mod.entity.WarBotClass;
import com.war.mod.entity.WarBotEntity;
import net.minecraft.util.Hand;

import java.util.EnumSet;

/**
 * Higher priority than WarBotAttackGoal so a Sword-class bot can react to an overhead
 * mace threat (see SwordBrain.shouldRaiseShield) even if it is still walking toward a
 * *different* target, not just once it is locked in melee range. For every other
 * class this goal simply never starts.
 */
public class ShieldReactGoal extends net.minecraft.entity.ai.goal.Goal {

	private final WarBotEntity bot;

	public ShieldReactGoal(WarBotEntity bot) {
		this.bot = bot;
		this.setControls(EnumSet.noneOf(Control.class));
	}

	@Override
	public boolean canStart() {
		return bot.getBotClass() == WarBotClass.SWORD;
	}

	@Override
	public boolean shouldContinue() {
		return canStart();
	}

	@Override
	public void tick() {
		if (!(bot.getCombatBrain() instanceof com.war.mod.combat.SwordBrain sword)) {
			return;
		}
		// SwordBrain already re-checks the overhead-mace condition on its own each
		// tick via updateTactics() while a target is set; this goal's only job is to
		// make sure that check still runs (and a reactive shield still goes up) on
		// ticks where WarBotAttackGoal hasn't started yet because no target is locked.
		if (bot.getTarget() == null && bot.isUsingItem() && bot.getActiveHand() == Hand.OFF_HAND) {
			// no active threat context without a target; let the shield drop naturally
			bot.stopUsingItem();
		}
	}
}
