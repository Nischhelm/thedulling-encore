package net.mcreator.thedulling;

import java.util.EnumSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

public class DevastatorMeleeGoal extends Goal {
   private final Mob mob;
   private final double speed;
   private final boolean longMemory;
   private final int animTicks;
   private final int hitTick;
   private final int cooldownTicks;
   private static final int TRANSITION_BUFFER_TICKS = 5;
   private int animTick = 0;
   private int cooldown = 0;
   private boolean inAttack = false;
   private boolean didHit = false;
   private final double reachSqr = 8.0;

   public DevastatorMeleeGoal(Mob mob, double speed, boolean longMemory) {
      this(mob, speed, longMemory, 31, 20, 5);
   }

   public DevastatorMeleeGoal(Mob mob, double speed, boolean longMemory, int animTicks, int hitTick, int cooldownTicks) {
      this.mob = mob;
      this.speed = speed;
      this.longMemory = longMemory;
      this.animTicks = Math.max(1, animTicks);
      this.hitTick = Math.max(0, Math.min(hitTick, this.animTicks));
      this.cooldownTicks = Math.max(5, Math.max(0, cooldownTicks));
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      LivingEntity t = this.mob.getTarget();
      return t != null && t.isAlive() ? !this.isBossAttackActive() : false;
   }

   public boolean canContinueToUse() {
      LivingEntity t = this.mob.getTarget();
      if (t == null || !t.isAlive()) {
         return false;
      } else if (this.inAttack) {
         return true;
      } else if (this.isBossAttackActive()) {
         return false;
      } else {
         return !this.longMemory ? !this.mob.getNavigation().isDone() : true;
      }
   }

   public void start() {
      this.animTick = 0;
      this.cooldown = 0;
      this.inAttack = false;
      this.didHit = false;
      this.mob.setAggressive(true);
      this.ensureSentinels();
   }

   public void stop() {
      this.animTick = 0;
      this.inAttack = false;
      this.didHit = false;
      this.mob.setAggressive(false);
      this.mob.getNavigation().stop();
      this.mob.getPersistentData().putBoolean("thedulling_melee_active", false);
      if (this.mob instanceof DelayedMeleeState d) {
         d.stopDelayedMelee();
         d.setDelayedMeleeTick(0);
      }
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (target != null) {
         this.ensureSentinels();
         long now = this.mob.level().getGameTime();
         this.mob.setAggressive(true);
         this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (this.inAttack) {
            this.mob.getPersistentData().putBoolean("thedulling_melee_active", true);
            this.animTick++;
            if (this.mob instanceof DelayedMeleeState d) {
               d.setDelayedMeleeTick(this.animTick);
            }

            if (!this.didHit && this.animTick >= this.hitTick) {
               if (target.isAlive() && this.mob.distanceToSqr(target) <= 17.0) {
                  this.mob.doHurtTarget(target);
               }

               this.didHit = true;
            }

            if (this.animTick >= this.animTicks) {
               this.inAttack = false;
               this.animTick = 0;
               this.didHit = false;
               this.cooldown = this.cooldownTicks;
               long lockMin = now + 5L;
               long curLock = this.mob.getPersistentData().getLong("thedulling_melee_lock_until");
               if (curLock < lockMin) {
                  this.mob.getPersistentData().putLong("thedulling_melee_lock_until", lockMin);
               }

               this.mob.getPersistentData().putBoolean("thedulling_melee_active", false);
               if (this.mob instanceof DelayedMeleeState d) {
                  d.stopDelayedMelee();
                  d.setDelayedMeleeTick(0);
               }
            }
         } else if (this.shouldYieldToBossAttack(now)) {
            this.mob.getNavigation().stop();
         } else {
            this.mob.getNavigation().moveTo(target, this.speed * 2.0);
            if (this.cooldown == 0 && this.isInRange(target)) {
               if (this.shouldYieldToBossAttack(now)) {
                  return;
               }

               this.inAttack = true;
               this.animTick = 0;
               this.didHit = false;
               this.mob.getPersistentData().putBoolean("thedulling_melee_active", true);
               long lockUntil = now + (long)this.animTicks + 5L;
               this.mob.getPersistentData().putLong("thedulling_melee_lock_until", lockUntil);
               if (this.mob instanceof DelayedMeleeState d) {
                  d.startDelayedMelee();
                  d.setDelayedMeleeTick(0);
               }

               this.mob.swing(InteractionHand.MAIN_HAND);
               this.mob.getNavigation().stop();
            }
         }
      }
   }

   private boolean isInRange(LivingEntity target) {
      return this.mob.distanceToSqr(target) <= 8.0;
   }

   private boolean isBossAttackActive() {
      return this.mob.getPersistentData().getBoolean("thedulling_attack_active");
   }

   private boolean shouldYieldToBossAttack(long now) {
      if (this.isBossAttackActive()) {
         return true;
      } else {
         long next = this.getNextAttackTickOrNeg1(now);
         if (next >= 0L) {
            long meleeWindow = (long)this.animTicks + 5L;
            if (now + meleeWindow > next) {
               return true;
            }
         }

         return false;
      }
   }

   private long getNextAttackTickOrNeg1(long now) {
      CompoundTag nbt = this.mob.getPersistentData();
      if (!nbt.contains("thedulling_next_attack_tick")) {
         return -1L;
      } else {
         long t = nbt.getLong("thedulling_next_attack_tick");
         return t >= 0L && t > now ? t : -1L;
      }
   }

   private void ensureSentinels() {
      CompoundTag nbt = this.mob.getPersistentData();
      if (!nbt.contains("thedulling_next_attack_tick")) {
         nbt.putLong("thedulling_next_attack_tick", -1L);
      }

      if (!nbt.contains("thedulling_melee_lock_until")) {
         nbt.putLong("thedulling_melee_lock_until", 0L);
      }
   }
}
