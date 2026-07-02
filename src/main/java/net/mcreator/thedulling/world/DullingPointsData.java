package net.mcreator.thedulling.world;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DullingPointsData extends SavedData {
   private static final String DATA_NAME = "thedulling_points_data";
   private static final String TAG_OVERWORLD_POINTS = "OverworldPoints";
   private static final String TAG_DIM_POINTS = "DimPoints";
   private static final double MIN_KILL_REWARD_MAX_HP = 10.0;
   private static final int BASE_KILL_REWARD_POINTS = 10;
   private static final int MIN_DULL_DEATH_LOSS_POINTS = 1;
   private int overworldPoints = 0;
   private final Map<ResourceLocation, Integer> pointsByDimension = new HashMap<>();

   public static DullingPointsData get(ServerLevel level) {
      if (!level.dimension().equals(Level.OVERWORLD)) {
         ServerLevel overworld = level.getServer().overworld();
         return (DullingPointsData)overworld.getDataStorage().computeIfAbsent(DullingPointsData::load, DullingPointsData::new, "thedulling_points_data");
      } else {
         return (DullingPointsData)level.getDataStorage().computeIfAbsent(DullingPointsData::load, DullingPointsData::new, "thedulling_points_data");
      }
   }

   private static DullingPointsData load(CompoundTag tag) {
      DullingPointsData data = new DullingPointsData();
      data.overworldPoints = Math.max(0, tag.getInt("OverworldPoints"));
      if (tag.contains("DimPoints", 10)) {
         CompoundTag dimsTag = tag.getCompound("DimPoints");

         for (String dimStr : dimsTag.getAllKeys()) {
            ResourceLocation dimId;
            try {
               dimId = ResourceLocation.fromNamespaceAndPath(dimStr);
            } catch (Exception var7) {
               continue;
            }

            if (!dimId.equals(Level.OVERWORLD.location()) && !DullingWorldData.isFullyOwnedDimension(dimId)) {
               int points = Math.max(0, dimsTag.getInt(dimStr));
               if (points > 0) {
                  data.pointsByDimension.put(dimId, points);
               }
            }
         }
      }

      return data;
   }

   public CompoundTag save(CompoundTag tag) {
      tag.putInt("OverworldPoints", Math.max(0, this.overworldPoints));
      CompoundTag dimsTag = new CompoundTag();
      Iterator<Entry<ResourceLocation, Integer>> it = this.pointsByDimension.entrySet().iterator();

      while (it.hasNext()) {
         Entry<ResourceLocation, Integer> entry = it.next();
         ResourceLocation dimId = entry.getKey();
         int points = Math.max(0, entry.getValue());
         if (dimId != null && !dimId.equals(Level.OVERWORLD.location()) && !DullingWorldData.isFullyOwnedDimension(dimId) && points > 0) {
            dimsTag.putInt(dimId.toString(), points);
         } else {
            it.remove();
         }
      }

      tag.put("DimPoints", dimsTag);
      return tag;
   }

   public int getPoints(ServerLevel level) {
      if (!canUsePoints(level)) {
         return 0;
      } else {
         ResourceLocation dimId = dimId(level);
         return dimId.equals(Level.OVERWORLD.location()) ? Math.max(0, this.overworldPoints) : Math.max(0, this.pointsByDimension.getOrDefault(dimId, 0));
      }
   }

   public int setPoints(ServerLevel level, int amount) {
      if (!canUsePoints(level)) {
         return 0;
      } else {
         int clamped = Math.max(0, amount);
         ResourceLocation dimId = dimId(level);
         if (dimId.equals(Level.OVERWORLD.location())) {
            if (this.overworldPoints != clamped) {
               this.overworldPoints = clamped;
               this.setDirty();
            }

            return this.overworldPoints;
         } else {
            int old = this.pointsByDimension.getOrDefault(dimId, 0);
            if (clamped <= 0) {
               if (this.pointsByDimension.remove(dimId) != null) {
                  this.setDirty();
               }

               return 0;
            } else {
               if (old != clamped) {
                  this.pointsByDimension.put(dimId, clamped);
                  this.setDirty();
               }

               return clamped;
            }
         }
      }
   }

   public int addPoints(ServerLevel level, int amount) {
      if (amount <= 0) {
         return this.getPoints(level);
      } else {
         int current = this.getPoints(level);
         long next = (long)current + (long)amount;
         if (next > 2147483647L) {
            next = 2147483647L;
         }

         return this.setPoints(level, (int)next);
      }
   }

   public int removePoints(ServerLevel level, int amount) {
      if (amount <= 0) {
         return this.getPoints(level);
      } else {
         int current = this.getPoints(level);
         int next = Math.max(0, current - amount);
         return this.setPoints(level, next);
      }
   }

   public boolean hasAtLeast(ServerLevel level, int amount) {
      return amount <= 0 ? true : this.getPoints(level) >= amount;
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (event.getEntity().level() instanceof ServerLevel level) {
         if (DullingWorldData.usesChunkSystem(level)) {
            LivingEntity killed = event.getEntity();
            boolean killedWasDulling = hasPositiveDullAttribute(killed);
            DullingPointsData points = get(level);
            if (killedWasDulling) {
               int loss = calculateDullDeathPointLoss(getMaxHealth(killed));
               points.removePoints(level, loss);
               DullingWorldData.get(level).getInfectionTier(level);
            } else {
               DamageSource source = event.getSource();
               if (source.getEntity() instanceof LivingEntity killer) {
                  if (killer != killed) {
                     if (hasPositiveDullAttribute(killer)) {
                        double killedMaxHp = getMaxHealth(killed);
                        if (!(killedMaxHp < 10.0)) {
                           int reward = calculateKillRewardPoints(killedMaxHp);
                           if (hasPersecutedEffect(killed)) {
                              reward = doubleRewardSafely(reward);
                           }

                           if (reward > 0) {
                              points.addPoints(level, reward);
                              DullingWorldData.get(level).getInfectionTier(level);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static int calculateKillRewardPoints(double maxHp) {
      if (maxHp < 10.0) {
         return 0;
      } else {
         double x = (maxHp - 10.0) / 10.0;
         int reward = (int)Math.floor(10.0 + x + 0.6 * x * x);
         return Math.max(10, reward);
      }
   }

   public static int calculateDullDeathPointLoss(double maxHp) {
      double hp = Math.max(1.0, maxHp);
      int loss = (int)Math.floor(1.0 + Math.sqrt(hp) * 0.65);
      return Math.max(1, loss);
   }

   private static boolean canUsePoints(ServerLevel level) {
      return level != null && DullingWorldData.usesChunkSystem(level);
   }

   private static ResourceLocation dimId(ServerLevel level) {
      return level.dimension().location();
   }

   private static double getMaxHealth(LivingEntity entity) {
      return entity == null ? 0.0 : Math.max(0.0, entity.getAttributeValue(Attributes.MAX_HEALTH));
   }

   private static boolean hasPositiveDullAttribute(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         AttributeInstance instance = entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
         return instance != null && instance.getValue() > 0.0;
      }
   }

   private static boolean hasPersecutedEffect(LivingEntity entity) {
      return entity != null && entity.hasEffect((MobEffect)ThedullingModMobEffects.PERSECUTED.get());
   }

   private static int doubleRewardSafely(int reward) {
      if (reward <= 0) {
         return 0;
      } else {
         return reward > 1073741823 ? Integer.MAX_VALUE : reward * 2;
      }
   }
}
