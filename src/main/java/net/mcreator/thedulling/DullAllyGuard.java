package net.mcreator.thedulling;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.ExplosionEvent.Detonate;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE,
   modid = "thedulling"
)
public class DullAllyGuard {
   public static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   public static boolean isDull(Entity e) {
      if (e == null) {
         return false;
      } else if (e.getType().is(DULL_TAG)) {
         return true;
      } else if (e.getTags().contains("dull")) {
         return true;
      } else if (e.getPersistentData().getBoolean("dull")) {
         return true;
      } else if (e instanceof Projectile p) {
         return isDull(p.getOwner());
      } else {
         return e instanceof AreaEffectCloud cloud ? isDull(cloud.getOwner()) : false;
      }
   }

   private static void clearAggro(Mob mob) {
      if (mob != null) {
         mob.setTarget(null);
         mob.setLastHurtByMob(null);

         try {
            mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            mob.getBrain().eraseMemory(MemoryModuleType.ANGRY_AT);
         } catch (Throwable var2) {
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onTargetChange(LivingChangeTargetEvent e) {
      LivingEntity attacker = e.getEntity();
      LivingEntity newTarget = e.getNewTarget();
      if (newTarget != null) {
         boolean attackerDull = isDull(attacker);
         if (attackerDull) {
            if (isDull(newTarget)) {
               e.setNewTarget(null);
               if (attacker instanceof Mob mob) {
                  clearAggro(mob);
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLivingAttack(LivingAttackEvent e) {
      LivingEntity victim = e.getEntity();
      DamageSource src = e.getSource();
      if (isDull(victim)) {
         Entity direct = src.getDirectEntity();
         Entity trueSrc = src.getEntity();
         if (isDull(direct) || isDull(trueSrc)) {
            e.setCanceled(true);
            if (victim instanceof Mob mob) {
               clearAggro(mob);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onLivingHurt(LivingHurtEvent e) {
      LivingEntity victim = e.getEntity();
      if (isDull(victim)) {
         DamageSource src = e.getSource();
         Entity direct = src.getDirectEntity();
         Entity trueSrc = src.getEntity();
         if (isDull(direct) || isDull(trueSrc)) {
            e.setCanceled(true);
            if (victim instanceof Mob mob) {
               clearAggro(mob);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onExplosionDetonate(Detonate e) {
      Explosion ex = e.getExplosion();
      Entity source = ex.getExploder();
      if (isDull(source)) {
         e.getAffectedEntities().removeIf(DullAllyGuard::isDull);
      }
   }
}
