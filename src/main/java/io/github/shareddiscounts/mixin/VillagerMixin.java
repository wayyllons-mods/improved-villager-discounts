package io.github.shareddiscounts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.shareddiscounts.Config;
import java.util.UUID;
import net.minecraft.world.entity.ai.gossip.GossipContainer;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class VillagerMixin {
	@Shadow
	@Final
	private GossipContainer gossips;

	/**
	 * Replaces the flat permanent discount for cures with a percentage of the base price, shared by all players.
	 * Like Hero of the Village, it takes at least 1 off and ignores demand.
	 */
	@Inject(
		method = "updateSpecialPrices",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/npc/villager/Villager;resetSpecialPrices()V",
			shift = At.Shift.AFTER
		)
	)
	private void sharedDiscounts$discountCures(CallbackInfo ci) {
		int cap = sharedDiscounts$cap(GossipType.MAJOR_POSITIVE);
		int pooled = Math.min(this.sharedDiscounts$total(GossipType.MAJOR_POSITIVE), cap);
		int maxDiscount = Config.maxDiscount();
		if (pooled == 0 || maxDiscount == 0) {
			return;
		}

		for (MerchantOffer offer : ((Villager) (Object) this).getOffers()) {
			// A multiplier of 0 marks a trade that ignores reputation.
			if (offer.getPriceMultiplier() > 0) {
				int reduction = offer.getBaseCostA().getCount() * maxDiscount * pooled / (100 * cap);
				offer.addToSpecialPriceDiff(-Math.max(reduction, 1));
			}
		}
	}

	/**
	 * Takes the other positive gossip, the temporary bonus of a fresh cure and trading, from one pool that all players
	 * share. It stays a flat discount as in vanilla. Negative gossip stays per-player. Only the price calculation is
	 * hooked, so iron golems still judge each player by their own reputation.
	 */
	@ModifyExpressionValue(
		method = "updateSpecialPrices",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/npc/villager/Villager;getPlayerReputation(Lnet/minecraft/world/entity/player/Player;)I"
		)
	)
	private int sharedDiscounts$usePool(int reputation, @Local(argsOnly = true) Player player) {
		for (GossipType type : GossipType.values()) {
			if (type.weight > 0) {
				int pooled = type == GossipType.MAJOR_POSITIVE ? 0 : Math.min(this.sharedDiscounts$total(type), sharedDiscounts$cap(type));
				reputation += pooled * type.weight - this.gossips.getReputation(player.getUUID(), t -> t == type);
			}
		}

		return reputation;
	}

	/**
	 * Vanilla stores at most one cure per player. Further cures by the same player are stored under a random UUID,
	 * which belongs to nobody: they count towards the pool, but every stored value stays within vanilla's limits.
	 */
	@WrapOperation(
		method = "onReputationEventFrom",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/ai/gossip/GossipContainer;add(Ljava/util/UUID;Lnet/minecraft/world/entity/ai/gossip/GossipType;I)V"
		)
	)
	private void sharedDiscounts$stackCure(GossipContainer gossips, UUID player, GossipType type, int amount, Operation<Void> add) {
		if (type == GossipType.MAJOR_POSITIVE && gossips.getReputation(player, t -> t == type) > 0) {
			if (this.sharedDiscounts$total(type) >= sharedDiscounts$cap(type)) {
				return;
			}

			player = UUID.randomUUID();
		}

		add.call(gossips, player, type, amount);
	}

	@Unique
	private int sharedDiscounts$total(GossipType type) {
		return this.gossips.getGossipEntries().values().stream().mapToInt(entries -> entries.getInt(type)).sum();
	}

	@Unique
	private static int sharedDiscounts$cap(GossipType type) {
		return type == GossipType.MAJOR_POSITIVE
			? Config.maxCures() * GossipType.REPUTATION_CHANGE_PER_EVERLASTING_MEMORY
			: type.max;
	}
}
