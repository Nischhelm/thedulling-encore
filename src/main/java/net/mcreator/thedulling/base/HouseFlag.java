package net.mcreator.thedulling.base;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class HouseFlag {
   private static final TagKey<Block> TAG = BlockTags.create(ResourceLocation.fromNamespaceAndPath("thedulling", "house_flag_blocks"));

   public static boolean isHousey(BlockState state) {
      return state.is(TAG);
   }
}
