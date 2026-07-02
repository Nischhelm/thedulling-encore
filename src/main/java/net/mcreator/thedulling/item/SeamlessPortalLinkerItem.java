package net.mcreator.thedulling.item;

import net.mcreator.thedulling.SeamlessPortalData;
import net.mcreator.thedulling.SeamlessPortalNetwork;
import net.mcreator.thedulling.block.SeamlessPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class SeamlessPortalLinkerItem extends Item {
   public SeamlessPortalLinkerItem() {
      super(new Properties().stacksTo(1));
   }

   public InteractionResult useOn(UseOnContext context) {
      Level level = context.getLevel();
      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      } else if (level instanceof ServerLevel serverLevel) {
         if (context.getPlayer() instanceof ServerPlayer player) {
            BlockPos var11 = context.getClickedPos();
            if (!(serverLevel.getBlockState(var11).getBlock() instanceof SeamlessPortalBlock)) {
               return InteractionResult.PASS;
            } else {
               ItemStack stack = context.getItemInHand();
               CompoundTag tag = stack.getOrCreateTag();
               if (!tag.contains("FirstPortalX")) {
                  storeFirstPortal(tag, serverLevel, var11);
                  player.displayClientMessage(Component.literal("Stored first portal."), true);
                  return InteractionResult.CONSUME;
               } else {
                  ResourceLocation storedDimension = ResourceLocation.tryParse(tag.getString("FirstPortalDimension"));
                  if (storedDimension != null && storedDimension.equals(serverLevel.dimension().location())) {
                     BlockPos firstPos = new BlockPos(tag.getInt("FirstPortalX"), tag.getInt("FirstPortalY"), tag.getInt("FirstPortalZ"));
                     if (firstPos.equals(var11)) {
                        clearFirstPortal(tag);
                        player.displayClientMessage(Component.literal("Portal link cancelled."), true);
                        return InteractionResult.CONSUME;
                     } else if (!(serverLevel.getBlockState(firstPos).getBlock() instanceof SeamlessPortalBlock)) {
                        clearFirstPortal(tag);
                        player.displayClientMessage(Component.literal("Portal link failed: first portal no longer exists."), true);
                        return InteractionResult.CONSUME;
                     } else {
                        SeamlessPortalData data = SeamlessPortalData.get(serverLevel.getServer());
                        data.link(serverLevel, firstPos, var11);
                        SeamlessPortalNetwork.syncToAllInLevel(serverLevel);
                        clearFirstPortal(tag);
                        player.displayClientMessage(Component.literal("Portals linked."), true);
                        return InteractionResult.CONSUME;
                     }
                  } else {
                     clearFirstPortal(tag);
                     player.displayClientMessage(Component.literal("Portal link failed: both portals must be in the same dimension."), true);
                     return InteractionResult.CONSUME;
                  }
               }
            }
         } else {
            return InteractionResult.PASS;
         }
      } else {
         return InteractionResult.PASS;
      }
   }

   private static void storeFirstPortal(CompoundTag tag, ServerLevel level, BlockPos pos) {
      tag.putString("FirstPortalDimension", level.dimension().location().toString());
      tag.putInt("FirstPortalX", pos.getX());
      tag.putInt("FirstPortalY", pos.getY());
      tag.putInt("FirstPortalZ", pos.getZ());
   }

   private static void clearFirstPortal(CompoundTag tag) {
      tag.remove("FirstPortalDimension");
      tag.remove("FirstPortalX");
      tag.remove("FirstPortalY");
      tag.remove("FirstPortalZ");
   }
}
