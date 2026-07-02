package net.mcreator.thedulling;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Supplier;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

public class GhastTormentShardLootModifier extends LootModifier {
   public static final Supplier<Codec<GhastTormentShardLootModifier>> CODEC = Suppliers.memoize(
      () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, GhastTormentShardLootModifier::new))
   );

   protected GhastTormentShardLootModifier(LootItemCondition[] conditionsIn) {
      super(conditionsIn);
   }

   protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
      generatedLoot.add(new ItemStack((ItemLike)ThedullingModItems.TORMENT_SHARD.get()));
      return generatedLoot;
   }

   public Codec<? extends IGlobalLootModifier> codec() {
      return CODEC.get();
   }
}
