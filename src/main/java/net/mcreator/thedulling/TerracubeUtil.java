package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

public final class TerracubeUtil {
   public static final TagKey<Block> DULLBLOCK_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("minecraft", "dullblock"));
   public static final TagKey<Block> BLOCK_IMMUNE_TAG = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("thedulling", "blockimmune"));
   public static final int THORIUM_PROTECT_RADIUS = 8;

   private TerracubeUtil() {
   }

   public static boolean isCorruptionImmune(BlockState state) {
      return state.is(DULLBLOCK_TAG) || state.is(BLOCK_IMMUNE_TAG);
   }

   public static boolean isDull(LivingEntity e) {
      if (ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null) {
         return e.getAttributes() != null && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            : false;
      } else {
         return false;
      }
   }

   public static boolean hasInventory(Level level, BlockPos pos, BlockState state) {
      if (state.is(Blocks.ENDER_CHEST)) {
         return true;
      } else {
         BlockEntity be = level.getBlockEntity(pos);
         if (be == null) {
            return false;
         } else if (be instanceof Container) {
            return true;
         } else {
            try {
               return be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).isPresent();
            } catch (Throwable var5) {
               return true;
            }
         }
      }
   }

   public static boolean hasMenu(Level level, BlockPos pos, BlockState state) {
      try {
         MenuProvider mp = state.getMenuProvider(level, pos);
         return mp != null;
      } catch (Throwable var4) {
         return true;
      }
   }

   public static boolean isProtectedInteractable(Level level, BlockPos pos, BlockState state) {
      return hasInventory(level, pos, state) || hasMenu(level, pos, state);
   }

   public static boolean isThoriumProtected(Level level, BlockPos pos) {
      Block protector = (Block)ThedullingModBlocks.THORIUM_CORE.get();
      int r = 8;
      int r2 = 64;
      int px = pos.getX();
      int py = pos.getY();
      int pz = pos.getZ();
      MutableBlockPos m = new MutableBlockPos();

      for (int dx = -8; dx <= 8; dx++) {
         int dx2 = dx * dx;

         for (int dy = -8; dy <= 8; dy++) {
            int dxy2 = dx2 + dy * dy;
            if (dxy2 <= 64) {
               for (int dz = -8; dz <= 8; dz++) {
                  int d2 = dxy2 + dz * dz;
                  if (d2 <= 64) {
                     m.set(px + dx, py + dy, pz + dz);
                     if (level.isLoaded(m) && level.getBlockState(m).is(protector)) {
                        return true;
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   public static boolean hasThoriumCoreInRadius(Level level, BlockPos origin, int radius) {
      Block protector = (Block)ThedullingModBlocks.THORIUM_CORE.get();
      int r = Math.max(0, radius);
      int r2 = r * r;
      int ox = origin.getX();
      int oy = origin.getY();
      int oz = origin.getZ();
      MutableBlockPos m = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         int dx2 = dx * dx;

         for (int dy = -r; dy <= r; dy++) {
            int dxy2 = dx2 + dy * dy;
            if (dxy2 <= r2) {
               for (int dz = -r; dz <= r; dz++) {
                  int d2 = dxy2 + dz * dz;
                  if (d2 <= r2) {
                     m.set(ox + dx, oy + dy, oz + dz);
                     if (level.isLoaded(m) && level.getBlockState(m).is(protector)) {
                        return true;
                     }
                  }
               }
            }
         }
      }

      return false;
   }
}
