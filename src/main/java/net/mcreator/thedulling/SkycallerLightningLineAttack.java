package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SkycallerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class SkycallerLightningLineAttack implements SkycallerAttackManager.SkycallerAttack {
   private static final String ID = "lightning_line";
   private static final int PREPARE_TICKS = 10;
   private static final int CAST_TICKS = 20;
   private static final int TOTAL_TICKS = 30;
   private static final int BOLT_INTERVAL_TICKS = 4;
   private static final double BOLT_SPACING = 4.0;
   private final SkycallerEntity mob;
   private int tick;
   private Vec3 lockedTargetPos;
   private Vec3 lineDir;
   private int[] boltOrder;
   private int nextBoltIndex;

   public SkycallerLightningLineAttack(SkycallerEntity mob) {
      this.mob = mob;
   }

   @Override
   public String getId() {
      return "lightning_line";
   }

   @Override
   public void start() {
      this.tick = 0;
      this.nextBoltIndex = 0;
      LivingEntity target = this.mob.getTarget();
      if (target != null) {
         this.lockedTargetPos = new Vec3(target.getX(), target.getY(), target.getZ());
      } else {
         this.lockedTargetPos = this.mob.position();
      }

      double angle = this.mob.getRandom().nextDouble() * (Math.PI * 2);
      this.lineDir = new Vec3(Math.cos(angle), 0.0, Math.sin(angle)).normalize();
      boolean startFromPositiveOuter = this.mob.getRandom().nextBoolean();
      this.boltOrder = startFromPositiveOuter ? new int[]{2, 1, 0, -1, -2} : new int[]{-2, -1, 0, 1, 2};
      this.mob.resetIdleAnimationName();
   }

   @Override
   public void tick() {
      if (this.mob.level() instanceof ServerLevel level) {
         if (this.tick == 10) {
            this.mob.setIdleAnimationName("castingidle");
         }

         if (this.tick >= 10 && this.tick < 30) {
            int castTick = this.tick - 10;
            if (castTick % 4 == 0 && this.nextBoltIndex < this.boltOrder.length) {
               this.spawnNextBolt(level);
               this.nextBoltIndex++;
            }
         }

         this.tick++;
      } else {
         this.tick++;
      }
   }

   @Override
   public void stop() {
      this.mob.resetIdleAnimationName();
   }

   @Override
   public boolean isFinished() {
      return this.tick >= 30;
   }

   private void spawnNextBolt(ServerLevel level) {
      int offsetIndex = this.boltOrder[this.nextBoltIndex];
      Vec3 strikePos = this.lockedTargetPos.add(this.lineDir.scale((double)offsetIndex * 4.0));
      LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
      if (bolt != null) {
         bolt.moveTo(strikePos.x, strikePos.y, strikePos.z);
         bolt.setCause(null);
         level.addFreshEntity(bolt);
      }
   }
}
