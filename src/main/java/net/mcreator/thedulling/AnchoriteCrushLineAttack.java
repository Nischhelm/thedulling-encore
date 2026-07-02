package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.SepulchreAnchoriteEntity;
import net.mcreator.thedulling.world.VanityRumbleManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public class AnchoriteCrushLineAttack implements AnchoriteAttack {
   private static final int DURATION_TICKS = 40;
   private static final double SCREEN_SHAKE_RANGE = 64.0;
   private float lockedYaw;
   private float lockedPitch;
   private Vec3 lockedForward = new Vec3(0.0, 0.0, 1.0);
   private boolean rumbleDone = false;
   private boolean crushStarted = false;
   private int explosionsDone = 0;

   @Override
   public int getDurationTicks() {
      return 40;
   }

   @Override
   public void start(SepulchreAnchoriteEntity mob, LivingEntity target) {
      this.rumbleDone = false;
      this.crushStarted = false;
      this.explosionsDone = 0;
      this.lockFacingToTarget(mob, target);
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      mob.swing(InteractionHand.MAIN_HAND, true);
   }

   @Override
   public void tick(SepulchreAnchoriteEntity mob, LivingEntity target, int attackTick) {
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      mob.setYRot(this.lockedYaw);
      mob.setXRot(this.lockedPitch);
      mob.yBodyRot = this.lockedYaw;
      mob.yHeadRot = this.lockedYaw;
      if (attackTick == 10 && !this.rumbleDone) {
         this.rumbleDone = true;
         this.startRumble(mob);
      }

      if (attackTick == 20 && !this.crushStarted) {
         this.crushStarted = true;
         this.playCrushSound(mob);
         this.sendCrushScreenShake(mob);
      }

      if (attackTick >= 20 && this.explosionsDone < 5) {
         int wantedExplosions = (attackTick - 20) / 5 + 1;

         while (this.explosionsDone < wantedExplosions && this.explosionsDone < 5) {
            this.explosionsDone++;
            this.spawnLineExplosion(mob, this.explosionsDone);
         }
      }
   }

   @Override
   public void stop(SepulchreAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetAnchoriteIdleAnimation();
   }

   private void lockFacingToTarget(SepulchreAnchoriteEntity mob, LivingEntity target) {
      if (target == null) {
         this.lockedYaw = mob.getYRot();
         this.lockedPitch = mob.getXRot();
         this.lockedForward = forwardFromYaw(this.lockedYaw);
      } else {
         double dx = target.getX() - mob.getX();
         double dz = target.getZ() - mob.getZ();
         if (dx * dx + dz * dz < 1.0E-6) {
            this.lockedYaw = mob.getYRot();
         } else {
            this.lockedYaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
         }

         this.lockedPitch = 0.0F;
         this.lockedForward = forwardFromYaw(this.lockedYaw);
         mob.setYRot(this.lockedYaw);
         mob.setXRot(this.lockedPitch);
         mob.yBodyRot = this.lockedYaw;
         mob.yHeadRot = this.lockedYaw;
      }
   }

   private static Vec3 forwardFromYaw(float yaw) {
      float rad = yaw * (float) (Math.PI / 180.0);
      return new Vec3((double)(-Mth.sin(rad)), 0.0, (double)Mth.cos(rad)).normalize();
   }

   private void startRumble(SepulchreAnchoriteEntity mob) {
      if (mob.level() instanceof ServerLevel level) {
         BlockPos var5 = findSolidGroundBelow(level, mob.blockPosition());
         SoundEvent burrow = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hoarderburrow"));
         if (burrow != null) {
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), burrow, SoundSource.HOSTILE, 1.4F, 0.92F + mob.getRandom().nextFloat() * 0.16F);
         }

         VanityRumbleManager.start(
            level,
            var5,
            new VanityRumbleManager.Settings()
               .radius(2)
               .durationTicks(20)
               .findSolidRange(4, 3)
               .jitterY(0.06F, 0.26F)
               .horizJitter(0.035F)
               .updateEveryTicks(2)
               .interpTicks(1, 4)
               .initSpawnsPerTick(220)
         );
      }
   }

   private static BlockPos findSolidGroundBelow(ServerLevel level, BlockPos start) {
      int minY = Math.max(level.getMinBuildHeight(), start.getY() - 16);

      for (int y = start.getY(); y >= minY; y--) {
         BlockPos pos = new BlockPos(start.getX(), y, start.getZ());
         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(level, pos).isEmpty()) {
            return pos;
         }
      }

      return start;
   }

   private void playCrushSound(SepulchreAnchoriteEntity mob) {
      if (mob.level() instanceof ServerLevel level) {
         SoundEvent crush = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "anchorite_crush"));
         if (crush != null) {
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), crush, SoundSource.HOSTILE, 2.0F, 0.94F + mob.getRandom().nextFloat() * 0.12F);
         }
      }
   }

   private void spawnLineExplosion(SepulchreAnchoriteEntity mob, int index) {
      if (mob.level() instanceof ServerLevel level) {
         Vec3 var5 = mob.position().add(this.lockedForward.scale(2.0 * (double)index));
         level.explode(mob, var5.x, mob.getY() + 0.15, var5.z, 2.0F, ExplosionInteraction.MOB);
      }
   }

   private void sendCrushScreenShake(SepulchreAnchoriteEntity mob) {
      if (mob.level() instanceof ServerLevel level) {
         if (DullingNetwork.CHANNEL != null) {
            Vec3 origin = mob.position();
            double rangeSqr = 4096.0;

            for (ServerPlayer player : level.players()) {
               if (player.distanceToSqr(origin.x, origin.y, origin.z) <= rangeSqr) {
                  DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(20, 1.15F));
               }
            }
         }
      }
   }
}
