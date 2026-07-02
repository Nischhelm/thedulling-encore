package net.mcreator.thedulling.patience;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.mcreator.thedulling.base.BaseLocator;
import net.mcreator.thedulling.entity.WarpmindEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class PatienceManager {
   public static final int INCREASE_PER_5S = 1;
   public static final int REDUCE_PER_DULL_KILL = 12;
   public static final int REDUCE_PER_DULLBLOCK = 3;
   public static final int TIER1 = 100;
   public static final int TIER2 = 250;
   public static final int TIER3 = 500;
   public static final int TIER4 = 800;
   public static final int TIER5 = 1200;
   public static final int TIER6 = 1800;
   private static final long BASE_SPAWN_COOLDOWN = 300L;
   private static final long GLOBAL_SPAWN_COOLDOWN = 600L;
   private static final long RETELEPORT_COOLDOWN = 6000L;
   private static final String NBT_LAST_BASE_X = "thedulling_patience_last_base_x";
   private static final String NBT_LAST_BASE_Y = "thedulling_patience_last_base_y";
   private static final String NBT_LAST_BASE_Z = "thedulling_patience_last_base_z";
   private static final String NBT_LAST_RETGT = "thedulling_patience_last_retarget_time";
   public static final TagKey<EntityType<?>> DULL_ENTITIES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "dull"));
   public static final TagKey<Block> DULLBLOCK_TAG = BlockTags.create(ResourceLocation.fromNamespaceAndPath("thedulling", "dullblock"));

   private PatienceManager() {
   }

   public static void tick5s(ServerLevel level, ServerPlayer player) {
      PatienceSavedData data = PatienceSavedData.get(level);
      PatienceSavedData.Entry e = data.byPlayer.computeIfAbsent(player.getUUID(), k -> new PatienceSavedData.Entry());
      long now = level.getGameTime();
      boolean changed = false;
      boolean anyStain = PatienceManager.StainTracker.anyStain(level);
      if (anyStain) {
         int oldP = e.patience;
         e.patience = Math.min(e.patience + 1, 2000000000);
         if (e.patience < 0) {
            e.patience = 0;
         }

         if (e.patience != oldP) {
            changed = true;
         }

         int oldTier = e.tier;
         int newTier = computeTier(e.patience);
         if (newTier != oldTier) {
            e.tier = newTier;
            changed = true;
            onTierChange(level, player, oldTier, newTier, e);
         }

         if (e.tier >= 1 && BaseLocator.getBaseCenter(level, player.getUUID()) != null && trySpawnNearBase(level, player, e, now)) {
            changed = true;
         }

         if (e.tier >= 5 && tryTier5GlobalHarass(level, player, e, now)) {
            changed = true;
         }

         if (e.tier >= 6) {
            if (tryGlobalHarass(level, player, e, now)) {
               changed = true;
            }

            if (tryRetargetAssaultIfBaseMoved(level, player, e, now)) {
               changed = true;
            }
         }

         e.lastTick = now;
         if (changed) {
            data.setDirty();
         }
      } else {
         if (e.patience != 0 || e.tier != 0) {
            e.patience = 0;
            int oldTierx = e.tier;
            e.tier = 0;
            e.lastBaseSpawn = now;
            e.lastGlobalSpawn = now;
            changed = true;
         }

         e.lastTick = now;
         if (changed) {
            data.setDirty();
         }
      }
   }

   public static void onPlayerKill(ServerLevel level, ServerPlayer killer, LivingEntity victim) {
      if (victim.getType().is(DULL_ENTITIES)) {
         PatienceSavedData data = PatienceSavedData.get(level);
         PatienceSavedData.Entry e = data.byPlayer.computeIfAbsent(killer.getUUID(), k -> new PatienceSavedData.Entry());
         int old = e.patience;
         e.patience = Math.max(0, e.patience - 12);
         if (e.patience != old) {
            data.setDirty();
         }
      }
   }

   public static void onBreakDullBlock(ServerLevel level, ServerPlayer player, BlockState broken) {
      if (broken.is(DULLBLOCK_TAG)) {
         PatienceSavedData data = PatienceSavedData.get(level);
         PatienceSavedData.Entry e = data.byPlayer.computeIfAbsent(player.getUUID(), k -> new PatienceSavedData.Entry());
         int old = e.patience;
         e.patience = Math.max(0, e.patience - 3);
         if (e.patience != old) {
            data.setDirty();
         }
      }
   }

   private static int computeTier(int p) {
      if (p >= 1800) {
         return 6;
      } else if (p >= 1200) {
         return 5;
      } else if (p >= 800) {
         return 4;
      } else if (p >= 500) {
         return 3;
      } else if (p >= 250) {
         return 2;
      } else {
         return p >= 100 ? 1 : 0;
      }
   }

   private static void onTierChange(ServerLevel level, ServerPlayer player, int oldTier, int newTier, PatienceSavedData.Entry e) {
      if (newTier == 5) {
         broadcast(player, "The dulling has come for you.", ChatFormatting.DARK_RED);
         triggerTier5Assault(level, player);
      }
   }

   private static void broadcast(Player who, String msg, ChatFormatting color) {
      who.level().players().forEach(p -> p.sendSystemMessage(Component.literal(msg).withStyle(color)));
   }

   private static boolean trySpawnNearBase(ServerLevel level, ServerPlayer player, PatienceSavedData.Entry e, long now) {
      if (!PatienceManager.StainTracker.anyStain(level)) {
         return false;
      } else {
         BlockPos base = BaseLocator.getBaseCenter(level, player.getUUID());
         if (base == null) {
            return false;
         } else if (!player.blockPosition().closerThan(base, 32.0)) {
            return false;
         } else if (now - e.lastBaseSpawn < 300L) {
            return false;
         } else {
            RandomSource rng = level.getRandom();

            List<Supplier<EntityType<?>>> table = switch (e.tier) {
               case 1 -> List.of(ThedullingModEntities.SHAMBLER::get, ThedullingModEntities.APOSTLE::get);
               case 2 -> List.of(ThedullingModEntities.SHAMBLER::get, ThedullingModEntities.APOSTLE::get, ThedullingModEntities.DRILLER::get);
               case 3 -> List.of(
               ThedullingModEntities.SHAMBLER::get,
               ThedullingModEntities.APOSTLE::get,
               ThedullingModEntities.DRILLER::get,
               ThedullingModEntities.COLLECTOR::get,
               ThedullingModEntities.SNATCHER::get
            );
               case 4, 5, 6 -> List.of(ThedullingModEntities.COLLECTOR::get, ThedullingModEntities.SNATCHER::get, ThedullingModEntities.DRILLER::get);
               default -> List.of();
            };
            if (table.isEmpty()) {
               return false;
            } else {
               EntityType<?> type;
               if (e.tier == 3 && rng.nextFloat() < 0.2F) {
                  type = rng.nextBoolean() ? (EntityType)ThedullingModEntities.COLLECTOR.get() : (EntityType)ThedullingModEntities.INQUISITOR.get();
               } else {
                  int bound = Math.min(table.size(), e.tier == 3 ? 3 : table.size());
                  type = table.get(rng.nextInt(bound)).get();
               }

               BlockPos spot = findGroundSpot(level, base, 10, 22, 3, 12);
               if (spot != null) {
                  Entity e1 = type.create(level);
                  if (e1 != null) {
                     e1.moveTo((double)spot.getX() + 0.5, (double)spot.getY(), (double)spot.getZ() + 0.5, rng.nextFloat() * 360.0F, 0.0F);
                     level.addFreshEntity(e1);
                     e.lastBaseSpawn = now;
                     return true;
                  }
               }

               return false;
            }
         }
      }
   }

   private static boolean tryTier5GlobalHarass(ServerLevel level, ServerPlayer player, PatienceSavedData.Entry e, long now) {
      if (e.tier < 5) {
         return false;
      } else if (!PatienceManager.StainTracker.anyStain(level)) {
         return false;
      } else if (now - e.lastGlobalSpawn < 600L) {
         return false;
      } else {
         RandomSource rng = level.getRandom();
         EntityType<?> type = rng.nextBoolean() ? (EntityType)ThedullingModEntities.SHAMBLER.get() : (EntityType)ThedullingModEntities.APOSTLE.get();
         BlockPos around = player.blockPosition();
         BlockPos spot = findGroundSpot(level, around, 8, 16, 3, 12);
         if (spot != null) {
            Entity mob = type.create(level);
            if (mob != null) {
               mob.moveTo((double)spot.getX() + 0.5, (double)spot.getY(), (double)spot.getZ() + 0.5, rng.nextFloat() * 360.0F, 0.0F);
               level.addFreshEntity(mob);
               e.lastGlobalSpawn = now;
               return true;
            }
         }

         return false;
      }
   }

   private static boolean tryGlobalHarass(ServerLevel level, ServerPlayer player, PatienceSavedData.Entry e, long now) {
      if (e.tier < 6) {
         return false;
      } else if (!PatienceManager.StainTracker.anyStain(level)) {
         return false;
      } else if (now - e.lastGlobalSpawn < 600L) {
         return false;
      } else {
         RandomSource rng = level.getRandom();
         EntityType<?> type = rng.nextBoolean() ? (EntityType)ThedullingModEntities.INQUISITOR.get() : (EntityType)ThedullingModEntities.COLLECTOR.get();
         BlockPos around = player.blockPosition();
         BlockPos spot = findGroundSpot(level, around, 8, 16, 3, 12);
         if (spot != null) {
            Entity mob = type.create(level);
            if (mob != null) {
               mob.moveTo((double)spot.getX() + 0.5, (double)spot.getY(), (double)spot.getZ() + 0.5, rng.nextFloat() * 360.0F, 0.0F);
               level.addFreshEntity(mob);
               e.lastGlobalSpawn = now;
               return true;
            }
         }

         return false;
      }
   }

   private static boolean tryRetargetAssaultIfBaseMoved(ServerLevel level, ServerPlayer player, PatienceSavedData.Entry e, long now) {
      if (!PatienceManager.StainTracker.anyStain(level)) {
         return false;
      } else {
         BlockPos base = BaseLocator.getBaseCenter(level, player.getUUID());
         if (base == null) {
            return false;
         } else {
            CompoundTag tag = player.getPersistentData();
            int lastX = tag.getInt("thedulling_patience_last_base_x");
            int lastY = tag.getInt("thedulling_patience_last_base_y");
            int lastZ = tag.getInt("thedulling_patience_last_base_z");
            long lastRetarget = tag.getLong("thedulling_patience_last_retarget_time");
            boolean baseChanged = base.getX() != lastX || base.getY() != lastY || base.getZ() != lastZ;
            boolean cooldownOk = now - lastRetarget >= 6000L;
            if (baseChanged && cooldownOk) {
               triggerTier5Assault(level, player);
               tag.putInt("thedulling_patience_last_base_x", base.getX());
               tag.putInt("thedulling_patience_last_base_y", base.getY());
               tag.putInt("thedulling_patience_last_base_z", base.getZ());
               tag.putLong("thedulling_patience_last_retarget_time", now);
               return true;
            } else if (!tag.contains("thedulling_patience_last_base_x")) {
               tag.putInt("thedulling_patience_last_base_x", base.getX());
               tag.putInt("thedulling_patience_last_base_y", base.getY());
               tag.putInt("thedulling_patience_last_base_z", base.getZ());
               tag.putLong("thedulling_patience_last_retarget_time", now);
               return true;
            } else {
               return false;
            }
         }
      }
   }

   private static void triggerTier5Assault(ServerLevel level, ServerPlayer player) {
      if (PatienceManager.StainTracker.anyStain(level)) {
         BlockPos base = BaseLocator.getBaseCenter(level, player.getUUID());
         if (base != null) {
            LivingEntity stain = PatienceManager.StainTracker.anyStainEntity(level);
            if (stain != null) {
               BlockPos spot = findClearColumn(level, base, 16, 3, 5);
               if (spot == null) {
                  spot = base.above(24);
               }

               stain.teleportTo((double)spot.getX() + 0.5, (double)spot.getY(), (double)spot.getZ() + 0.5);
               List<? extends WarpmindEntity> warps = level.getEntities((EntityTypeTest)ThedullingModEntities.WARPMIND.get(), EntitySelector.ENTITY_STILL_ALIVE);
               if (!warps.isEmpty()) {
                  Entity w = (Entity)warps.get(0);
                  w.teleportTo(stain.getX(), stain.getY() + 10.0, stain.getZ());
               }
            }
         }
      }
   }

   private static BlockPos findGroundSpot(ServerLevel level, BlockPos center, int rmin, int rmax, int yClear, int tries) {
      RandomSource rng = level.getRandom();

      for (int i = 0; i < tries; i++) {
         double ang = rng.nextDouble() * Math.PI * 2.0;
         double dist = Mth.nextDouble(rng, (double)rmin, (double)rmax);
         int x = Mth.floor((double)center.getX() + Math.cos(ang) * dist);
         int z = Mth.floor((double)center.getZ() + Math.sin(ang) * dist);
         int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
         BlockPos p = new BlockPos(x, y, z);
         if (!isLiquid(p, level) && !isLiquid(p.below(), level) && hasHeadroom(level, p, yClear)) {
            return p;
         }
      }

      return null;
   }

   private static BlockPos findClearColumn(ServerLevel level, BlockPos center, int radius, int width, int height) {
      RandomSource rng = level.getRandom();

      for (int i = 0; i < 36; i++) {
         double ang = rng.nextDouble() * Math.PI * 2.0;
         double dist = rng.nextDouble() * (double)radius;
         int x = Mth.floor((double)center.getX() + Math.cos(ang) * dist);
         int z = Mth.floor((double)center.getZ() + Math.sin(ang) * dist);
         int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, x, z);
         BlockPos base = new BlockPos(x, y, z);
         if (!isLiquid(base, level) && !isLiquid(base.below(), level) && hasBoxClearance(level, base, width, height)) {
            return base;
         }
      }

      return null;
   }

   private static boolean hasHeadroom(ServerLevel level, BlockPos pos, int height) {
      for (int dy = 0; dy < height; dy++) {
         BlockPos p = pos.above(dy);
         if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
            return false;
         }

         if (!level.getBlockState(p).getFluidState().isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private static boolean hasBoxClearance(ServerLevel level, BlockPos pos, int halfWidth, int height) {
      for (int dx = -halfWidth; dx <= halfWidth; dx++) {
         for (int dz = -halfWidth; dz <= halfWidth; dz++) {
            for (int dy = 0; dy < height; dy++) {
               BlockPos p = pos.offset(dx, dy, dz);
               if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                  return false;
               }

               if (!level.getBlockState(p).getFluidState().isEmpty()) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean isLiquid(BlockPos pos, ServerLevel level) {
      return !level.getBlockState(pos).getFluidState().isEmpty();
   }

   @EventBusSubscriber(
      bus = Bus.FORGE,
      modid = "thedulling"
   )
   public static final class StainTracker {
      private static final Map<ResourceKey<Level>, Set<UUID>> STAINS_BY_DIM = new ConcurrentHashMap<>();

      private StainTracker() {
      }

      private static Set<UUID> setFor(ServerLevel lvl) {
         return STAINS_BY_DIM.computeIfAbsent(lvl.dimension(), k -> ConcurrentHashMap.newKeySet());
      }

      public static boolean anyStain(ServerLevel lvl) {
         return !setFor(lvl).isEmpty();
      }

      public static LivingEntity anyStainEntity(ServerLevel lvl) {
         for (UUID id : setFor(lvl)) {
            Entity e = lvl.getEntity(id);
            if (e instanceof LivingEntity le && e.getType() == ThedullingModEntities.STAIN.get() && e.isAlive()) {
               return le;
            }
         }

         return null;
      }

      @SubscribeEvent
      public static void onJoin(EntityJoinLevelEvent e) {
         if (!e.getLevel().isClientSide()) {
            if (e.getLevel() instanceof ServerLevel s) {
               if (e.getEntity().getType() == ThedullingModEntities.STAIN.get()) {
                  setFor(s).add(e.getEntity().getUUID());
               }
            }
         }
      }

      @SubscribeEvent
      public static void onLeave(EntityLeaveLevelEvent e) {
         if (!e.getLevel().isClientSide()) {
            if (e.getLevel() instanceof ServerLevel s) {
               if (e.getEntity().getType() == ThedullingModEntities.STAIN.get()) {
                  setFor(s).remove(e.getEntity().getUUID());
               }
            }
         }
      }
   }
}
