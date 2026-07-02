package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.Comparator;
import net.mcreator.thedulling.ColdSyncS2CPacket;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling"
)
public class LostInterfoldColdHandler {
   private static final ResourceLocation LOST_INTERFOLD_DIM = ResourceLocation.fromNamespaceAndPath("thedulling", "lost_interfold");
   private static final TagKey<Block> WARM_BLOCKS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("thedulling", "warmblock"));
   private static final TagKey<EntityType<?>> WARM_CREATURES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "warmcreature"));
   private static final int MAX_COLD = 20;
   private static final int WARM_CHECK_MOVING_TICKS = 10;
   private static final int WARM_CHECK_STILL_TICKS = 40;
   private static final int WARM_CHECK_FORCE_TICKS = 40;
   private static final String NBT_WARM_X = "thedulling_warm_last_x";
   private static final String NBT_WARM_Y = "thedulling_warm_last_y";
   private static final String NBT_WARM_Z = "thedulling_warm_last_z";
   private static final String NBT_WARM_FORCE_NEXT = "thedulling_warm_force_next";
   private static final String NBT_COLD = "thedulling_cold";
   private static final String NBT_NEXT = "thedulling_cold_next_tick";
   private static final String NBT_WARM = "thedulling_is_warm_cached";
   private static final String NBT_WARM_NEXT = "thedulling_warm_check_next";
   private static final String NBT_LAST_SYNC = "thedulling_cold_last_sync";
   private static final String NBT_LAST_WARM = "thedulling_last_warm_state";
   private static final String NBT_FORCED_FREEZE = "thedulling_cold_forced_freeze";
   private static final BlockPos[] WARM_OFFSETS = makeOffsets(4);

   private static BlockPos[] makeOffsets(int r) {
      ArrayList<BlockPos> list = new ArrayList<>();
      int r2 = r * r;

      for (int dy = -r; dy <= r; dy++) {
         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               int d2 = dx * dx + dy * dy + dz * dz;
               if (d2 <= r2) {
                  list.add(new BlockPos(dx, dy, dz));
               }
            }
         }
      }

      list.sort(Comparator.comparingInt(p -> p.getX() * p.getX() + p.getY() * p.getY() + p.getZ() * p.getZ()));
      return list.toArray(new BlockPos[0]);
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.player instanceof ServerPlayer sp) {
            if (!sp.isCreative() && !sp.isSpectator()) {
               Level level = sp.level();
               CompoundTag data = sp.getPersistentData();
               long now = level.getGameTime();
               if (!data.contains("thedulling_cold")) {
                  data.putInt("thedulling_cold", 20);
               }

               if (!isColdMechanicAllowed(sp)) {
                  forceFullAndClear(sp);
               } else {
                  boolean isWarm = getOrComputeWarm(level, sp, data, now);
                  int cold = Mth.clamp(data.getInt("thedulling_cold"), 0, 20);
                  boolean lastWarm = data.getBoolean("thedulling_last_warm_state");
                  if (lastWarm != isWarm) {
                     data.putBoolean("thedulling_last_warm_state", isWarm);
                     data.putLong("thedulling_cold_next_tick", now + (long)(isWarm ? randWarmRegenTicks(sp.getRandom()) : randColdDrainTicks(sp)));
                  }

                  long next = data.getLong("thedulling_cold_next_tick");
                  if (next <= 0L) {
                     data.putLong("thedulling_cold_next_tick", now + (long)(isWarm ? randWarmRegenTicks(sp.getRandom()) : randColdDrainTicks(sp)));
                     next = data.getLong("thedulling_cold_next_tick");
                  }

                  boolean changed = false;
                  if (now >= next) {
                     if (isWarm) {
                        if (cold < 20) {
                           cold++;
                           changed = true;
                        }

                        data.putLong("thedulling_cold_next_tick", now + (long)randWarmRegenTicks(sp.getRandom()));
                     } else {
                        if (cold > 0) {
                           cold--;
                           changed = true;
                        }

                        data.putLong("thedulling_cold_next_tick", now + (long)randColdDrainTicks(sp));
                     }
                  }

                  if (cold <= 0) {
                     sp.setTicksFrozen(sp.getTicksRequiredToFreeze());
                     data.putBoolean("thedulling_cold_forced_freeze", true);
                  } else if (data.getBoolean("thedulling_cold_forced_freeze")) {
                     data.putBoolean("thedulling_cold_forced_freeze", false);
                     if (sp.getTicksFrozen() > 0) {
                        sp.setTicksFrozen(0);
                     }
                  }

                  if (changed) {
                     data.putInt("thedulling_cold", cold);
                  }

                  syncIfNeeded(sp, data, cold);
               }
            } else {
               forceFullAndClear(sp);
            }
         }
      }
   }

   public static boolean tryConsumeCold(ServerPlayer sp, int baseAmount) {
      if (baseAmount <= 0) {
         return false;
      } else if (!isColdMechanicAllowed(sp)) {
         return false;
      } else if (!sp.isCreative() && !sp.isSpectator()) {
         CompoundTag data = sp.getPersistentData();
         if (!data.contains("thedulling_cold")) {
            data.putInt("thedulling_cold", 20);
         }

         int cold = Mth.clamp(data.getInt("thedulling_cold"), 0, 20);
         int finalDrain = applyWarmthToFrostDrain(sp, baseAmount);
         if (finalDrain <= 0) {
            return false;
         } else if (cold < finalDrain) {
            return false;
         } else {
            int newCold = Mth.clamp(cold - finalDrain, 0, 20);
            if (newCold == cold) {
               return false;
            } else {
               data.putInt("thedulling_cold", newCold);
               data.putLong("thedulling_cold_next_tick", sp.level().getGameTime() + (long)randColdDrainTicks(sp));
               if (newCold <= 0) {
                  sp.setTicksFrozen(sp.getTicksRequiredToFreeze());
                  data.putBoolean("thedulling_cold_forced_freeze", true);
               }

               syncIfNeeded(sp, data, newCold);
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static void forceFullAndClear(ServerPlayer sp) {
      CompoundTag data = sp.getPersistentData();
      if (data.getInt("thedulling_cold") != 20) {
         data.putInt("thedulling_cold", 20);
      }

      if (data.getBoolean("thedulling_cold_forced_freeze")) {
         data.putBoolean("thedulling_cold_forced_freeze", false);
         if (sp.getTicksFrozen() > 0) {
            sp.setTicksFrozen(0);
         }
      }

      data.putLong("thedulling_cold_next_tick", 0L);
      data.putLong("thedulling_warm_check_next", 0L);
      data.putLong("thedulling_warm_force_next", 0L);
      syncIfNeeded(sp, data, 20);
   }

   private static boolean isColdMechanicAllowed(ServerPlayer sp) {
      Level level = sp.level();
      ResourceLocation dim = level.dimension().location();
      if (dim.equals(LOST_INTERFOLD_DIM)) {
         return true;
      } else {
         return dim.equals(Level.OVERWORLD.location()) && level instanceof ServerLevel sl ? DullingWorldData.get(sl).isEclipseModeActive() : false;
      }
   }

   private static void syncIfNeeded(ServerPlayer sp, CompoundTag data, int cold) {
      int last = data.contains("thedulling_cold_last_sync") ? data.getInt("thedulling_cold_last_sync") : -1;
      if (last != cold) {
         data.putInt("thedulling_cold_last_sync", cold);
         if (DullingNetwork.CHANNEL != null) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new ColdSyncS2CPacket(cold));
         }
      }
   }

   private static boolean getOrComputeWarm(Level level, ServerPlayer sp, CompoundTag data, long now) {
      long nextWarmCheck = data.getLong("thedulling_warm_check_next");
      long forceNext = data.getLong("thedulling_warm_force_next");
      BlockPos pos = sp.blockPosition();
      int lx = data.getInt("thedulling_warm_last_x");
      int ly = data.getInt("thedulling_warm_last_y");
      int lz = data.getInt("thedulling_warm_last_z");
      boolean movedBlock = pos.getX() != lx || pos.getY() != ly || pos.getZ() != lz;
      boolean forced = now >= forceNext;
      if (!movedBlock && !forced && now < nextWarmCheck) {
         return data.getBoolean("thedulling_is_warm_cached");
      } else if (!movedBlock && !forced && now >= nextWarmCheck) {
         data.putLong("thedulling_warm_check_next", now + 40L);
         return data.getBoolean("thedulling_is_warm_cached");
      } else {
         data.putInt("thedulling_warm_last_x", pos.getX());
         data.putInt("thedulling_warm_last_y", pos.getY());
         data.putInt("thedulling_warm_last_z", pos.getZ());
         boolean warm = isNearWarmCreature(level, sp) || isNearWarmBlock(level, pos);
         data.putBoolean("thedulling_is_warm_cached", warm);
         data.putLong("thedulling_warm_check_next", now + (long)(movedBlock ? 10 : 40));
         data.putLong("thedulling_warm_force_next", now + 40L);
         return warm;
      }
   }

   private static boolean isWarmSource(BlockState state) {
      if (state.is(WARM_BLOCKS)) {
         return true;
      } else {
         Block b = state.getBlock();
         return b != Blocks.FURNACE && b != Blocks.SMOKER && b != Blocks.BLAST_FURNACE && b != Blocks.CAMPFIRE
            ? false
            : state.hasProperty(BlockStateProperties.LIT) && (Boolean)state.getValue(BlockStateProperties.LIT);
      }
   }

   private static boolean isNearWarmBlock(Level level, BlockPos center) {
      MutableBlockPos mp = new MutableBlockPos();

      for (BlockPos off : WARM_OFFSETS) {
         mp.set(center.getX() + off.getX(), center.getY() + off.getY(), center.getZ() + off.getZ());
         BlockState state = level.getBlockState(mp);
         if (isWarmSource(state)) {
            return true;
         }
      }

      return false;
   }

   private static boolean isNearWarmCreature(Level level, ServerPlayer sp) {
      AABB box = sp.getBoundingBox().inflate(5.0);
      return !level.getEntities(sp, box, e -> e.isAlive() && e.getType().is(WARM_CREATURES)).isEmpty();
   }

   private static int randWarmRegenTicks(RandomSource rand) {
      return 4 + rand.nextInt(13);
   }

   private static int randColdDrainTicks(ServerPlayer sp) {
      RandomSource rand = sp.getRandom();
      int base = 30 + rand.nextInt(21);
      double warmth = sp.getAttributeValue((Attribute)ThedullingModAttributes.WARMTH.get());
      double factor = 1.0 + warmth * 0.12;
      int interval = (int)Math.round((double)base * factor);
      return Mth.clamp(interval, 30, 200);
   }

   public static void drainCold(ServerPlayer sp, int baseAmount) {
      if (isColdMechanicAllowed(sp)) {
         if (!sp.isCreative() && !sp.isSpectator()) {
            CompoundTag data = sp.getPersistentData();
            int cold = Mth.clamp(data.getInt("thedulling_cold"), 0, 20);
            int finalDrain = applyWarmthToFrostDrain(sp, baseAmount);
            if (finalDrain > 0) {
               int newCold = Mth.clamp(cold - finalDrain, 0, 20);
               if (newCold != cold) {
                  data.putInt("thedulling_cold", newCold);
                  data.putLong("thedulling_cold_next_tick", sp.level().getGameTime() + (long)randColdDrainTicks(sp));
                  syncIfNeeded(sp, data, newCold);
               }
            }
         }
      }
   }

   public static void restoreCold(ServerPlayer sp, int amount) {
      if (amount > 0) {
         if (isColdMechanicAllowed(sp)) {
            if (!sp.isCreative() && !sp.isSpectator()) {
               CompoundTag data = sp.getPersistentData();
               if (!data.contains("thedulling_cold")) {
                  data.putInt("thedulling_cold", 20);
               }

               int cold = Mth.clamp(data.getInt("thedulling_cold"), 0, 20);
               int newCold = Mth.clamp(cold + amount, 0, 20);
               if (newCold != cold) {
                  data.putInt("thedulling_cold", newCold);
                  data.putLong("thedulling_cold_next_tick", 0L);
                  if (newCold > 0 && data.getBoolean("thedulling_cold_forced_freeze")) {
                     data.putBoolean("thedulling_cold_forced_freeze", false);
                     if (sp.getTicksFrozen() > 0) {
                        sp.setTicksFrozen(0);
                     }
                  }

                  syncIfNeeded(sp, data, newCold);
               }
            }
         }
      }
   }

   private static int applyWarmthToFrostDrain(ServerPlayer sp, int baseDrain) {
      if (baseDrain <= 0) {
         return 0;
      } else {
         double warmth = sp.getAttributeValue((Attribute)ThedullingModAttributes.WARMTH.get());
         double factor = 1.0 / (1.0 + warmth * 0.35);
         int reduced = (int)Math.ceil((double)baseDrain * factor);
         return Math.max(1, reduced);
      }
   }
}
