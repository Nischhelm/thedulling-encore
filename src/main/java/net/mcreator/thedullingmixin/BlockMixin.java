package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.VoidTouchHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Block.class})
public class BlockMixin {
   @Inject(
      method = {"popResource(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void thedulling$voidTouchVacuumDrops(Level level, BlockPos pos, ItemStack stack, CallbackInfo ci) {
      if (level != null && !level.isClientSide()) {
         if (stack == null || stack.isEmpty()) {
            ci.cancel();
         } else if (VoidTouchHooks.shouldVacuumDrops()) {
            ServerPlayer player = VoidTouchHooks.getCurrentPlayer();
            if (player != null && player.isAlive()) {
               ItemStack remaining = stack.copy();
               player.getInventory().add(remaining);
               player.containerMenu.broadcastChanges();
               if (!remaining.isEmpty()) {
                  ItemEntity itemEntity = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), remaining);
                  itemEntity.setDefaultPickUpDelay();
                  level.addFreshEntity(itemEntity);
               }

               ci.cancel();
            }
         }
      }
   }
}
