package net.mcreator.thedulling.event;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class CatalyzerForcedXpDropEvents {
   private static final String TAG_FORCE_XP = "thedulling_catalyzer_force_xp_drop";
   private static final String TAG_FORCED_XP_VALUE = "thedulling_catalyzer_forced_xp_value";

   private CatalyzerForcedXpDropEvents() {
   }

   public static void markTargetForForcedXpDrop(LivingEntity target) {
      if (target != null && target.isAlive()) {
         int xp = readExperienceReward(target);
         target.getPersistentData().putBoolean("thedulling_catalyzer_force_xp_drop", true);
         if (xp > 0) {
            target.getPersistentData().putInt("thedulling_catalyzer_forced_xp_value", xp);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity != null && !entity.level().isClientSide) {
         if (entity.getPersistentData().getBoolean("thedulling_catalyzer_force_xp_drop")) {
            if (event.getSource().getEntity() instanceof Player) {
               clearMark(entity);
            } else if (entity.level() instanceof ServerLevel serverLevel) {
               int xp = entity.getPersistentData().getInt("thedulling_catalyzer_forced_xp_value");
               if (xp <= 0) {
                  xp = readExperienceReward(entity);
               }

               if (xp > 0) {
                  ExperienceOrb.award(serverLevel, entity.position(), xp);
               }

               clearMark(entity);
            } else {
               clearMark(entity);
            }
         }
      }
   }

   private static void clearMark(LivingEntity entity) {
      entity.getPersistentData().remove("thedulling_catalyzer_force_xp_drop");
      entity.getPersistentData().remove("thedulling_catalyzer_forced_xp_value");
   }

   private static int readExperienceReward(LivingEntity entity) {
      if (entity == null) {
         return 0;
      } else {
         try {
            Method method = LivingEntity.class.getDeclaredMethod("getExperienceReward");
            method.setAccessible(true);
            if (method.invoke(entity) instanceof Integer xp) {
               return Math.max(0, xp);
            }
         } catch (Throwable var5) {
         }

         try {
            if (entity instanceof Mob) {
               Field field = Mob.class.getDeclaredField("xpReward");
               field.setAccessible(true);
               if (field.get(entity) instanceof Integer xp) {
                  return Math.max(0, xp);
               }
            }
         } catch (Throwable var4) {
         }

         return 0;
      }
   }
}
