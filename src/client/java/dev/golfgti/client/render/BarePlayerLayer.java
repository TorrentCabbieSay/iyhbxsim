package dev.golfgti.client.render;

import dev.golfgti.GolfGti;
import dev.golfgti.village.FolkPose;
import dev.golfgti.village.Intimacy;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * A player undressed for a scene: its own head on a bare body, a man's or a woman's as its part in the scene has
 * it. The body is a villager's, jointed as theirs is and put in the same poses, drawn where the player's own, which
 * is hidden meanwhile, would have been.
 */
public class BarePlayerLayer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	private static final Identifier MAN = GolfGti.id("textures/entity/citizen/man_0_bare.png");
	private static final Identifier WOMAN = GolfGti.id("textures/entity/citizen/woman_0_bare.png");
	private static final CitizenModel.Look MAN_LOOK = new CitizenModel.Look("man_0", false, false, 0, 1f, 0.98f);
	private static final CitizenModel.Look WOMAN_LOOK = new CitizenModel.Look("woman_0", true, false, 0, 1.12f, 1.06f);

	private final CitizenModel body;

	public BarePlayerLayer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
		super(context);
		this.body = new CitizenModel(CitizenModel.data().createModel());
	}

	/** Whether this player's own body and clothes are left undrawn, this layer standing in for them. */
	public static boolean shown(AbstractClientPlayerEntity player) {
		return Intimacy.undressed(player) && !player.isInvisible() && !player.isSpectator();
	}

	@Override
	public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, AbstractClientPlayerEntity player, float limbAngle, float limbDistance,
			float tickDelta, float animationProgress, float headYaw, float headPitch) {
		if (!shown(player)) {
			return;
		}
		boolean man = Intimacy.man(player);
		float[] rig = LovePose.rig(player, FolkPose.MAN, animationProgress);
		this.body.put(rig);
		this.body.show(man ? MAN_LOOK : WOMAN_LOOK, true, true, Intimacy.sexTurn(player), CitizenModel.parted(rig));
		VertexConsumer buffer = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(man ? MAN : WOMAN));
		this.body.drawBody(matrices, buffer, light, OverlayTexture.DEFAULT_UV);
	}
}
