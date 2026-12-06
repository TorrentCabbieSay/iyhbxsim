package dev.golfgti.client.render;

import dev.golfgti.GolfGti;
import dev.golfgti.village.Intimacy;
import net.minecraft.client.model.ModelPart;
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
 * it. The body is a villager's, drawn where the player's own, which is hidden meanwhile, would have been.
 */
public class BarePlayerLayer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
	private static final Identifier MAN = GolfGti.id("textures/entity/citizen/man_0_bare.png");
	private static final Identifier WOMAN = GolfGti.id("textures/entity/citizen/woman_0_bare.png");

	private final ModelPart body;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;
	private final ModelPart bust;
	private final ModelPart sex;
	private final ModelPart sac;

	public BarePlayerLayer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
		super(context);
		ModelPart root = CitizenModel.data().createModel();
		this.body = root.getChild("body");
		this.rightArm = root.getChild("right_arm");
		this.leftArm = root.getChild("left_arm");
		this.rightLeg = root.getChild("right_leg");
		this.leftLeg = root.getChild("left_leg");
		this.bust = this.body.getChild("bust");
		this.sex = this.body.getChild("sex");
		this.sac = this.body.getChild("sac");
		this.body.getChild("skirt").visible = false;
		this.rightArm.getChild("cane").visible = false;
		for (ModelPart small : new ModelPart[] {this.sex, this.sac}) {
			small.xScale = 0.5f;
			small.yScale = 0.5f;
			small.zScale = 0.5f;
		}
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
		PlayerEntityModel<AbstractClientPlayerEntity> own = getContextModel();
		this.body.copyTransform(own.body);
		this.rightArm.copyTransform(own.rightArm);
		this.leftArm.copyTransform(own.leftArm);
		this.rightLeg.copyTransform(own.rightLeg);
		this.leftLeg.copyTransform(own.leftLeg);
		boolean man = Intimacy.man(player);
		this.bust.visible = !man;
		this.sex.visible = man;
		this.sac.visible = man;
		this.sex.pitch = Intimacy.roused(player) ? CitizenModel.ERECT : 0.2f;
		VertexConsumer buffer = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(man ? MAN : WOMAN));
		for (ModelPart part : new ModelPart[] {this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg}) {
			part.render(matrices, buffer, light, OverlayTexture.DEFAULT_UV);
		}
	}
}
