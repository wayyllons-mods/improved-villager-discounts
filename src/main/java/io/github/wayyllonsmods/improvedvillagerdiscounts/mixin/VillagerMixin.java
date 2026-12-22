package io.github.wayyllonsmods.improvedvillagerdiscounts.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.wayyllonsmods.improvedvillagerdiscounts.Config;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.util.Mth;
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
	 * Replaces vanilla's flat permanent discount for cures with a percentage of the base price, shared by all players.
	 * Like Hero of the Village, the percentage takes at least 1 off and ignores demand.
	 */
	@Inject(
		method = "updateSpecialPrices",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/npc/villager/Villager;resetSpecialPrices()V",
			shift = At.Shift.AFTER
		)
	)
	private void villagerDiscounts$discountCures(CallbackInfo ci) {
		int total = this.villagerDiscounts$values(GossipType.MAJOR_POSITIVE).sum();
		if (total == 0) {
			return;
		}

		int cap = villagerDiscounts$cap(GossipType.MAJOR_POSITIVE);
		int pooled = Math.min(total, cap);
		int maxDiscount = Config.maxDiscount();
		// The best reputation that cures give any single player, which is what vanilla would price from.
		int vanillaReputation = Config.useLowestPrice()
			? this.villagerDiscounts$values(GossipType.MAJOR_POSITIVE).max().orElse(0) * GossipType.MAJOR_POSITIVE.weight
			: 0;

		for (MerchantOffer offer : ((Villager) (Object) this).getOffers()) {
			float multiplier = offer.getPriceMultiplier();
			// A multiplier of 0 marks a trade that ignores reputation.
			if (multiplier > 0) {
				int percentage = maxDiscount == 0
					? 0
					: Math.max(1, offer.getBaseCostA().getCount() * maxDiscount * pooled / (100 * cap));
				offer.addToSpecialPriceDiff(-Math.max(percentage, Mth.floor(vanillaReputation * multiplier)));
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
	private int villagerDiscounts$usePool(int reputation, @Local(argsOnly = true) Player player) {
		for (GossipType type : GossipType.values()) {
			if (type.weight > 0) {
				int pooled = type == GossipType.MAJOR_POSITIVE ? 0 : Math.min(this.villagerDiscounts$values(type).sum(), villagerDiscounts$cap(type));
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
	private void villagerDiscounts$stackCure(GossipContainer gossips, UUID player, GossipType type, int amount, Operation<Void> add) {
		if (type == GossipType.MAJOR_POSITIVE && gossips.getReputation(player, t -> t == type) > 0) {
			if (this.villagerDiscounts$values(type).sum() >= villagerDiscounts$cap(type)) {
				return;
			}

			player = UUID.randomUUID();
		}

		add.call(gossips, player, type, amount);
	}

	/** The stored values of a gossip type, one per player who has it. */
	@Unique
	private IntStream villagerDiscounts$values(GossipType type) {
		return this.gossips.getGossipEntries().values().stream().mapToInt(entries -> entries.getInt(type));
	}

	@Unique
	private static int villagerDiscounts$cap(GossipType type) {
		return type == GossipType.MAJOR_POSITIVE
			? Config.maxCures() * GossipType.REPUTATION_CHANGE_PER_EVERLASTING_MEMORY
			: type.max;
	}
}
