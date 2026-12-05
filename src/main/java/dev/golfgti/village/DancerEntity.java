package dev.golfgti.village;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A dancer of the Vanilla Unicorn. She keeps to her pole, facing it: the turn round it is drawn, not moved. She
 * has a look, a costume and a name of her own, kept with her. An emerald handed to her is a tip, answered with
 * a blown kiss or a wave; the dancer of the VIP room leaves her pole for it, comes over to the guest and dances
 * for him alone before going back.
 */
public class DancerEntity extends PathAwareEntity {
	/** How far in front of her the pole stands, in blocks: the template puts her so, and the renderer turns her about it. */
	public static final float POLE = 0.6f;
	/** How many looks there are (hair, its style, eyes, colour) and how many costumes to each. */
	public static final int LOOKS = 4;
	public static final int COSTUMES = 3;
	/** One more, not among those she may have for her own: lingerie, for the VIP room where the game rule allows it. */
	public static final int VIP_COSTUME = 3;
	/** What she is doing: {@link #mode()}. */
	public static final int ON_POLE = 0;
	public static final int COMING = 1;
	public static final int PRIVATE = 2;
	public static final int RETURNING = 3;
	/** A private dance has turns of this: close to the guest, her back to him. */
	public static final int LAP = 4;
	/** How she answers a tip: sent to the clients as an entity status. */
	public static final byte KISS = 80;
	public static final byte WAVE = 81;
	public static final float REACTION_TICKS = 36f;

	private static final TrackedData<Integer> APPEARANCE = DataTracker.registerData(DancerEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> MODE = DataTracker.registerData(DancerEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final String[] NAMES = {"Sapphire", "Roxy", "Candy", "Lola", "Ruby", "Jade", "Misty", "Scarlett", "Amber", "Crystal", "Bella", "Kiki"};
	private static final String VIP = "Vip";
	private static final String LOOK = "Look";
	private static final String COSTUME = "Costume";
	private static final String HOME = "PoleHome";
	private static final String HOME_YAW = "PoleYaw";
	/** How long a private dance lasts, how long she may take to reach the guest, and how near him she stops. */
	private static final int DANCE_TICKS = 400;
	private static final int LAP_TICKS = 100;
	private static final int WALK_TICKS = 240;
	private static final double NEAR = 1.9;
	private static final double WALK_SPEED = 0.6;

	/** She dances in the VIP room: a tip buys a private dance, which does the player good. */
	private boolean vip;
	/** Whether her look is hers for good: one not yet chosen is, on her first tick, among those her neighbours lack. */
	private boolean chosen;
	/** The costume that is hers; what she is seen in may be the VIP room's instead. */
	private int ownCostume;
	private boolean settled;
	private Vec3d home;
	private float homeYaw;
	private PlayerEntity guest;
	private int timer;
	/** Client side: the last answer to a tip and the age it began at. */
	public byte reaction;
	public int reactionAge;

	public DancerEntity(EntityType<? extends DancerEntity> type, World world) {
		super(type, world);
		setPersistent();
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(APPEARANCE, 0);
		builder.add(MODE, ON_POLE);
	}

	/** Which of the looks is hers. */
	public int look() {
		return this.dataTracker.get(APPEARANCE) % LOOKS;
	}

	/** Which costume she wears. */
	public int costume() {
		return this.dataTracker.get(APPEARANCE) / LOOKS % (COSTUMES + 1);
	}

	public int mode() {
		return this.dataTracker.get(MODE);
	}

	private void setMode(int mode) {
		this.dataTracker.set(MODE, mode);
	}

	private void setAppearance(int look, int costume) {
		this.dataTracker.set(APPEARANCE, Math.floorMod(look, LOOKS) + LOOKS * Math.floorMod(costume, COSTUMES + 1));
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		if (!this.settled) {
			settle();
		}
		int costume = this.vip && adult() ? VIP_COSTUME : this.ownCostume;
		if (costume() != costume) {
			setAppearance(look(), costume);
		}
		switch (mode()) {
			case COMING -> come();
			case PRIVATE, LAP -> dance();
			case RETURNING -> goBack();
			default -> keepToPole();
		}
	}

	/** Her first moment in the world: a look and a name the dancers about her do not have, and where her pole is. */
	private void settle() {
		List<DancerEntity> others = getWorld().getEntitiesByClass(DancerEntity.class, getBoundingBox().expand(16.0), other -> other != this && other.settled);
		if (!this.chosen) {
			List<Integer> free = new ArrayList<>();
			for (int look = 0; look < LOOKS; look++) {
				int candidate = look;
				if (others.stream().noneMatch(other -> other.look() == candidate)) {
					free.add(look);
				}
			}
			int look = free.isEmpty() ? this.random.nextInt(LOOKS) : free.get(this.random.nextInt(free.size()));
			this.ownCostume = this.random.nextInt(COSTUMES);
			setAppearance(look, this.ownCostume);
			this.chosen = true;
		}
		if (!hasCustomName()) {
			List<String> free = new ArrayList<>();
			for (String name : NAMES) {
				if (others.stream().noneMatch(other -> other.hasCustomName() && name.equals(other.getCustomName().getString()))) {
					free.add(name);
				}
			}
			setCustomName(Text.literal(free.isEmpty() ? NAMES[this.random.nextInt(NAMES.length)] : free.get(this.random.nextInt(free.size()))));
		}
		if (this.home == null) {
			this.home = getPos();
			this.homeYaw = getYaw();
		}
		this.settled = true;
	}

	private void keepToPole() {
		double dx = getX() - this.home.x;
		double dz = getZ() - this.home.z;
		if (dx * dx + dz * dz > 0.25) {
			// Moved off it while the game was away, or pushed
			this.timer = WALK_TICKS;
			setMode(RETURNING);
			return;
		}
		face(this.homeYaw);
	}

	private void come() {
		if (!hasGuest(12.0)) {
			leave();
			return;
		}
		if (squaredDistanceTo(this.guest) < NEAR * NEAR || --this.timer <= 0 && squaredDistanceTo(this.guest) < 36.0) {
			getNavigation().stop();
			this.timer = DANCE_TICKS;
			setMode(PRIVATE);
			treat(this.guest);
			return;
		}
		if (this.timer <= 0) {
			leave();
		} else if (this.age % 10 == 0) {
			getNavigation().startMovingTo(this.guest, WALK_SPEED);
		}
	}

	private void dance() {
		if (!hasGuest(6.0) || --this.timer <= 0) {
			leave();
			return;
		}
		boolean lap = adult() && (DANCE_TICKS - this.timer) / LAP_TICKS % 2 == 1;
		if (mode() != (lap ? LAP : PRIVATE)) {
			setMode(lap ? LAP : PRIVATE);
		}
		float toGuest = (float) (MathHelper.atan2(this.guest.getZ() - getZ(), this.guest.getX() - getX()) * MathHelper.DEGREES_PER_RADIAN) - 90f;
		face(lap ? toGuest + 180f : toGuest);
		if (this.timer % 50 == 0 && getWorld() instanceof ServerWorld world) {
			world.spawnParticles(ParticleTypes.HEART, getX(), getY() + 2.0, getZ(), 2, 0.3, 0.2, 0.3, 0.0);
		}
	}

	private void goBack() {
		double dx = getX() - this.home.x;
		double dz = getZ() - this.home.z;
		if (dx * dx + dz * dz < 0.3 || --this.timer <= 0) {
			getNavigation().stop();
			setVelocity(Vec3d.ZERO);
			refreshPositionAndAngles(this.home.x, this.home.y, this.home.z, this.homeYaw, 0f);
			face(this.homeYaw);
			setMode(ON_POLE);
		} else if (this.age % 10 == 0) {
			getNavigation().startMovingTo(this.home.x, this.home.y, this.home.z, WALK_SPEED);
		}
	}

	private boolean hasGuest(double reach) {
		return this.guest != null && this.guest.isAlive() && !this.guest.isSpectator() && this.guest.getWorld() == getWorld()
				&& squaredDistanceTo(this.guest) < reach * reach;
	}

	/** Whether the world allows the VIP room its lingerie and lap dance. */
	private boolean adult() {
		return getWorld().getGameRules().getBoolean(Village.ADULT_RULE);
	}

	private void leave() {
		this.guest = null;
		this.timer = WALK_TICKS;
		setMode(RETURNING);
	}

	private void face(float yaw) {
		setYaw(yaw);
		setBodyYaw(yaw);
		setHeadYaw(yaw);
	}

	/** What a private dance does for the guest. */
	private void treat(PlayerEntity player) {
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 400, 1));
		player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 2400, 0));
		if (getWorld() instanceof ServerWorld world) {
			world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.8, player.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
		}
		player.sendMessage(Text.translatable("message.golfgti.private_dance"), true);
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
			world.sendEntityStatus(this, this.random.nextBoolean() ? KISS : WAVE);
			if (this.vip && this.settled) {
				if ((mode() == PRIVATE || mode() == LAP) && this.guest == player) {
					// Another emerald keeps her dancing
					this.timer = DANCE_TICKS;
					treat(player);
				} else if (mode() == ON_POLE || mode() == RETURNING) {
					this.guest = player;
					this.timer = WALK_TICKS;
					setMode(COMING);
					player.sendMessage(Text.translatable("message.golfgti.dancer_coming", getDisplayName()), true);
				}
			}
		}
		return ActionResult.success(getWorld().isClient);
	}

	@Override
	public void handleStatus(byte status) {
		if (status == KISS || status == WAVE) {
			this.reaction = status;
			this.reactionAge = this.age;
		} else {
			super.handleStatus(status);
		}
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putBoolean(VIP, this.vip);
		if (this.chosen) {
			nbt.putInt(LOOK, look());
			nbt.putInt(COSTUME, this.ownCostume);
		}
		if (this.home != null) {
			nbt.putDouble(HOME + "X", this.home.x);
			nbt.putDouble(HOME + "Y", this.home.y);
			nbt.putDouble(HOME + "Z", this.home.z);
			nbt.putFloat(HOME_YAW, this.homeYaw);
		}
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		this.vip = nbt.getBoolean(VIP);
		if (nbt.contains(LOOK)) {
			this.ownCostume = Math.floorMod(nbt.getInt(COSTUME), COSTUMES);
			setAppearance(nbt.getInt(LOOK), this.ownCostume);
			this.chosen = true;
		}
		if (nbt.contains(HOME + "X")) {
			this.home = new Vec3d(nbt.getDouble(HOME + "X"), nbt.getDouble(HOME + "Y"), nbt.getDouble(HOME + "Z"));
			this.homeYaw = nbt.getFloat(HOME_YAW);
		}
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
