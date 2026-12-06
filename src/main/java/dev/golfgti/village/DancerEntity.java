package dev.golfgti.village;

import dev.golfgti.net.OpenDancerChoicePayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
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
 * for him alone before going back. Who dances in the VIP room is the guest's to say: used with anything but an
 * emerald, she offers the choice of the four and of what is worn.
 */
public class DancerEntity extends PathAwareEntity {
	/** How far in front of her the pole stands, in blocks: the template puts her so, and the renderer turns her about it. */
	public static final float POLE = 0.6f;
	/** How many looks there are (hair, its style, eyes, colour). The costumes are told apart by {@link Costumes}. */
	public static final int LOOKS = 6;
	/** Two more, not among those she may have for her own, for the VIP room where the game rule allows them: lingerie, and the same without its bra. */
	public static final int VIP_COSTUME = 3;
	public static final int TOPLESS = 4;
	/** Nothing but her heels: not to be asked for, but tipped for. */
	public static final int NUDE = 5;
	/** Not the club's: what {@link StreetwalkerEntity} wears, the first of four outfits. */
	public static final int STREET_COSTUME = 6;
	/** Added later, so numbered after the rest: three more for the stage, three more for the street. */
	public static final int LATEX = 7;
	public static final int SHOWGIRL = 8;
	public static final int COWGIRL = 9;
	public static final int STREET_DRESS = 10;
	public static final int STREET_TRENCH = 11;
	public static final int STREET_LEATHER = 12;
	public static final int ALL_COSTUMES = 13;
	/** Ticks after the last tip before she dresses again and the count starts over. */
	private static final int DRESS_TICKS = 3600;
	/** What she is doing: {@link #mode()}. */
	public static final int ON_POLE = 0;
	public static final int COMING = 1;
	public static final int PRIVATE = 2;
	public static final int RETURNING = 3;
	/** A private dance has turns of this: close to the guest, her back to him. */
	public static final int LAP = 4;
	/** Those of {@link StreetwalkerEntity}: waiting on her corner, and in a client's arms. */
	public static final int STREET = 5;
	public static final int EMBRACE = 6;
	/** After it: she puts her hair and her skirt to rights. */
	public static final int AFTER = 7;
	/** How she answers a tip: sent to the clients as an entity status. */
	public static final byte KISS = 80;
	public static final byte WAVE = 81;
	/** A guest who paid for it has his hand on her breast. */
	public static final byte TOUCH = 82;
	public static final float REACTION_TICKS = 36f;
	public static final float TOUCH_TICKS = 50f;

	private static final TrackedData<Integer> APPEARANCE = DataTracker.registerData(DancerEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> MODE = DataTracker.registerData(DancerEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> ROUTINE = DataTracker.registerData(DancerEntity.class, TrackedDataHandlerRegistry.INTEGER);
	protected static final String[] NAMES = {"Sapphire", "Roxy", "Candy", "Lola", "Ruby", "Jade", "Misty", "Scarlett", "Amber", "Crystal", "Bella", "Kiki"};
	private static final String VIP = "Vip";
	private static final String LOOK = "Look";
	private static final String COSTUME = "Costume";
	private static final String HOME = "PoleHome";
	private static final String HOME_YAW = "PoleYaw";
	private static final String LOOK_NAMES = "LookNames";
	private static final String ASKED_COSTUME = "AskedCostume";
	private static final String TIPS = "Tips";
	private static final String SINCE_TIP = "SinceTip";
	private static final String PERSONALITY = "Personality";
	private static final String ROUTINE_KEY = "Routine";
	private static final String MOOD = "Mood";
	private static final String REGULARS = "Regulars";
	private static final String GUEST = "Guest";
	private static final String EMERALDS = "Emeralds";
	private static final String SEEN = "Seen";
	/** How near a guest must be to say who dances. */
	private static final double ASK_REACH = 8.0;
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
	/** In the VIP room: what each of the looks is called there, and the costume a guest asked for, if any did. */
	private final String[] lookNames = new String[LOOKS];
	private int askedCostume = -1;
	/** In the VIP room: the emeralds she has been tipped since she last dressed, and how long ago the last was. */
	private int tips;
	private int sinceTip;
	/** The guest she is walking over to has paid to touch her, and what he paid. */
	private boolean touchPaid;
	private int touchCost;
	/** What she is like (see {@link Lines}), how she feels (see {@link Mood}), whether she has a routine of her own yet, and whom she knows. */
	private int personality = -1;
	private int mood = Mood.START;
	private boolean routineKnown;
	private final Regulars regulars = new Regulars();
	/** The variant of line she said last, and how long her private dance is for this guest. */
	private int lastLine = -1;
	private int danceTicks = DANCE_TICKS;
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
		builder.add(ROUTINE, Choreography.CLASSIC);
	}

	/** Which of the {@link Choreography} routines she dances at her pole. */
	public int routine() {
		return Choreography.routine(this.dataTracker.get(ROUTINE));
	}

	/** Which of the looks is hers. */
	public int look() {
		return this.dataTracker.get(APPEARANCE) % LOOKS;
	}

	/** Which costume she wears. */
	public int costume() {
		return this.dataTracker.get(APPEARANCE) / LOOKS % ALL_COSTUMES;
	}

	public int mode() {
		return this.dataTracker.get(MODE);
	}

	protected void setMode(int mode) {
		this.dataTracker.set(MODE, mode);
	}

	protected void setAppearance(int look, int costume) {
		this.dataTracker.set(APPEARANCE, Math.floorMod(look, LOOKS) + LOOKS * Math.floorMod(costume, ALL_COSTUMES));
	}

	@Override
	protected void mobTick() {
		super.mobTick();
		live();
	}

	/** What she does each tick. */
	protected void live() {
		if (!this.settled) {
			settle();
		}
		tickCharacter();
		if (this.tips > 0 && ++this.sinceTip > DRESS_TICKS) {
			this.tips = 0;
		}
		int costume = this.vip ? vipCostume() : this.ownCostume;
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
			this.ownCostume = Costumes.STAGE[this.random.nextInt(Costumes.STAGE.length)];
			setAppearance(look, this.ownCostume);
			this.chosen = true;
		}
		giveCharacter();
		if (!this.routineKnown) {
			// The one the neighbours dance least, so that dancers side by side do not move alike
			int[] used = new int[Choreography.COUNT];
			for (DancerEntity other : others) {
				used[other.routine()]++;
			}
			List<Integer> rare = new ArrayList<>();
			for (int routine = 0; routine < used.length; routine++) {
				if (rare.isEmpty() || used[routine] < used[rare.get(0)]) {
					rare.clear();
				}
				if (rare.isEmpty() || used[routine] == used[rare.get(0)]) {
					rare.add(routine);
				}
			}
			this.dataTracker.set(ROUTINE, rare.get(this.random.nextInt(rare.size())));
			this.routineKnown = true;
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
		if (this.vip) {
			nameLooks(others);
		}
		this.settled = true;
	}

	/** In the VIP room any of the looks may be asked for: each has a name there, none of them a neighbour's. */
	private void nameLooks(List<DancerEntity> others) {
		List<String> free = new ArrayList<>(Arrays.asList(NAMES));
		for (DancerEntity other : others) {
			if (other.hasCustomName()) {
				free.remove(other.getCustomName().getString());
			}
		}
		if (this.lookNames[look()] == null) {
			this.lookNames[look()] = getCustomName().getString();
		}
		for (String name : this.lookNames) {
			free.remove(name);
		}
		for (int look = 0; look < LOOKS; look++) {
			if (this.lookNames[look] == null) {
				this.lookNames[look] = free.isEmpty() ? NAMES[this.random.nextInt(NAMES.length)] : free.remove(this.random.nextInt(free.size()));
			}
		}
	}

	/** What the VIP room's dancer wears: what was asked for, or else lingerie where the world allows it. */
	private int vipCostume() {
		int stripped = adult() ? Tipping.stripped(this.tips) : -1;
		if (stripped >= 0) {
			return stripped;
		}
		if (this.askedCostume < 0) {
			return adult() ? VIP_COSTUME : this.ownCostume;
		}
		return Costumes.vip(this.askedCostume) && !adult() ? this.ownCostume : this.askedCostume;
	}

	/** She is of one of the {@link Lines} personalities from her first moment, for good. */
	protected final void giveCharacter() {
		if (this.personality < 0) {
			this.personality = this.random.nextInt(Lines.PERSONALITIES.length);
		}
	}

	/** How well she knows a guest: {@link Familiarity#STRANGER} to {@link Familiarity#REGULAR}. */
	public int tierOf(PlayerEntity player) {
		return this.regulars.tier(player.getUuid());
	}

	/** What she asks of a guest for a price: less the better she knows him. */
	protected int priceFor(PlayerEntity player, int base) {
		return Familiarity.price(base, tierOf(player));
	}

	/** What she asks of him for letting him touch her. */
	public int touchPrice(PlayerEntity player) {
		return priceFor(player, Tipping.TOUCH);
	}

	/** Her mood lifts with a tip and sinks as time goes by; a happy one shows. */
	protected void tickCharacter() {
		if (this.age % Mood.DECAY_EVERY == 0) {
			this.mood = Mood.decayed(this.mood);
		}
		if (this.age % 30 == 0 && Mood.of(this.mood) == Mood.DELIGHTED && (mode() == ON_POLE || mode() == STREET) && getWorld() instanceof ServerWorld world) {
			world.spawnParticles(ParticleTypes.NOTE, getX(), getY() + 2.2, getZ(), 1, 0.25, 0.1, 0.25, 1.0);
		}
	}

	/** She says a line of her own, as her mood and her knowledge of the guest have it, to him only. */
	protected void say(PlayerEntity player, Lines.Situation situation, boolean overlay) {
		giveCharacter();
		this.regulars.seen(player.getUuid(), getWorld().getTime());
		int variant = Lines.next(this.lastLine, this.random.nextInt(Lines.VARIANTS - 1));
		this.lastLine = variant;
		String key = Lines.key(situation, this.personality, Mood.of(this.mood), tierOf(player), variant);
		player.sendMessage(Text.translatable("message.golfgti.dancer_says", getDisplayName(), Text.translatable(key, player.getName())), overlay);
	}

	protected void busy(PlayerEntity player) {
		say(player, Lines.Situation.BUSY, true);
	}

	/** A guest has left emeralds with her, tipped or paid: she is the more pleased and knows him the better. */
	protected void befriend(PlayerEntity player, int emeralds) {
		int before = tierOf(player);
		this.regulars.add(player.getUuid(), emeralds, getWorld().getTime());
		this.mood = Mood.tipped(this.mood, emeralds);
		int after = tierOf(player);
		if (after > before) {
			player.sendMessage(Text.translatable(after >= Familiarity.REGULAR ? "message.golfgti.dancer_regular" : "message.golfgti.dancer_familiar", getDisplayName()), false);
		}
	}

	/** The VIP room's dancer has been handed so many emeralds: they count towards what she takes off. */
	private void tipped(PlayerEntity player, int given) {
		if (!this.vip || !adult()) {
			return;
		}
		int before = this.tips;
		this.tips = Math.min(Tipping.ALL, this.tips + given);
		this.sinceTip = 0;
		if (Tipping.stripped(this.tips) != Tipping.stripped(before)) {
			player.sendMessage(Text.translatable(this.tips >= Tipping.ALL ? "message.golfgti.dancer_strips" : "message.golfgti.dancer_top", getDisplayName()), false);
			if (getWorld() instanceof ServerWorld world) {
				world.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.2, getZ(), 12, 0.4, 0.6, 0.4, 0.0);
			}
		} else if (this.tips < Tipping.ALL) {
			player.sendMessage(Text.translatable("message.golfgti.dancer_tips", this.tips, Tipping.ALL), true);
		}
	}

	/** A guest of the VIP room pays to touch her breast: she takes the emeralds, comes over and lets him. */
	public void touch(ServerPlayerEntity player) {
		if (!this.vip || !this.settled || !adult() || !isAlive() || player.isSpectator() || squaredDistanceTo(player) > ASK_REACH * ASK_REACH) {
			return;
		}
		if (mode() != ON_POLE) {
			busy(player);
			return;
		}
		// Her price is her own for this guest: what the screen showed is not trusted
		int price = touchPrice(player);
		if (!player.getAbilities().creativeMode) {
			if (player.getInventory().count(Items.EMERALD) < price) {
				player.sendMessage(Text.translatable("message.golfgti.streetwalker_short", getDisplayName(), price), true);
				return;
			}
			player.getInventory().remove(stack -> stack.isOf(Items.EMERALD), price, player.playerScreenHandler.getCraftingInput());
		}
		this.touchPaid = true;
		this.touchCost = price;
		this.guest = player;
		this.timer = WALK_TICKS;
		setMode(COMING);
		playSound(Club.TIP, 0.7f, 1.0f);
		player.sendMessage(Text.translatable("message.golfgti.streetwalker_coming", getDisplayName()), true);
	}

	/** A guest of the VIP room has said who is to dance and in what: she is on the podium at once. */
	public void choose(ServerPlayerEntity player, int look, int costume) {
		if (!this.vip || !this.settled || !isAlive() || player.isSpectator() || squaredDistanceTo(player) > ASK_REACH * ASK_REACH
				|| look < 0 || look >= LOOKS || !Costumes.askable(costume, adult())) {
			return;
		}
		if (mode() != ON_POLE) {
			busy(player);
			return;
		}
		boolean other = look != look();
		if (other) {
			// The tips were the other's
			this.tips = 0;
		}
		this.askedCostume = costume;
		setAppearance(look, vipCostume());
		setCustomName(Text.literal(this.lookNames[look]));
		if (getWorld() instanceof ServerWorld world) {
			world.spawnParticles(other ? ParticleTypes.POOF : ParticleTypes.HEART, getX(), getY() + 1.0, getZ(), other ? 14 : 4, 0.3, 0.6, 0.3, 0.02);
			world.sendEntityStatus(this, WAVE);
		}
		playSound(Club.TIP, 0.5f, 1.3f);
		player.sendMessage(Text.translatable("message.golfgti.dancer_chosen", getDisplayName()), true);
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
			this.danceTicks = Familiarity.danceTicks(DANCE_TICKS, tierOf(this.guest));
			this.timer = this.danceTicks;
			setMode(PRIVATE);
			treat(this.guest);
			if (this.touchPaid) {
				this.touchPaid = false;
				befriend(this.guest, this.touchCost);
				face((float) (MathHelper.atan2(this.guest.getZ() - getZ(), this.guest.getX() - getX()) * MathHelper.DEGREES_PER_RADIAN) - 90f);
				this.guest.swingHand(Hand.MAIN_HAND, true);
				this.guest.sendMessage(Text.translatable("message.golfgti.dancer_touch", getDisplayName()), false);
				if (getWorld() instanceof ServerWorld world) {
					world.sendEntityStatus(this, TOUCH);
					world.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.4, getZ(), 8, 0.3, 0.3, 0.3, 0.0);
				}
			}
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
		boolean lap = adult() && (this.danceTicks - this.timer) / LAP_TICKS % 2 == 1;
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
	protected boolean adult() {
		return getWorld().getGameRules().getBoolean(Village.ADULT_RULE);
	}

	private void leave() {
		if (this.touchPaid) {
			// She never got to him: he has his emeralds back
			this.touchPaid = false;
			if (this.guest != null && !this.guest.getAbilities().creativeMode) {
				this.guest.getInventory().offerOrDrop(new ItemStack(Items.EMERALD, this.touchCost));
				this.guest.sendMessage(Text.translatable("message.golfgti.streetwalker_refund", getDisplayName()), true);
			}
		}
		if ((mode() == PRIVATE || mode() == LAP) && this.guest instanceof ServerPlayerEntity player && player.isAlive() && player.getWorld() == getWorld()) {
			say(player, Lines.Situation.DANCE_END, false);
		}
		this.guest = null;
		this.timer = WALK_TICKS;
		setMode(RETURNING);
	}

	protected void face(float yaw) {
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
		if (!isAlive() || player.isSpectator()) {
			return ActionResult.PASS;
		}
		if (!held.isOf(Items.EMERALD)) {
			if (hand != Hand.MAIN_HAND || !this.vip && !held.isEmpty()) {
				return ActionResult.PASS;
			}
			if (player instanceof ServerPlayerEntity guest && this.settled) {
				if (!this.vip) {
					say(guest, Lines.Situation.GREET, false);
				} else if (mode() == ON_POLE) {
					say(guest, Lines.Situation.GREET, false);
					ServerPlayNetworking.send(guest, new OpenDancerChoicePayload(getId(), look(), costume(), adult(), List.of(this.lookNames),
							tierOf(guest), touchPrice(guest)));
				} else {
					busy(guest);
				}
			}
			return ActionResult.success(getWorld().isClient);
		}
		if (hand == Hand.OFF_HAND && this.vip && !player.getMainHandStack().isOf(Items.EMERALD)) {
			// The other hand has asked who dances: what this one holds is not a tip
			return ActionResult.PASS;
		}
		if (getWorld() instanceof ServerWorld world) {
			// Sneaking, he hands over all she still wants for taking everything off
			int given = this.vip && adult() && player.isSneaking() && this.tips < Tipping.ALL ? Math.min(held.getCount(), Tipping.ALL - this.tips) : 1;
			held.decrementUnlessCreative(given, player);
			world.spawnParticles(ParticleTypes.HEART, getX(), getY() + 1.6, getZ(), 5, 0.4, 0.3, 0.4, 0.0);
			playSound(Club.TIP, 0.7f, 0.95f + 0.1f * this.random.nextFloat());
			world.sendEntityStatus(this, this.random.nextBoolean() ? KISS : WAVE);
			if (this.settled) {
				befriend(player, given);
				say(player, Lines.Situation.TIP, false);
			}
			if (this.vip && this.settled) {
				tipped(player, given);
				if ((mode() == PRIVATE || mode() == LAP) && this.guest == player) {
					// Another emerald keeps her dancing
					this.danceTicks = Familiarity.danceTicks(DANCE_TICKS, tierOf(player));
					this.timer = this.danceTicks;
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

	/** Client side, for a figure shown in a list and not in the world: this look, this costume, dancing. */
	public void show(int look, int costume) {
		setAppearance(look, costume);
		setMode(PRIVATE);
	}

	@Override
	public void handleStatus(byte status) {
		if (status == KISS || status == WAVE || status == TOUCH) {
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
		if (this.lookNames[0] != null) {
			NbtList names = new NbtList();
			for (String name : this.lookNames) {
				names.add(NbtString.of(name));
			}
			nbt.put(LOOK_NAMES, names);
		}
		nbt.putInt(ASKED_COSTUME, this.askedCostume);
		nbt.putInt(TIPS, this.tips);
		nbt.putInt(SINCE_TIP, this.sinceTip);
		if (this.personality >= 0) {
			nbt.putInt(PERSONALITY, this.personality);
		}
		if (this.routineKnown) {
			nbt.putInt(ROUTINE_KEY, routine());
		}
		nbt.putInt(MOOD, this.mood);
		NbtList known = new NbtList();
		for (Regulars.Entry entry : this.regulars.entries()) {
			NbtCompound each = new NbtCompound();
			each.putUuid(GUEST, entry.guest());
			each.putInt(EMERALDS, entry.emeralds());
			each.putLong(SEEN, entry.seen());
			known.add(each);
		}
		nbt.put(REGULARS, known);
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
			this.ownCostume = Costumes.own(nbt.getInt(COSTUME));
			setAppearance(nbt.getInt(LOOK), this.ownCostume);
			this.chosen = true;
		}
		NbtList names = nbt.getList(LOOK_NAMES, NbtElement.STRING_TYPE);
		// A list from before there were so many looks is shorter: the rest are named when she settles
		for (int look = 0; look < Math.min(LOOKS, names.size()); look++) {
			this.lookNames[look] = names.getString(look);
		}
		this.askedCostume = nbt.contains(ASKED_COSTUME) && Costumes.askable(nbt.getInt(ASKED_COSTUME), true) ? nbt.getInt(ASKED_COSTUME) : -1;
		this.tips = MathHelper.clamp(nbt.getInt(TIPS), 0, Tipping.ALL);
		this.sinceTip = nbt.getInt(SINCE_TIP);
		// A dancer saved before she had a character is given one when she settles
		this.personality = nbt.contains(PERSONALITY) ? Lines.personality(nbt.getInt(PERSONALITY)) : -1;
		if (nbt.contains(ROUTINE_KEY)) {
			this.dataTracker.set(ROUTINE, Choreography.routine(nbt.getInt(ROUTINE_KEY)));
			this.routineKnown = true;
		}
		this.mood = nbt.contains(MOOD) ? Mood.clamp(nbt.getInt(MOOD)) : Mood.START;
		NbtList known = nbt.getList(REGULARS, NbtElement.COMPOUND_TYPE);
		for (int i = 0; i < known.size(); i++) {
			NbtCompound each = known.getCompound(i);
			if (each.containsUuid(GUEST)) {
				this.regulars.put(each.getUuid(GUEST), each.getInt(EMERALDS), each.getLong(SEEN));
			}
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
