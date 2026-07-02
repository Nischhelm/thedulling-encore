package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.AdapticonMeteorManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class DemigodAttackMeteorProcedure {
   private static boolean isUnderOpenSkySolidOnly(ServerLevel level, BlockPos pos) {
      int top = level.getMaxBuildHeight() - 1;
      MutableBlockPos mp = new MutableBlockPos();

      for (int y = pos.getY() + 1; y <= top; y++) {
         mp.set(pos.getX(), y, pos.getZ());
         BlockState bs = level.getBlockState(mp);
         if (bs.getFluidState().isEmpty() && !bs.getCollisionShape(level, mp).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public static boolean canUse(Entity entity, LivingEntity target) {
      if (entity != null && target != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            if (!target.isInWaterOrBubble() && !target.isInLava()) {
               BlockPos tp = target.blockPosition();
               return isUnderOpenSkySolidOnly(sLevel, tp);
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            CompoundTag pd = entity.getPersistentData();
            int t = pd.getInt("dg_attack_t");
            if (t == 0) {
               DemigodmeteorProcedure.execute(entity);
            }

            if (t == 100) {
               if (entity instanceof Mob mob) {
                  LivingEntity target = mob.getTarget();
                  if (target != null && target.isAlive() && canUse(entity, target)) {
                     Vec3 impactPos = new Vec3(target.getX(), target.getY(), target.getZ());
                     sLevel.playSound(null, target.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 5.0F, 0.2F);
                     AdapticonMeteorManager.startAtStain(sLevel, impactPos);
                  }
               }

               pd.putInt("dg_attack", 0);
               pd.putInt("dg_last_attack", 5);
            }
         }
      }
   }
}
