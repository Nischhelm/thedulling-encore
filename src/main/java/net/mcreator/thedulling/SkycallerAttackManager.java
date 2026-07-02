package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.mcreator.thedulling.entity.SkycallerEntity;
import net.minecraft.world.entity.LivingEntity;

public class SkycallerAttackManager {
   private final SkycallerEntity mob;
   private final List<Function<SkycallerEntity, SkycallerAttackManager.SkycallerAttack>> attackFactories = new ArrayList<>();
   private SkycallerAttackManager.SkycallerAttack activeAttack;
   private String lastAttackId = "";
   private int cooldownTicks = 40;

   public SkycallerAttackManager(SkycallerEntity mob) {
      this.mob = mob;
      this.attackFactories.add(SkycallerCastBeamRainAttack::new);
      this.attackFactories.add(SkycallerDimensionalVolleyAttack::new);
      this.attackFactories.add(SkycallerLightningLineAttack::new);
      this.attackFactories.add(SkycallerQuasarBombAttack::new);
   }

   public void tick() {
      if (!this.mob.level().isClientSide) {
         LivingEntity target = this.mob.getTarget();
         if (target == null || !target.isAlive()) {
            this.stopActiveAttack();
            this.cooldownTicks = 0;
            this.mob.resetIdleAnimationName();
         } else if (this.activeAttack != null) {
            this.activeAttack.tick();
            if (this.activeAttack.isFinished()) {
               String finishedId = this.activeAttack.getId();
               this.activeAttack.stop();
               this.activeAttack = null;
               this.lastAttackId = finishedId;
               this.cooldownTicks = 50 + this.mob.getRandom().nextInt(21);
            }
         } else if (this.cooldownTicks > 0) {
            this.cooldownTicks--;
         } else {
            this.activeAttack = this.createNextAttack();
            if (this.activeAttack != null) {
               this.activeAttack.start();
            }
         }
      }
   }

   public boolean isAttackActive() {
      return this.activeAttack != null;
   }

   public void stopActiveAttack() {
      if (this.activeAttack != null) {
         this.activeAttack.stop();
         this.activeAttack = null;
      }
   }

   private SkycallerAttackManager.SkycallerAttack createNextAttack() {
      if (this.attackFactories.isEmpty()) {
         return null;
      } else {
         List<Function<SkycallerEntity, SkycallerAttackManager.SkycallerAttack>> candidates = new ArrayList<>(this.attackFactories);
         if (candidates.size() > 1 && this.lastAttackId != null && !this.lastAttackId.isEmpty()) {
            candidates.removeIf(factory -> {
               SkycallerAttackManager.SkycallerAttack preview = factory.apply(this.mob);
               return this.lastAttackId.equals(preview.getId());
            });
         }

         if (candidates.isEmpty()) {
            candidates = new ArrayList<>(this.attackFactories);
         }

         return candidates.get(this.mob.getRandom().nextInt(candidates.size())).apply(this.mob);
      }
   }

   public interface SkycallerAttack {
      String getId();

      void start();

      void tick();

      void stop();

      boolean isFinished();
   }
}
