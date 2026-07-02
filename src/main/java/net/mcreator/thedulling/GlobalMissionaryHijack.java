package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Map;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public class GlobalMissionaryHijack {
   private static final int INITIAL_HIJACK_ROLL = 10;
   private static final int MIN_HIJACK_ROLL = 4;
   private static final int MAX_HIJACK_ROLL = 1000;
   private static final long MIN_HIJACK_GAP_TICKS = 700L;
   private static final long TOO_FREQUENT_INTERVAL_TICKS = 1400L;
   private static final long TOO_RARE_INTERVAL_TICKS = 3600L;
   private static final long DRY_SPELL_ADJUST_COOLDOWN_TICKS = 600L;
   private static final Map<ResourceLocation, GlobalMissionaryHijack.DimensionHijackRate> RATE_BY_DIMENSION = new HashMap<>();

   private static boolean isExcludedDimension(ServerLevel level) {
      ResourceLocation dimId = level.dimension().location();
      String path = dimId.getPath();
      return path.equals("lost_interfold") || path.equals("the_heart_of_the_dulling");
   }

   private static boolean isOtherModDimension(ServerLevel level) {
      ResourceLocation dimId = level.dimension().location();
      String ns = dimId.getNamespace();
      return !ns.equals("minecraft") && !ns.equals("thedulling");
   }

   private static boolean isAquaticSpawn(ServerLevel level, Mob original) {
      Type t = SpawnPlacements.getPlacementType(original.getType());
      if (t == Type.IN_WATER) {
         return true;
      } else {
         return original.getMobType() == MobType.WATER ? true : original.isInWaterOrBubble();
      }
   }

   private static boolean isValidSpawnReason(MobSpawnType reason) {
      return reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION || reason == MobSpawnType.STRUCTURE;
   }

   private static GlobalMissionaryHijack.DimensionHijackRate getRateState(ServerLevel level) {
      ResourceLocation dimId = level.dimension().location();
      return RATE_BY_DIMENSION.computeIfAbsent(dimId, ignored -> new GlobalMissionaryHijack.DimensionHijackRate());
   }

   @SubscribeEvent
   public static void onMobFinalizeSpawn(FinalizeSpawn event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (!isExcludedDimension(level)) {
            if (level.getGameRules().getBoolean(ThedullingModGameRules.MODDED_MISSIONARY_SPAWNS) || !isOtherModDimension(level)) {
               if (InfectionStateData.isInfectionActive(level)) {
                  Mob original = event.getEntity();
                  ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(original.getType());
                  if (key == null || !"thedulling".equals(key.getNamespace())) {
                     MobSpawnType reason = event.getSpawnType();
                     if (isValidSpawnReason(reason)) {
                        GlobalMissionaryHijack.DimensionHijackRate rateState = getRateState(level);
                        long now = level.getGameTime();
                        if (rateState.canAttemptHijack(now)) {
                           rateState.recordEligibleAttempt(now);
                           RandomSource random = level.getRandom();
                           if (random.nextInt(rateState.getHijackRoll()) == 0) {
                              EntityType<? extends Mob> replacementType = isAquaticSpawn(level, original)
                                 ? (EntityType)ThedullingModEntities.SALACIAN.get()
                                 : (EntityType)ThedullingModEntities.MISSIONARY.get();
                              Mob replacement = (Mob)replacementType.create(level);
                              if (replacement != null) {
                                 BlockPos pos = BlockPos.containing(event.getX(), event.getY(), event.getZ());
                                 replacement.moveTo(original.getX(), original.getY(), original.getZ(), original.getYRot(), original.getXRot());
                                 replacement.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), reason, null, null);
                                 level.addFreshEntity(replacement);
                                 original.discard();
                                 rateState.recordSuccessfulHijack(now);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static class DimensionHijackRate {
      private int hijackRoll = 10;
      private long lastHijackGameTime = Long.MIN_VALUE;
      private long lastAdjustmentGameTime = Long.MIN_VALUE;
      private int eligibleAttemptsSinceLastHijack = 0;

      boolean canAttemptHijack(long now) {
         return this.lastHijackGameTime == Long.MIN_VALUE ? true : now - this.lastHijackGameTime >= 700L;
      }

      int getHijackRoll() {
         return this.hijackRoll;
      }

      void recordEligibleAttempt(long now) {
         this.eligibleAttemptsSinceLastHijack++;
         if (this.lastHijackGameTime == Long.MIN_VALUE) {
            if (this.eligibleAttemptsSinceLastHijack >= Math.max(30, this.hijackRoll * 4) && this.canAdjust(now, 400L)) {
               this.makeMoreCommon();
               this.lastAdjustmentGameTime = now;
               this.eligibleAttemptsSinceLastHijack = 0;
            }
         } else {
            long drySpell = now - this.lastHijackGameTime;
            if (drySpell > 3600L && this.canAdjust(now, 600L)) {
               this.makeMoreCommon();
               this.lastAdjustmentGameTime = now;
               this.eligibleAttemptsSinceLastHijack = 0;
            }
         }
      }

      void recordSuccessfulHijack(long now) {
         if (this.lastHijackGameTime != Long.MIN_VALUE) {
            long interval = now - this.lastHijackGameTime;
            if (interval < 1400L) {
               this.makeRarer();
            } else if (interval > 3600L) {
               this.makeMoreCommon();
            } else if (this.hijackRoll > 10) {
               this.hijackRoll--;
            } else if (this.hijackRoll < 10) {
               this.hijackRoll++;
            }
         }

         this.lastHijackGameTime = now;
         this.lastAdjustmentGameTime = now;
         this.eligibleAttemptsSinceLastHijack = 0;
      }

      private boolean canAdjust(long now, long cooldownTicks) {
         return this.lastAdjustmentGameTime == Long.MIN_VALUE || now - this.lastAdjustmentGameTime >= cooldownTicks;
      }

      private void makeRarer() {
         this.hijackRoll = this.clampRoll((int)Math.ceil((double)this.hijackRoll * 1.35) + 1);
      }

      private void makeMoreCommon() {
         this.hijackRoll = this.clampRoll((int)Math.floor((double)this.hijackRoll * 0.82) - 1);
      }

      private int clampRoll(int value) {
         if (value < 4) {
            return 4;
         } else {
            return value > 1000 ? 1000 : value;
         }
      }
   }
}
