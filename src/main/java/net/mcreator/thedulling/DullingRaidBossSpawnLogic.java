package net.mcreator.thedulling;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.network.PacketDistributor;

public final class DullingRaidBossSpawnLogic {
   private static final int TIER5_BOSS_COOLDOWN_TICKS = 72000;
   private static long nextTier5BossAllowedGameTime = 0L;
   private static final int STAIN_BOSS_COOLDOWN_TICKS = 108000;
   private static long nextStainBossAllowedGameTime = 0L;
   private static final int RAID_BOSS_POINT_COST = 500;
   private static final int BOSS_CLEAR_RADIUS = 9;
   private static final int BOSS_BEAM_DURATION_TICKS = 1800;
   private static final float[] BEAM_GREEN = new float[]{0.0F, 1.0F, 0.0F};
   private static final float[] BEAM_BLUE = new float[]{0.15F, 0.75F, 1.0F};
   private static final float[] BEAM_YELLOW = new float[]{1.0F, 1.0F, 0.0F};

   private DullingRaidBossSpawnLogic() {
   }

   public static void addTier5BossCandidates(ServerLevel level, List<EntityType<? extends Mob>> types, List<Integer> weights, boolean eclipseModeActive) {
      if (canAffordRaidBossSpawn(level)) {
         boolean tier5CooldownReady = level.getGameTime() >= nextTier5BossAllowedGameTime;
         boolean stainCooldownReady = level.getGameTime() >= nextStainBossAllowedGameTime;
         EntityType<? extends Mob> dullwyrm = (EntityType<? extends Mob>)ThedullingModEntities.DULLWYRM_HEAD.get();
         EntityType<? extends Mob> terraformer = (EntityType<? extends Mob>)ThedullingModEntities.TERRAFORMER.get();
         EntityType<? extends Mob> colossus = (EntityType<? extends Mob>)ThedullingModEntities.COLOSSUS.get();
         EntityType<? extends Mob> stain = (EntityType<? extends Mob>)ThedullingModEntities.STAIN.get();
         if (tier5CooldownReady) {
            if (!existsEntityOfType(level, dullwyrm)) {
               types.add(dullwyrm);
               weights.add(1);
            }

            if (!existsEntityOfType(level, terraformer)) {
               types.add(terraformer);
               weights.add(1);
            }

            if (!existsEntityOfType(level, colossus)) {
               types.add(colossus);
               weights.add(1);
            }
         }

         if (stainCooldownReady && !existsEntityOfType(level, stain)) {
            types.add(stain);
            weights.add(1);
         }

         if (eclipseModeActive) {
            EntityType<? extends Mob> umbraphile = (EntityType<? extends Mob>)ThedullingModEntities.UMBRAPHILE.get();
            if (!existsEntityOfType(level, umbraphile)) {
               types.add(umbraphile);
               weights.add(1);
            }
         }
      }
   }

   public static boolean isRaidBossType(EntityType<?> type) {
      return isTier5Boss(type) || isStain(type) || isUmbraphile(type);
   }

   public static boolean canAffordRaidBossSpawn(ServerLevel level) {
      if (level == null) {
         return false;
      } else if (!DullingWorldData.usesChunkSystem(level)) {
         return false;
      } else {
         DullingWorldData worldData = DullingWorldData.get(level);
         DullingPointsData pointsData = DullingPointsData.get(level);
         int currentTier = worldData.getInfectionTier(level);
         int currentPoints = pointsData.getPoints(level);
         int requiredForCurrentTier = DullingWorldData.getPointRequirementForTier(currentTier);
         return currentPoints >= 500 && currentPoints - 500 >= requiredForCurrentTier;
      }
   }

   public static boolean chargeRaidBossSpawnCost(ServerLevel level, EntityType<?> spawnedType) {
      if (!isRaidBossType(spawnedType)) {
         return true;
      } else if (!canAffordRaidBossSpawn(level)) {
         return false;
      } else {
         DullingPointsData.get(level).removePoints(level, 500);
         DullingWorldData.get(level).getInfectionTier(level);
         return true;
      }
   }

   public static void applyRaidBossSpawnRefinements(ServerLevel level, EntityType<? extends Mob> spawnedType, Mob spawnedEntity) {
      if (isTier5Boss(spawnedType) || isStain(spawnedType) || isUmbraphile(spawnedType)) {
         clearSphereToAir(level, spawnedEntity.blockPosition(), 9);
         float[] color = isUmbraphile(spawnedType) ? BEAM_BLUE : (isStain(spawnedType) ? BEAM_YELLOW : BEAM_GREEN);
         sendBossBeam(level, spawnedEntity.blockPosition(), color[0], color[1], color[2], 1800);
         if (isTier5Boss(spawnedType)) {
            nextTier5BossAllowedGameTime = level.getGameTime() + 72000L;
         } else if (isStain(spawnedType)) {
            nextStainBossAllowedGameTime = level.getGameTime() + 108000L;
         }
      }
   }

   public static void maybeBroadcastRaidBossSpawn(ServerLevel level, int tier, EntityType<? extends Mob> spawnedType, Mob spawnedEntity) {
      if (tier >= 5) {
         if (isTier5Boss(spawnedType)) {
            broadcastBossSpawn(level, spawnedEntity);
         } else if (isStain(spawnedType)) {
            broadcastStainSpawn(level, spawnedEntity);
         } else if (isUmbraphile(spawnedType)) {
            broadcastUmbraphileSpawn(level, spawnedEntity);
         }
      }
   }

   public static boolean isTier5Boss(EntityType<?> type) {
      return type == ThedullingModEntities.DULLWYRM_HEAD.get()
         || type == ThedullingModEntities.TERRAFORMER.get()
         || type == ThedullingModEntities.COLOSSUS.get();
   }

   public static boolean isStain(EntityType<?> type) {
      return type == ThedullingModEntities.STAIN.get();
   }

   public static boolean isUmbraphile(EntityType<?> type) {
      return type == ThedullingModEntities.UMBRAPHILE.get();
   }

   private static boolean existsEntityOfType(ServerLevel level, EntityType<?> type) {
      return !level.getEntities(type, e -> true).isEmpty();
   }

   private static void broadcastStainSpawn(ServerLevel level, Mob stain) {
      int x = Mth.floor(stain.getX());
      int y = Mth.floor(stain.getY());
      int z = Mth.floor(stain.getZ());
      String msg = "Your world has been Stained, the beast resides at ["
         + x
         + ", "
         + y
         + ", "
         + z
         + "]. This cannot be undone without a power that lies in the Heart of the Dulling.";
      MutableComponent text = Component.literal(msg).withStyle(ChatFormatting.GOLD);

      for (ServerPlayer player : level.players()) {
         player.sendSystemMessage(text);
      }
   }

   private static void broadcastBossSpawn(ServerLevel level, Mob boss) {
      String name = boss.getDisplayName().getString();
      int x = Mth.floor(boss.getX());
      int y = Mth.floor(boss.getY());
      int z = Mth.floor(boss.getZ());
      String msg = "A " + name + " has manifested at [" + x + ", " + y + ", " + z + "]. It will take everything from you; act now or perish.";
      MutableComponent text = Component.literal(msg).withStyle(ChatFormatting.RED);

      for (ServerPlayer player : level.players()) {
         player.sendSystemMessage(text);
      }
   }

   private static void broadcastUmbraphileSpawn(ServerLevel level, Mob boss) {
      int x = Mth.floor(boss.getX());
      int y = Mth.floor(boss.getY());
      int z = Mth.floor(boss.getZ());
      String msg = "An Umbraphile has risen at ["
         + x
         + ", "
         + y
         + ", "
         + z
         + "], it feeds on the dying sun. Strike it down, or your world may be lost to this damning cold forever.";
      MutableComponent text = Component.literal(msg).withStyle(ChatFormatting.AQUA);

      for (ServerPlayer player : level.players()) {
         player.sendSystemMessage(text);
      }
   }

   private static void clearSphereToAir(ServerLevel level, BlockPos center, int radius) {
      int r2 = radius * radius;

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dy = -radius; dy <= radius; dy++) {
            for (int dz = -radius; dz <= radius; dz++) {
               if (dx * dx + dy * dy + dz * dz <= r2) {
                  BlockPos pos = center.offset(dx, dy, dz);
                  if (level.isLoaded(pos)) {
                     BlockState oldState = level.getBlockState(pos);
                     if (!oldState.isAir() && oldState.getDestroySpeed(level, pos) != -1.0F) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                     }
                  }
               }
            }
         }
      }
   }

   private static void sendBossBeam(ServerLevel level, BlockPos pos, float r, float g, float b, int durationTicks) {
      for (ServerPlayer player : level.players()) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BossBeaconBeamS2CPacket(pos, r, g, b, durationTicks));
      }
   }
}
