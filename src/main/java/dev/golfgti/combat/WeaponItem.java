package dev.golfgti.combat;

import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A weapon that is swung with the view, not clicked: see {@link Melee}. Held up with the use button it guards
 * against what comes from in front, and a longsword is then gripped by the blade for a short, hard thrust.
 */
public class WeaponItem extends Item {
	public enum Kind {
		/** Cuts and thrusts; taken by the blade, its point finds the gaps in armour. */
		LONGSWORD(3.3, 7f, 6f, false, 2, -2.6f, 420),
		/** The heaviest cut, and the one that takes limbs off most readily; no point to speak of. */
		BATTLE_AXE(3.0, 10f, 2.5f, false, 4, -3.0f, 380),
		/** Blunt: it draws little blood and severs nothing, but armour is no help against it and a blow to the head stuns. */
		FLANGED_MACE(2.8, 8f, 3f, true, 3, -3.0f, 520);

		/** How far from the eye the weapon reaches, in blocks. */
		public final double reach;
		/** The harm of a full swing and of a thrust, before where it lands and what it meets are reckoned. */
		public final float cut;
		public final float thrust;
		public final boolean blunt;
		final int vanillaDamage;
		final float attackSpeed;
		final int durability;

		Kind(double reach, float cut, float thrust, boolean blunt, int vanillaDamage, float attackSpeed, int durability) {
			this.reach = reach;
			this.cut = cut;
			this.thrust = thrust;
			this.blunt = blunt;
			this.vanillaDamage = vanillaDamage;
			this.attackSpeed = attackSpeed;
			this.durability = durability;
		}
	}

	public final Kind kind;

	public WeaponItem(Kind kind) {
		super(new Item.Settings().maxDamage(kind.durability)
				.attributeModifiers(SwordItem.createAttributeModifiers(ToolMaterials.IRON, kind.vanillaDamage, kind.attackSpeed)));
		this.kind = kind;
	}

	@Override
	public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
		if (hand != Hand.MAIN_HAND) {
			return TypedActionResult.pass(user.getStackInHand(hand));
		}
		user.setCurrentHand(hand);
		return TypedActionResult.consume(user.getStackInHand(hand));
	}

	@Override
	public UseAction getUseAction(ItemStack stack) {
		return UseAction.BLOCK;
	}

	@Override
	public int getMaxUseTime(ItemStack stack, LivingEntity user) {
		return 72000;
	}

	@Override
	public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
		return false;
	}

	@Override
	public void appendTooltip(ItemStack stack, Item.TooltipContext context, List<Text> tooltip, TooltipType type) {
		tooltip.add(Text.translatable(getTranslationKey() + ".tooltip").formatted(Formatting.GRAY));
		tooltip.add(Text.translatable("item.golfgti.weapon.tooltip.1").formatted(Formatting.DARK_GRAY));
		tooltip.add(Text.translatable("item.golfgti.weapon.tooltip.2").formatted(Formatting.DARK_GRAY));
		tooltip.add(Text.translatable("item.golfgti.weapon.tooltip.3").formatted(Formatting.DARK_GRAY));
	}
}
