package dev.golfgti.client.render;

import dev.golfgti.GolfGti;
import dev.golfgti.village.DancerEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

/** Draws a dancer going round her pole. She herself stays where she is: only the figure turns. */
public class DancerRenderer extends MobEntityRenderer<DancerEntity, DancerModel> {
	/** One skin a look, in the order of {@link DancerEntity#look()}: tools/skin_chars.py DANCERS. */
	private static final Identifier[] TEXTURES = {skin("blonde"), skin("brunette"), skin("raven"), skin("red")};
	/** Degrees a tick: once round in eight seconds. */
	private static final float TURN = 2.25f;

	public DancerRenderer(EntityRendererFactory.Context context) {
		super(context, new DancerModel(context.getPart(DancerModel.LAYER)), 0.4f);
	}

	@Override
	protected void setupTransforms(DancerEntity dancer, MatrixStack matrices, float animationProgress, float bodyYaw, float tickDelta, float scale) {
		// The pole is in front of her; the whole figure is turned about it, so she goes on facing it
		float yaw = bodyYaw * MathHelper.RADIANS_PER_DEGREE;
		float x = -MathHelper.sin(yaw) * DancerEntity.POLE;
		float z = MathHelper.cos(yaw) * DancerEntity.POLE;
		matrices.translate(x, 0f, z);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(animationProgress * TURN));
		matrices.translate(-x, 0f, -z);
		super.setupTransforms(dancer, matrices, animationProgress, bodyYaw, tickDelta, scale);
	}

	@Override
	public Identifier getTexture(DancerEntity dancer) {
		return TEXTURES[dancer.look()];
	}

	private static Identifier skin(String name) {
		return GolfGti.id("textures/entity/npc/dancer_" + name + ".png");
	}
}
