package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.item.PlangentPickaxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({Block.class})
public class PlangentPickaxeLootMixin {
   private static final int BUILT_IN_FORTUNE = 2;

   @ModifyVariable(
      method = {"getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private static ItemStack thedulling$boostPlangentFortuneTool(ItemStack tool) {
      if (tool == null || tool.isEmpty()) {
         return tool;
      } else if (!(tool.getItem() instanceof PlangentPickaxeItem)) {
         return tool;
      } else {
         int currentFortune = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
         int boostedFortune = currentFortune + 2;
         ItemStack fakeTool = tool.copy();
         fakeTool.enchant(Enchantments.BLOCK_FORTUNE, boostedFortune);
         return fakeTool;
      }
   }
}
