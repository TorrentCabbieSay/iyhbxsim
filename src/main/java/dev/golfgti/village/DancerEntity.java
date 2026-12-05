package dev.golfgti.village;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * A dancer of the Vanilla Unicorn. She stands where she was put, facing her pole, and does not walk: the turn
 * round the pole is drawn, not moved. An emerald handed to her is a tip.
 */
public class DancerEntity extends PathAwareEntity {
	/** How far in front of her the pole stands, in blocks: the template puts her so, and the renderer turns her about it. */
	public static final float POLE = 0.6f;
	/** How many looks there are: hair, its style, eyes and the colour of the costume. */
	public static final int LOOKS = 4;
	private static final String VIP = "Vip";
	/** She dances in the VIP room: a tip buys a private dance, which does the player good. */
	private boolean vip;

	public DancerEntity(EntityType<? extends DancerEntity> type, World world) {
		super(type, world);
		setPersistent();
	}

	/**
	 * Which of the looks is hers. It follows from where she stands, so both sides agree on it with nothing sent,
	 * and the two dancers of a club, four blocks apart, never share one.
	 */
	public int look() {
		return Math.floorMod(Math.floorDiv(getBlockX() + getBlockZ(), 2), LOOKS);
	}

	@Override
	protected ActionResult interactMob(PlayerEntity player, Hand hand) {
		ItemStack held = player.getStackInHand(hand);
		if (!isAlive() || player.isSpectator() || !held.isOf(Items.EMERALD)) {
			return ActionResult.PASS;
		}
		if (getWorld() instanceof ServerWorld world) {
			held.decrementUnlessCreative(1, player);
			world.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.6, getZ(), 5, 0.4, 0.3, 0.4, 0.0);
			playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.2f);
			if (this.vip) {
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 400, 1));
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 2400, 0));
				world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.8, player.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
				player.sendMessage(Text.translatable("message.golfgti.private_dance"), true);
			}
		}
		return ActionResult.success(getWorld().isClient);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putBoolean(VIP, this.vip);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		this.vip = nbt.getBoolean(VIP);
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return ShopNpc.immune(source) || super.isInvulnerableTo(source);
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean cannotDespawn() {
		return true;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return null;
	}
}
