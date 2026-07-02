package net.mcreator.thedulling;

import net.mcreator.thedulling.item.PraetorItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class PraetorChestplateAbilities {
   private static final ResourceLocation DEFLECT_SND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "praetordeflect");
   private static final double MELEE_KNOCKBACK_STRENGTH = 2.5;
   private static final float DEFLECT_CHANCE = 0.5F;

   private static boolean isWearingPraetorChest(LivingEntity e) {
      if (e == null) {
         return false;
      } else {
         ItemStack chest = e.getItemBySlot(EquipmentSlot.CHEST);
         return !chest.isEmpty() && chest.getItem() instanceof PraetorItem.Chestplate;
      }
   }

   @SubscribeEvent
   public static void onWearerHurt(LivingHurtEvent event) {
      LivingEntity victim = event.getEntity();
      if (victim != null) {
         if (!victim.level().isClientSide) {
            if (isWearingPraetorChest(victim)) {
               DamageSource src = event.getSource();
               if (src != null) {
                  Entity direct = src.getDirectEntity();
                  Entity attackerEnt = src.getEntity();
                  if (attackerEnt instanceof LivingEntity) {
                     if (direct == attackerEnt) {
                        if (!(direct instanceof Projectile)) {
                           LivingEntity attacker = (LivingEntity)attackerEnt;
                           attacker.knockback(2.5, victim.getX() - attacker.getX(), victim.getZ() - attacker.getZ());
                           attacker.hasImpulse = true;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onProjectileImpact(ProjectileImpactEvent event) {
      Projectile proj = event.getProjectile();
      if (proj != null) {
         if (!proj.level().isClientSide) {
            HitResult hit = event.getRayTraceResult();
            if (hit != null && hit.getType() == Type.ENTITY) {
               EntityHitResult ehr = (EntityHitResult)hit;
               if (ehr.getEntity() instanceof LivingEntity victim) {
                  if (isWearingPraetorChest(victim)) {
                     if (proj.getOwner() != victim) {
                        if (!(victim.getRandom().nextFloat() >= 0.5F)) {
                           event.setCanceled(true);
                           if (proj.level() instanceof ServerLevel) {
                              ServerLevel sl = (ServerLevel)proj.level();
                              SoundEvent snd = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(DEFLECT_SND_ID);
                              if (snd != null) {
                                 sl.playSound(null, victim.blockPosition(), snd, SoundSource.PLAYERS, 1.0F, 1.0F);
                              }

                              sl.sendParticles(ParticleTypes.END_ROD, victim.getX(), victim.getY() + 1.0, victim.getZ(), 6, 0.15, 0.15, 0.15, 0.02);
                           }

                           reflectProjectile(victim, proj);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void reflectProjectile(LivingEntity defender, Projectile proj) {
      Vec3 v = proj.getDeltaMovement();
      double speed = v.length();
      Vec3 newV;
      if (speed < 0.05) {
         Vec3 away = proj.position().subtract(defender.getEyePosition());
         if (away.lengthSqr() < 1.0E-6) {
            away = defender.getLookAngle().scale(-1.0);
         }

         away = away.normalize();
         newV = away.scale(1.2);
      } else {
         newV = v.normalize().scale(-speed);
      }

      Vec3 toProj = proj.position().subtract(defender.getEyePosition());
      if (toProj.lengthSqr() > 1.0E-6 && newV.dot(toProj) < 0.0) {
         newV = newV.scale(-1.0);
      }

      proj.setPos(proj.getX() + newV.x * 0.1, proj.getY() + Math.max(0.05, newV.y * 0.1), proj.getZ() + newV.z * 0.1);
      proj.setDeltaMovement(newV);
      proj.hasImpulse = true;
      float yaw = (float)(Mth.atan2(newV.x, newV.z) * (180.0 / Math.PI));
      float pitch = (float)(Mth.atan2(newV.y, Math.sqrt(newV.x * newV.x + newV.z * newV.z)) * (180.0 / Math.PI));
      proj.setYRot(yaw);
      proj.setXRot(pitch);
      proj.yRotO = yaw;
      proj.xRotO = pitch;
      proj.setOwner(defender);
      if (proj instanceof AbstractArrow) {
         ((AbstractArrow)proj).setCritArrow(false);
      }

      if (proj instanceof AbstractHurtingProjectile hp) {
         hp.xPower = newV.x * 0.1;
         hp.yPower = newV.y * 0.1;
         hp.zPower = newV.z * 0.1;
      }
   }
}
