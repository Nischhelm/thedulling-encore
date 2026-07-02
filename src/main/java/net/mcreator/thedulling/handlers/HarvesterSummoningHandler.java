package net.mcreator.thedulling.handlers;

import net.mcreator.thedulling.entity.HarvesterEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.player.PlayerContainerEvent.Close;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public class HarvesterSummoningHandler {
   @SubscribeEvent
   public static void onContainerClosed(Close event) {
      Player player = event.getEntity();
      if (player != null) {
         Level level = player.level();
         if (!level.isClientSide) {
            if (event.getContainer() instanceof ChestMenu chestMenu) {
               int rows = chestMenu.getRowCount();
               int chestSlotCount = rows * 9;
               int nonEmpty = 0;
               int coreSlot = -1;

               for (int chestPos = 0; chestPos < chestSlotCount; chestPos++) {
                  ItemStack st = chestMenu.getSlot(chestPos).getItem();
                  if (!st.isEmpty()) {
                     if (++nonEmpty > 1) {
                        break;
                     }

                     if (st.is((Item)ThedullingModItems.SUMMONER_CORE.get())) {
                        coreSlot = chestPos;
                     }
                  }
               }

               if (nonEmpty == 1 && coreSlot >= 0) {
                  BlockPos chestPosx = findNearestActiveChest(player, 5);
                  if (chestPosx != null) {
                     if (isChestExactlyOneCore(level, chestPosx)) {
                        clearChestInventory(level, chestPosx);
                        removeChestOrDouble(level, chestPosx);
                        nudgePlayerFromCenter(player, chestPosx);
                        spawnHarvester(level, chestPosx);
                     }
                  }
               }
            }
         }
      }
   }

   private static BlockPos findNearestActiveChest(Player player, int radius) {
      Level level = player.level();
      BlockPos best = null;
      double bestDist2 = Double.MAX_VALUE;

      for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-radius, -1, -radius), player.blockPosition().offset(radius, 2, radius))) {
         BlockState st = level.getBlockState(pos);
         if (st.getBlock() instanceof ChestBlock) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof ChestBlockEntity) {
               ChestBlockEntity chestBE = (ChestBlockEntity)be;
               double d2 = player.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
               if (d2 < bestDist2) {
                  best = pos.immutable();
                  bestDist2 = d2;
               }
            }
         }
      }

      return best;
   }

   private static boolean isChestExactlyOneCore(Level level, BlockPos pos) {
      if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) {
         return false;
      } else {
         int nonEmpty = 0;
         boolean hasCore = false;

         for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack st = chest.getItem(i);
            if (!st.isEmpty()) {
               if (++nonEmpty > 1) {
                  return false;
               }

               hasCore = st.is((Item)ThedullingModItems.SUMMONER_CORE.get());
            }
         }

         return nonEmpty == 1 && hasCore;
      }
   }

   private static void clearChestInventory(Level level, BlockPos pos) {
      if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
         for (int i = 0; i < chest.getContainerSize(); i++) {
            chest.setItem(i, ItemStack.EMPTY);
         }

         chest.setChanged();
      }

      BlockPos other = otherHalfIfDouble(level, pos);
      if (other != null && level.getBlockEntity(other) instanceof ChestBlockEntity chest2) {
         for (int i = 0; i < chest2.getContainerSize(); i++) {
            chest2.setItem(i, ItemStack.EMPTY);
         }

         chest2.setChanged();
      }
   }

   private static void removeChestOrDouble(Level level, BlockPos pos) {
      BlockPos other = otherHalfIfDouble(level, pos);
      level.setBlock(pos, Blocks.AIR.defaultBlockState(), 35);
      if (other != null) {
         level.setBlock(other, Blocks.AIR.defaultBlockState(), 35);
      }
   }

   private static BlockPos otherHalfIfDouble(Level level, BlockPos pos) {
      BlockState st = level.getBlockState(pos);
      if (st.getBlock() instanceof ChestBlock chest) {
         ChestType type = (ChestType)st.getValue(ChestBlock.TYPE);
         if (type == ChestType.SINGLE) {
            return null;
         } else {
            Direction facing = (Direction)st.getValue(ChestBlock.FACING);
            Direction offsetDir = ChestBlock.getConnectedDirection(st);
            if (offsetDir == null) {
               return null;
            } else {
               BlockPos otherPos = pos.relative(offsetDir);
               BlockState otherSt = level.getBlockState(otherPos);
               return otherSt.getBlock() == chest ? otherPos : null;
            }
         }
      } else {
         return null;
      }
   }

   private static void nudgePlayerFromCenter(Player player, BlockPos chestPos) {
      double cx = (double)chestPos.getX() + 0.5;
      double cy = (double)chestPos.getY() + 0.5;
      double cz = (double)chestPos.getZ() + 0.5;
      double dx = player.getX() - cx;
      double dz = player.getZ() - cz;
      double len = Math.sqrt(dx * dx + dz * dz);
      double pushRadius = 2.2;
      if (len < 0.001) {
         dx = 1.0;
         dz = 0.0;
         len = 1.0;
      }

      double nx = dx / len;
      double nz = dz / len;
      double tx = cx + nx * (pushRadius + 0.2);
      double tz = cz + nz * (pushRadius + 0.2);
      double ty = Math.max(player.getY(), (double)chestPos.getY() + 0.1);
      player.teleportTo(tx, ty, tz);
   }

   private static void spawnHarvester(Level level, BlockPos chestPos) {
      EntityType<?> type = (EntityType<?>)ThedullingModEntities.HARVESTER.get();
      if (type != null) {
         double x = (double)chestPos.getX() + 0.5;
         double y = (double)chestPos.getY();
         double z = (double)chestPos.getZ() + 0.5;

         for (int up = 0; up <= 6; up++) {
            double ty = y + (double)up;
            AABB box = new AABB(x - 1.5, ty, z - 1.5, x + 1.5, ty + 3.0, z + 1.5);
            if (level.noCollision(box)) {
               Entity e = type.create(level);
               if (e instanceof HarvesterEntity harvester) {
                  harvester.moveTo(x, ty, z, 0.0F, 0.0F);
                  harvester.setPersistenceRequired();
                  level.addFreshEntity(harvester);
               } else if (e != null) {
                  e.moveTo(x, ty, z, 0.0F, 0.0F);
                  level.addFreshEntity(e);
               }

               return;
            }
         }

         Entity e = type.create(level);
         if (e != null) {
            e.moveTo(x, y, z, 0.0F, 0.0F);
            level.addFreshEntity(e);
         }
      }
   }
}
