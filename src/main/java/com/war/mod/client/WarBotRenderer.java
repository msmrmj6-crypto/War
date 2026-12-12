package com.war.mod.client;

import com.war.mod.entity.WarBotEntity;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.text.Text;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;

/**
 * Makes a WarBotEntity look and hold its weapon like a real player, without the bot ever
 * being a real PlayerLikeEntity (that would require a full architecture rewrite, since
 * PlayerLikeEntity extends LivingEntity directly and has none of the MobEntity goal/AI
 * plumbing our bots depend on). Instead we hand-build a PlayerEntityRenderState every
 * frame and reuse the vanilla player model + held-item rendering helpers, which are
 * generic over the render-state type rather than tied to a real player instance.
 */
public class WarBotRenderer extends LivingEntityRenderer<WarBotEntity, PlayerEntityRenderState, PlayerEntityModel> {

	private static final Identifier DEFAULT_SKIN =
			Identifier.of("minecraft", "textures/entity/player/wide/steve.png");

	public WarBotRenderer(EntityRendererFactory.Context context) {
		super(context, new PlayerEntityModel(context.getPart(EntityModelLayers.PLAYER), false), 0.5f);
		this.addFeature(new HeldItemFeatureRenderer<>(this));
	}

	@Override
	public PlayerEntityRenderState createRenderState() {
		return new PlayerEntityRenderState();
	}

	@Override
	public void updateRenderState(WarBotEntity bot, PlayerEntityRenderState state, float tickDelta) {
		super.updateRenderState(bot, state, tickDelta);

		// Fills mainArm/arm poses/held-item states/swing progress from the bot's actual
		// held items and swingHand() calls - this is what makes it hold its weapon and
		// swing it the way a real player does.
		ArmedEntityRenderState.updateRenderState(bot, state, this.itemModelResolver, tickDelta);

		state.equippedHeadStack = bot.getEquippedStack(EquipmentSlot.HEAD);
		state.equippedChestStack = bot.getEquippedStack(EquipmentSlot.CHEST);
		state.equippedLegsStack = bot.getEquippedStack(EquipmentSlot.LEGS);
		state.equippedFeetStack = bot.getEquippedStack(EquipmentSlot.FEET);

		state.skinTextures = resolveSkin(bot);
		state.spectator = false;
		state.hatVisible = true;
		state.jacketVisible = true;
		state.leftPantsLegVisible = true;
		state.rightPantsLegVisible = true;
		state.leftSleeveVisible = true;
		state.rightSleeveVisible = true;
		state.capeVisible = false;
		state.extraEars = false;
		state.playerName = Text.literal("");
	}

	private SkinTextures resolveSkin(WarBotEntity bot) {
		// TODO: randomize between Steve/Alex and real Mojang-resolved skins per bot.
		return SkinTextures.create(skinAsset(DEFAULT_SKIN), null, null, PlayerSkinType.WIDE);
	}

	private static AssetInfo.TextureAsset skinAsset(Identifier texture) {
		return new AssetInfo.TextureAsset() {
			@Override
			public Identifier texturePath() {
				return texture;
			}

			@Override
			public Identifier id() {
				return texture;
			}
		};
	}

	@Override
	public Identifier getTexture(PlayerEntityRenderState state) {
		return state.skinTextures != null ? state.skinTextures.body().texturePath() : DEFAULT_SKIN;
	}
}
