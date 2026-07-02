package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.entity.KerEntity;
import net.mcreator.thedulling.entity.KeresLeaderEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

public final class KerAttackCycleManager {
   private static final int[] ENABLED_ATTACKS = new int[]{1, 2, 3, 4};
   private static final Map<UUID, Integer> cooldownByKer = new HashMap<>();
   private static final Map<UUID, Integer> lastAttackByKer = new HashMap<>();
   private static final Map<UUID, Integer> nextIndexByKer = new HashMap<>();

   private KerAttackCycleManager() {
   }

   public static void tickKer(KerEntity ker) {
      if (ker != null && !ker.level().isClientSide) {
         LivingEntity target = ker.getTarget();
         if (target == null || !target.isAlive()) {
            cooldownByKer.remove(ker.getUUID());
            lastAttackByKer.remove(ker.getUUID());
            nextIndexByKer.remove(ker.getUUID());
         } else if (!isAnyAttackActive(ker)) {
            UUID id = ker.getUUID();
            int cooldown = cooldownByKer.getOrDefault(id, initialCooldown(ker));
            if (cooldown > 0) {
               cooldownByKer.put(id, cooldown - 1);
            } else {
               int attack = pickAttack(ker, target);
               boolean started = startAttack(ker, target, attack);
               if (started) {
                  cooldownByKer.put(id, 9999);
               } else {
                  cooldownByKer.put(id, 20);
               }
            }
         }
      }
   }

   public static void finishAttack(KerEntity ker, int attackId) {
      if (ker != null) {
         ker.endManagedKerAttack();
         lastAttackByKer.put(ker.getUUID(), attackId);
         cooldownByKer.put(ker.getUUID(), finishCooldown(ker));
      }
   }

   public static boolean isAnyAttackActive(KerEntity ker) {
      return KerLanceVolleyAttackManager.isActive(ker)
         || KerOverheadLanceAttackManager.isActive(ker)
         || KerBeamSweepAttackManager.isActive(ker)
         || KerAbsorbBeamAttackManager.isActive(ker);
   }

   public static int getActiveAttack(KerEntity ker) {
      if (KerLanceVolleyAttackManager.isActive(ker)) {
         return 1;
      } else if (KerOverheadLanceAttackManager.isActive(ker)) {
         return 2;
      } else if (KerBeamSweepAttackManager.isActive(ker)) {
         return 3;
      } else {
         return KerAbsorbBeamAttackManager.isActive(ker) ? 4 : 0;
      }
   }

   private static boolean startAttack(KerEntity ker, LivingEntity target, int attack) {
      return switch (attack) {
         case 1 -> KerLanceVolleyAttackManager.start(ker, target);
         case 2 -> KerOverheadLanceAttackManager.start(ker, target);
         case 3 -> KerBeamSweepAttackManager.start(ker, target);
         case 4 -> KerAbsorbBeamAttackManager.start(ker, target);
         default -> false;
      };
   }

   private static int pickAttack(KerEntity ker, LivingEntity target) {
      UUID id = ker.getUUID();
      int last = lastAttackByKer.getOrDefault(id, 0);
      int partnerAttack = findPartnerAttack(ker, target);
      int startIndex = nextIndexByKer.computeIfAbsent(id, ignored -> ker.getRandom().nextInt(ENABLED_ATTACKS.length));

      for (int offset = 0; offset < ENABLED_ATTACKS.length; offset++) {
         int index = (startIndex + offset) % ENABLED_ATTACKS.length;
         int attack = ENABLED_ATTACKS[index];
         if (attack != last && attack != partnerAttack) {
            nextIndexByKer.put(id, (index + 1) % ENABLED_ATTACKS.length);
            return attack;
         }
      }

      for (int offsetx = 0; offsetx < ENABLED_ATTACKS.length; offsetx++) {
         int index = (startIndex + offsetx) % ENABLED_ATTACKS.length;
         int attack = ENABLED_ATTACKS[index];
         if (attack != last) {
            nextIndexByKer.put(id, (index + 1) % ENABLED_ATTACKS.length);
            return attack;
         }
      }

      int fallback = ENABLED_ATTACKS[startIndex % ENABLED_ATTACKS.length];
      nextIndexByKer.put(id, (startIndex + 1) % ENABLED_ATTACKS.length);
      return fallback;
   }

   private static int findPartnerAttack(KerEntity ker, LivingEntity target) {
      AABB area = ker.getBoundingBox().inflate(72.0);
      List<KerEntity> partners = ker.level()
         .getEntitiesOfClass(KerEntity.class, area, other -> other != ker && other.isAlive() && other.getTarget() == target && isAnyAttackActive(other));
      return partners.isEmpty() ? 0 : getActiveAttack(partners.get(0));
   }

   private static boolean isLeader(KerEntity ker) {
      return ker instanceof KeresLeaderEntity;
   }

   private static int initialCooldown(KerEntity ker) {
      return isLeader(ker) ? 25 : 50;
   }

   private static int finishCooldown(KerEntity ker) {
      return isLeader(ker) ? 22 + ker.getRandom().nextInt(20) : 45 + ker.getRandom().nextInt(36);
   }
}
