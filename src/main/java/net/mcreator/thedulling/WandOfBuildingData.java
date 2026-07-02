package net.mcreator.thedulling;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public final class WandOfBuildingData {
   private static final String ROOT = "WandOfBuilding";
   private static final String ARMED = "Armed";
   private static final String ORIGIN_X = "OriginX";
   private static final String ORIGIN_Y = "OriginY";
   private static final String ORIGIN_Z = "OriginZ";

   private WandOfBuildingData() {
   }

   public static boolean isArmed(ItemStack stack) {
      CompoundTag tag = stack.getTagElement("WandOfBuilding");
      return tag != null && tag.getBoolean("Armed");
   }

   public static void setArmed(ItemStack stack, boolean armed) {
      CompoundTag tag = stack.getOrCreateTagElement("WandOfBuilding");
      tag.putBoolean("Armed", armed);
   }

   public static void setOrigin(ItemStack stack, BlockPos pos) {
      CompoundTag tag = stack.getOrCreateTagElement("WandOfBuilding");
      tag.putInt("OriginX", pos.getX());
      tag.putInt("OriginY", pos.getY());
      tag.putInt("OriginZ", pos.getZ());
   }

   public static BlockPos getOrigin(ItemStack stack) {
      CompoundTag tag = stack.getTagElement("WandOfBuilding");
      if (tag == null || !tag.getBoolean("Armed")) {
         return null;
      } else {
         return tag.contains("OriginX") && tag.contains("OriginY") && tag.contains("OriginZ")
            ? new BlockPos(tag.getInt("OriginX"), tag.getInt("OriginY"), tag.getInt("OriginZ"))
            : null;
      }
   }

   public static void clear(ItemStack stack) {
      stack.removeTagKey("WandOfBuilding");
   }
}
