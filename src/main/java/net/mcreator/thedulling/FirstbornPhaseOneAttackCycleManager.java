package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class FirstbornPhaseOneAttackCycleManager {
   private static final int BETWEEN_ATTACK_COOLDOWN = 30;
   private static final int ATTACK_COUNT = 6;
   private static final Map<UUID, FirstbornPhaseOneAttackCycleManager.AttackState> STATES = new HashMap<>();

   private FirstbornPhaseOneAttackCycleManager() {
   }

   public static void tickFirstborn(FirstbornAvatarEntity firstborn) {
      if (firstborn != null && !firstborn.level().isClientSide && firstborn.isAlive() && !firstborn.isRemoved()) {
         LivingEntity target = firstborn.getTarget();
         if (!isValidPlayerTarget(target)) {
            clearFirstborn(firstborn);
         } else {
            FirstbornPhaseOneAttackCycleManager.AttackState state = STATES.computeIfAbsent(
               firstborn.getUUID(), uuid -> new FirstbornPhaseOneAttackCycleManager.AttackState()
            );
            if (state.activeAttack != null) {
               boolean stillRunning = state.activeAttack.tick(firstborn);
               if (!stillRunning) {
                  state.activeAttack.stop(firstborn);
                  FirstbornPhaseManager.resetLeashActiveIfPresent(firstborn);
                  state.activeAttack = null;
                  state.cooldown = 30;
                  firstborn.endManagedFirstbornAttack();
                  firstborn.useConcealedIdleAnim();
               }
            } else if (state.cooldown > 0) {
               state.cooldown--;
            } else {
               state.activeAttack = createNextAttack(state);
               state.activeAttack.start(firstborn);
            }
         }
      }
   }

   public static void clearFirstborn(FirstbornAvatarEntity firstborn) {
      if (firstborn != null) {
         FirstbornPhaseOneAttackCycleManager.AttackState removed = STATES.remove(firstborn.getUUID());
         if (removed != null && removed.activeAttack != null) {
            removed.activeAttack.stop(firstborn);
            FirstbornPhaseManager.resetLeashActiveIfPresent(firstborn);
            firstborn.endManagedFirstbornAttack();
            firstborn.useConcealedIdleAnim();
         }
      }
   }

   private static FirstbornPhaseOneAttacks.PhaseOneAttack createNextAttack(FirstbornPhaseOneAttackCycleManager.AttackState state) {
      state.nextAttackIndex = (state.nextAttackIndex + 1) % 6;

      return (FirstbornPhaseOneAttacks.PhaseOneAttack)(switch (state.nextAttackIndex) {
         case 0 -> new FirstbornPhaseOneAttacks.DevourTendrilsAttack();
         case 1 -> new FirstbornPhaseOneAttacks.AnchorOrbBarrageAttack();
         case 2 -> new FirstbornPhaseOneAttacks.TargetFaceAnchorExplosionAttack();
         case 3 -> new FirstbornPhaseOneAttacks.GroundBurstAnchorExplosionAttack();
         case 4 -> new FirstbornPhaseOneAttacks.DelayedTendrilStabAttack();
         default -> new FirstbornPhaseOneAttacks.SoulSpreadAttack();
      });
   }

   private static boolean isValidPlayerTarget(LivingEntity target) {
      return !(target instanceof Player player) ? false : player.isAlive() && !player.isSpectator() && !player.isCreative();
   }

   private static final class AttackState {
      FirstbornPhaseOneAttacks.PhaseOneAttack activeAttack = null;
      int cooldown = 30;
      int nextAttackIndex = -1;
   }
}
