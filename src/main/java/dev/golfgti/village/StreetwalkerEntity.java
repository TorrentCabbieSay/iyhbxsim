package dev.golfgti.village;

import dev.golfgti.net.InterludePayload;
import dev.golfgti.net.OpenServicesPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A woman of the village streets, out at night where the game rule allows. She has a dancer's figure and one
 * of her looks, but no pole: she waits on her corner and beckons whoever comes near. Used, she says what she
 * offers and for how much ({@link Services}); paid, she comes over, puts her arms about the client, and the
 * rest is not shown: his screen goes dark for as long as it takes, and he is the better for it after.
 */
public class StreetwalkerEntity extends DancerEntity {
	private static final String LOOK = "StreetLook";
	private static final String OUTFIT = "Outfit";
	private static final String CORNER = "Corner";
	private static final String PASSING = "Passing";
	private static final double REACH = 6.0;
	private static final double NEAR = 1.9;
	private static final int WALK_TICKS = 200;
	/** Ticks after a client before she takes another. */
	private static final int REST_TICKS = 200;
	/** Ticks she is seen in his arms before the screen goes dark. */
	private static final int LEAD_TICKS = 40;
	/** Ticks she takes putting herself to rights after. */
	private static final int AFTER_TICKS = 70;

	private boolean ready;
	/** She came with the night and goes with it; one put there by hand stays. */
	private boolean passing;
	private Vec3d corner;
	private PlayerEntity client;
	private int service;
	/** What she wears, by its number among {@link Costumes#STREET}, and what the client paid for the service. */
	private int outfit = -1;
	private int paid;
	private int timer;
	private int rest;

	public StreetwalkerEntity(EntityType<? extends StreetwalkerEntity> type, World world) {
		super(type, world);
		setMode(STREET);
	}

	/** She is one of those the village's night brings out. */
	void passing() {
		this.passing = true;
	}

	@Override
	protected void live() {
		if (!adult()) {
			discard();
			return;
		}
		if (!this.ready) {
			if (this.outfit < 0) {
				this.outfit = this.random.nextInt(Costumes.STREET.length);
			}
			if (costume() != Costumes.street(this.outfit)) {
				setAppearance(this.random.nextInt(LOOKS), Costumes.street(this.outfit));
			}
			giveCharacter();
			if (!hasCustomName()) {
				setCustomName(Text.literal(NAMES[this.random.nextInt(NAMES.length)]));
			}
			if (this.corner == null) {
				this.corner = getPos();
			}
			this.ready = true;
		}
		tickCharacter();
		switch (mode()) {
			case COMING -> come();
			case EMBRACE -> serve();
			case AFTER -> after();
			default -> waitAbout();
		}
	}

	private void waitAbout() {
		if (mode() != STREET) {
			setMode(STREET);
		}
		if (this.rest > 0) {
			this.rest--;
		}
		if (this.passing && getWorld().isDay() && getWorld().getClosestPlayer(this, 24.0) == null) {
			discard();
			return;
		}
		PlayerEntity near = getWorld().getClosestPlayer(this, REACH);
		if (near != null && !near.isSpectator()) {
			getNavigation().stop();
			faceTo(near);
		} else if (this.age % 200 == 0 && this.random.nextInt(3) == 0) {
			getNavigation().startMovingTo(this.corner.x + this.random.nextInt(9) - 4, this.corner.y, this.corner.z + this.random.nextInt(9) - 4, 0.45);
		}
	}

	private void come() {
		if (!hasClient(12.0) || --this.timer <= 0 && squaredDistanceTo(this.client) >= 16.0) {
			// He went off, or she could not get to him: what he paid is his again
			if (this.client instanceof ServerPlayerEntity player && player.isAlive() && !player.getAbilities().creativeMode) {
				player.getInventory().offerOrDrop(new ItemStack(Items.EMERALD, this.paid));
				player.sendMessage(Text.translatable("message.golfgti.streetwalker_refund", getDisplayName()), true);
			}
			done();
			return;
		}
		if (squaredDistanceTo(this.client) < NEAR * NEAR || this.timer <= 0) {
			getNavigation().stop();
			this.timer = Services.ticks(this.service) + LEAD_TICKS;
			setMode(EMBRACE);
			this.client.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, this.timer, 6, false, false, false));
		} else if (this.age % 10 == 0) {
			getNavigation().startMovingTo(this.client, 0.6);
		}
	}

	private void serve() {
		if (!hasClient(4.0)) {
			done();
			return;
		}
		faceTo(this.client);
		// A kiss and a cuddle is all there to be seen; for more than that the screen goes dark
		if (this.service != Services.COMPANY && this.timer == Services.ticks(this.service) && this.client instanceof ServerPlayerEntity player) {
			ServerPlayNetworking.send(player, new InterludePayload(this.timer));
		}
		if (this.timer % 20 == 0 && getWorld() instanceof ServerWorld world) {
			world.spawnParticles(ParticleTypes.HEART, getX(), getY() + 2.0, getZ(), 2, 0.3, 0.2, 0.3, 0.0);
		}
		if (--this.timer <= 0) {
			treat(this.client, this.service);
			this.timer = AFTER_TICKS;
			setMode(AFTER);
		}
	}

	/** The light is back: a step away from him, her hair and skirt put straight, a kiss blown, and to her corner. */
	private void after() {
		if (hasClient(8.0)) {
			faceTo(this.client);
		}
		if (--this.timer <= 0) {
			if (getWorld() instanceof ServerWorld world) {
				world.sendEntityStatus(this, KISS);
			}
			done();
		}
	}

	/** What each of her services does for the client: the dearer, the more. */
	private void treat(PlayerEntity player, int service) {
		switch (service) {
			case Services.COMPANY -> player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 300, 0));
			case Services.QUICK -> {
				player.heal(8f);
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 400, 1));
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 2400, 0));
			}
			default -> {
				player.setHealth(player.getMaxHealth());
				player.getHungerManager().add(20, 1.0f);
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 600, 1));
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, 1));
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 6000, 0));
				player.addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK, 6000, 0));
			}
		}
		if (getWorld() instanceof ServerWorld world) {
			world.spawnParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.8, player.getZ(), 4 + 4 * service, 0.3, 0.2, 0.3, 0.0);
		}
		player.sendMessage(Text.translatable("message.golfgti.streetwalker_done", getDisplayName()), true);
		befriend(player, this.paid);
		say(player, Lines.Situation.SERVICE_END, false);
	}

	private void done() {
		this.client = null;
		this.rest = REST_TICKS;
		setMode(STREET);
	}

	private boolean hasClient(double reach) {
		return this.client != null && this.client.isAlive() && !this.client.isSpectator() && this.client.getWorld() == getWorld()
				&& squaredDistanceTo(this.client) < reach * reach;
	}

	private void faceTo(PlayerEntity player) {
		face((float) (MathHelper.atan2(player.getZ() - getZ(), player.getX() - getX()) * MathHelper.DEGREES_PER_RADIAN) - 90f);
	}

	/** A client has said what he wants of her: if he can pay for it, she takes the emeralds and comes over. */
	public void buy(ServerPlayerEntity player, int service) {
		if (!Services.valid(service) || !this.ready || !adult() || !isAlive() || player.isSpectator() || squaredDistanceTo(player) > REACH * REACH) {
			return;
		}
		if (mode() != STREET || this.rest > 0) {
			busy(player);
			return;
		}
		// Her price is her own for this client: what the screen showed is not trusted
		int price = priceFor(player, Services.price(service));
		if (!player.getAbilities().creativeMode) {
			if (player.getInventory().count(Items.EMERALD) < price) {
				player.sendMessage(Text.translatable("message.golfgti.streetwalker_short", getDisplayName(), price), true);
				return;
			}
			player.getInventory().remove(stack -> stack.isOf(Items.EMERALD), price, player.playerScreenHandler.getCraftingInput());
		}
		this.client = player;
		this.service = service;
		this.paid = price;
		this.timer = WALK_TICKS;
		setMode(COMING);
		playSound(Club.TIP, 0.7f, 1.0f);
		player.sendMessage(Text.translatable("message.golfgti.streetwalker_coming", getDisplayName()), true);
	}

	@Override
	protected ActionResult interactMob(PlayerEntity player, Hand hand) {
		if (!isAlive() || player.isSpectator() || hand != Hand.MAIN_HAND) {
			return ActionResult.PASS;
		}
		if (player instanceof ServerPlayerEntity guest && this.ready) {
			if (mode() == STREET && this.rest <= 0) {
				say(guest, Lines.Situation.GREET, false);
				ServerPlayNetworking.send(guest, new OpenServicesPayload(getId(), tierOf(guest)));
			} else {
				busy(player);
			}
		}
		return ActionResult.success(getWorld().isClient);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putBoolean(PASSING, this.passing);
		if (this.ready) {
			nbt.putInt(LOOK, look());
			nbt.putInt(OUTFIT, this.outfit);
			nbt.putDouble(CORNER + "X", this.corner.x);
			nbt.putDouble(CORNER + "Y", this.corner.y);
			nbt.putDouble(CORNER + "Z", this.corner.z);
		}
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		this.passing = nbt.getBoolean(PASSING);
		if (nbt.contains(LOOK)) {
			// One saved before there were outfits wears the first, as she always did
			this.outfit = nbt.contains(OUTFIT) ? Math.floorMod(nbt.getInt(OUTFIT), Costumes.STREET.length) : 0;
			setAppearance(nbt.getInt(LOOK), Costumes.street(this.outfit));
			this.corner = new Vec3d(nbt.getDouble(CORNER + "X"), nbt.getDouble(CORNER + "Y"), nbt.getDouble(CORNER + "Z"));
		}
	}
}
