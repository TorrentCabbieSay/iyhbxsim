package dev.golfgti.village;

import net.minecraft.entity.EntityType;
import net.minecraft.item.Items;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;

/** Whoever keeps the bar of the Vanilla Unicorn: a shopkeeper as the garage's mechanic is, with drinks for his stock. */
public class BartenderEntity extends MechanicEntity {
	public BartenderEntity(EntityType<? extends BartenderEntity> type, World world) {
		super(type, world);
	}

	@Override
	protected void fillRecipes() {
		TradeOfferList offers = getOffers();
		for (Village.Drink drink : Village.barStock()) {
			offers.add(new TradeOffer(new TradedItem(Items.EMERALD, drink.emeralds()), drink.stack().copy(), STOCK, 0, 0f));
		}
	}
}
