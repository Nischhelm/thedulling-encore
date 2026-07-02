package net.mcreator.thedullingmixin;

import net.mcreator.thedulling.enchantment.VoidTouchHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({ServerPlayerGameMode.class})
public class ServerPlayerGameModeMixin {
   @Shadow
   protected ServerPlayer player;

   @Inject(
      method = {"destroyBlock"},
      at = {@At("HEAD")}
   )
   private void thedulling$enterVoidTouchBreakContext(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      VoidTouchHooks.enterBreakContext(this.player);
   }

   @Inject(
      method = {"destroyBlock"},
      at = {@At("RETURN")}
   )
   private void thedulling$exitVoidTouchBreakContext(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      VoidTouchHooks.exitBreakContext();
   }

   @Redirect(
      method = {"destroyBlock"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/block/Block;playerDestroy(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/item/ItemStack;)V"
      )
   )
   private void thedulling$voidTouchUseTemporarySilkTool(
      Block block, Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity, ItemStack stack
   ) {
      block.playerDestroy(level, player, pos, state, blockEntity, VoidTouchHooks.makeSilkTouchDropTool(stack));
   }
}
