package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.entity.DemigodEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public class DemigodBossAttackDirectorProcedure {
   private static final String K_NEXT = "dg_next_attack";
   private static final String K_ATTACK = "dg_attack";
   private static final String K_T = "dg_attack_t";
   private static final String K_LAST = "dg_last_attack";
   private static final String K_LTX = "dg_ltx";
   private static final String K_LTY = "dg_lty";
   private static final String K_LTZ = "dg_ltz";
   private static final String K_INTRO_T = "dg_intro_t";
   private static final String K_MELEE_ACTIVE = "dg_melee_active";

   private static boolean isMeleeActive(Entity entity) {
      return entity.getPersistentData().getBoolean("dg_melee_active");
   }

   private static int rollInterval(RandomSource r) {
      return 80 + r.nextInt(31);
   }

   private static void runAttack(int atk, Entity entity) {
      switch (atk) {
         case 1:
            DemigodAttackRoarProcedure.execute(entity);
            break;
         case 2:
            DemigodAttackChargeProcedure.execute(entity);
            break;
         case 3:
            DemigodAttackGelbombProcedure.execute(entity);
            break;
         case 4:
            DemigodAttackSprayProcedure.execute(entity);
            break;
         case 5:
            DemigodAttackMeteorProcedure.execute(entity);
            break;
         case 6:
            DemigodAttackLightningLineProcedure.execute(entity);
            break;
         case 7:
            DemigodAttackTeleportBoomProcedure.execute(entity);
            break;
         case 8:
            DemigodAttackMeteorShowerProcedure.execute(entity);
      }
   }

   private static ServerPlayer findNearestPlayablePlayer(ServerLevel level, Entity from, double maxDist) {
      double best = maxDist * maxDist;
      ServerPlayer bestP = null;

      for (ServerPlayer sp : level.players()) {
         if (sp != null && sp.isAlive() && !sp.isSpectator() && !sp.isCreative()) {
            double d = from.distanceToSqr(sp);
            if (d < best) {
               best = d;
               bestP = sp;
            }
         }
      }

      return bestP;
   }

   private static boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
            return true;
         }

         if (entity.getAttributes() != null
            && ThedullingModAttributes.DULL != null
            && ThedullingModAttributes.DULL.get() != null
            && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())) {
            AttributeInstance inst = entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
            return inst != null && inst.getValue() > 0.0;
         } else {
            return false;
         }
      }
   }

   private static boolean isValidDirectorTarget(Mob mob, LivingEntity target) {
      if (mob == null || target == null) {
         return false;
      } else if (!target.isAlive() || target.isRemoved()) {
         return false;
      } else if (target == mob) {
         return false;
      } else if (target.getType() == mob.getType()) {
         return false;
      } else {
         if (target instanceof Player player && (player.isSpectator() || player.isCreative())) {
            return false;
         }

         if (NoTargetNamespaceData.isEntityBlocked(mob.level(), target)) {
            return false;
         } else {
            if (target instanceof Mob m && VeilMindControl.isVeiled(m)) {
               return false;
            }

            if (isDullAlly(target)) {
               return false;
            } else {
               double followRange = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
               if (followRange <= 0.0) {
                  followRange = 128.0;
               }

               return mob.distanceToSqr(target) <= followRange * followRange;
            }
         }
      }
   }

   private static LivingEntity findNearestValidTarget(ServerLevel level, Mob mob, double maxDist) {
      double best = maxDist * maxDist;
      LivingEntity bestTarget = null;

      for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(maxDist, maxDist, maxDist))) {
         if (isValidDirectorTarget(mob, candidate)) {
            double d = mob.distanceToSqr(candidate);
            if (d < best) {
               best = d;
               bestTarget = candidate;
            }
         }
      }

      return bestTarget;
   }

   private static void snapFace(Entity self, Entity target) {
      double dx = target.getX() - self.getX();
      double dz = target.getZ() - self.getZ();
      if (!(dx * dx + dz * dz < 1.0E-6)) {
         float yaw = (float)(Mth.atan2(dz, dx) * 180.0F / (float)Math.PI) - 90.0F;
         self.setYRot(yaw);
         if (self instanceof LivingEntity le) {
            le.setYHeadRot(yaw);
         }

         if (self instanceof Mob m) {
            m.setYBodyRot(yaw);
         }
      }
   }

   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            if (entity instanceof Mob mob) {
               CompoundTag pd = entity.getPersistentData();
               RandomSource rand = sLevel.getRandom();
               if (isMeleeActive(entity) && (!(entity instanceof DemigodEntity dg) || !dg.isSlamLocked())) {
                  pd.putBoolean("dg_melee_active", false);
               }

               if (!pd.getBoolean("dg_intro_done")) {
                  int it = pd.getInt("dg_intro_t");
                  mob.getNavigation().stop();
                  mob.setDeltaMovement(0.0, 0.0, 0.0);
                  ServerPlayer nearest = findNearestPlayablePlayer(sLevel, entity, 256.0);
                  if (nearest != null) {
                     mob.setTarget(nearest);
                     pd.putDouble("dg_ltx", nearest.getX());
                     pd.putDouble("dg_lty", nearest.getY());
                     pd.putDouble("dg_ltz", nearest.getZ());
                     snapFace(entity, nearest);
                  }

                  if (it < 5) {
                     pd.putInt("dg_intro_t", it + 1);
                  } else {
                     pd.putBoolean("dg_intro_done", true);
                     pd.putInt("dg_intro_t", 0);
                     pd.putInt("dg_attack", 1);
                     pd.putInt("dg_attack_t", 0);
                     pd.putInt("dg_next_attack", rollInterval(rand));
                     runAttack(1, entity);
                     if (pd.getInt("dg_attack") != 0) {
                        pd.putInt("dg_attack_t", 1);
                     } else {
                        pd.putInt("dg_attack_t", 0);
                     }
                  }
               } else {
                  LivingEntity target = mob.getTarget();
                  if (!isValidDirectorTarget(mob, target)) {
                     if (target != null) {
                        mob.setTarget(null);
                     }

                     target = null;
                  }

                  if (target == null) {
                     double followRange = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
                     if (followRange <= 0.0) {
                        followRange = 128.0;
                     }

                     target = findNearestValidTarget(sLevel, mob, followRange);
                     if (target != null) {
                        mob.setTarget(target);
                     }
                  }

                  boolean hasTarget = isValidDirectorTarget(mob, target);
                  if (hasTarget) {
                     pd.putDouble("dg_ltx", target.getX());
                     pd.putDouble("dg_lty", target.getY());
                     pd.putDouble("dg_ltz", target.getZ());
                  }

                  if (!pd.contains("dg_next_attack")) {
                     pd.putInt("dg_next_attack", rollInterval(rand));
                  }

                  int next = pd.getInt("dg_next_attack");
                  if (next > 0) {
                     pd.putInt("dg_next_attack", next - 1);
                  }

                  int atk = pd.getInt("dg_attack");
                  if (atk != 0) {
                     int t = pd.getInt("dg_attack_t");
                     runAttack(atk, entity);
                     if (pd.getInt("dg_attack") == 0) {
                        pd.putInt("dg_attack_t", 0);
                     } else {
                        pd.putInt("dg_attack_t", t + 1);
                     }
                  } else if (hasTarget) {
                     if (!isMeleeActive(entity)) {
                        if (entity instanceof DemigodEntity dg && dg.isSlamLocked()) {
                           return;
                        }

                        if (pd.getInt("dg_next_attack") <= 0) {
                           int last = pd.getInt("dg_last_attack");
                           int chosen = 1 + rand.nextInt(8);

                           for (int tries = 0; tries < 16; tries++) {
                              if (chosen == last) {
                                 chosen = 1 + rand.nextInt(8);
                              } else {
                                 if (chosen != 5 || DemigodAttackMeteorProcedure.canUse(entity, target)) {
                                    break;
                                 }

                                 chosen = 1 + rand.nextInt(8);
                              }
                           }

                           if (chosen == last) {
                              chosen = last % 8 + 1;
                           }

                           pd.putInt("dg_last_attack", chosen);
                           pd.putInt("dg_attack", chosen);
                           pd.putInt("dg_attack_t", 0);
                           pd.putInt("dg_next_attack", rollInterval(rand));
                           runAttack(chosen, entity);
                           if (pd.getInt("dg_attack") != 0) {
                              pd.putInt("dg_attack_t", 1);
                           } else {
                              pd.putInt("dg_attack_t", 0);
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
