package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SycophantEntity;
import net.minecraft.world.entity.LivingEntity;

public class SycophantAttackController {
   private final SycophantEntity mob;
   private boolean hadTargetLastTick = false;
   private int attackCooldownTicks = 0;
   private ISycophantAttack activeAttack = null;

   public SycophantAttackController(SycophantEntity mob) {
      this.mob = mob;
   }

   public void tickServer() {
      if (!this.mob.level().isClientSide) {
         LivingEntity target = this.mob.getTarget();
         boolean hasTarget = target != null && target.isAlive();
         if (!hasTarget) {
            this.hadTargetLastTick = false;
            this.attackCooldownTicks = 0;
            if (this.activeAttack != null) {
               this.activeAttack.finish(this.mob);
               this.activeAttack = null;
            }

            SycophantCastingSystem.setCasting(this.mob, false);
         } else {
            if (!this.hadTargetLastTick) {
               this.attackCooldownTicks = 100;
               this.hadTargetLastTick = true;
            }

            if (this.activeAttack != null) {
               boolean done = this.activeAttack.tick(this.mob);
               if (done) {
                  this.activeAttack.finish(this.mob);
                  this.activeAttack = null;
                  this.attackCooldownTicks = 100;
               }
            } else if (this.attackCooldownTicks > 0) {
               this.attackCooldownTicks--;
            } else {
               this.startRandomAttack(target);
            }
         }
      }
   }

   private void startRandomAttack(LivingEntity targetSnapshot) {
      int pick = this.mob.getRandom().nextInt(4);
      switch (pick) {
         case 0:
            this.activeAttack = new SycophantSummonTerracubeAttack();
            break;
         case 1:
            this.activeAttack = new SycophantDullshotMachineGunAttack();
            break;
         case 2:
            this.activeAttack = new SycophantFrostshotPlusVolleyAttack();
            break;
         default:
            this.activeAttack = new SycophantPowderSnowDropAttack();
      }

      this.activeAttack.start(this.mob, targetSnapshot);
   }
}
