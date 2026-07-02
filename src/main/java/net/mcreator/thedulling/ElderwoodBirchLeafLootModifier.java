package net.mcreator.thedulling;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Supplier;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

public class ElderwoodBirchLeafLootModifier extends LootModifier {
   public static final Supplier<Codec<ElderwoodBirchLeafLootModifier>> CODEC = Suppliers.memoize(
      () -> RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, ElderwoodBirchLeafLootModifier::new))
   );

   public ElderwoodBirchLeafLootModifier(LootItemCondition[] conditionsIn) {
      super(conditionsIn);
   }

   public Codec<? extends IGlobalLootModifier> codec() {
      return CODEC.get();
   }

   @NotNull
   protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
      ItemStack tool = (ItemStack)context.getParamOrNull(LootContextParams.TOOL);
      BlockState state = (BlockState)context.getParamOrNull(LootContextParams.BLOCK_STATE);
      if (tool == null || state == null) {
         return generatedLoot;
      } else if (!tool.is((Item)ThedullingModItems.ELDERWOOD_SHEARS.get())) {
         return generatedLoot;
      } else if (!state.is(Blocks.BIRCH_LEAVES)) {
         return generatedLoot;
      } else if (context.getLevel().random.nextFloat() >= 0.5F) {
         return generatedLoot;
      } else {
         generatedLoot.clear();
         generatedLoot.add(new ItemStack((ItemLike)ThedullingModItems.HALLOWED_LEAF.get()));
         return generatedLoot;
      }
   }
}
