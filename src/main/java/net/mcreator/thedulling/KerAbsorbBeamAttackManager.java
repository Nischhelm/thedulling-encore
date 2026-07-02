package net.mcreator.thedulling;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.KerEntity;
import net.mcreator.thedulling.entity.KeresLeaderEntity;
import net.mcreator.thedulling.network.KerAttackVfxS2CPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class KerAbsorbBeamAttackManager {
   private static final List<KerAbsorbBeamAttackManager.Instance> ACTIVE = new LinkedList<>();
   private static final int AIM_LOCK_TICK = 40;
   private static final int BEAM_FIRE_TICK = 50;
   private static final int BEAM_END_TICK = 90;
   private static final int SECOND_IMPL_START_TICK = 50;
   private static final int SECOND_AIM_LOCK_TICK = 70;
   private static final int SECOND_BEAM_FIRE_TICK = 80;
   private static final int SECOND_BEAM_END_TICK = 120;
   private static final double SCREEN_SHAKE_RANGE = 64.0;

   private static void sendShakeNearby(ServerLevel level, Vec3 pos, int ticks, float intensity) {
      double rangeSqr = 4096.0;

      for (ServerPlayer player : level.players()) {
         if (player.distanceToSqr(pos.x, pos.y, pos.z) <= rangeSqr) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(ticks, intensity));
         }
      }
   }

   private KerAbsorbBeamAttackManager() {
   }

   public static boolean start(KerEntity ker, LivingEntity target) {
      if (ker.level() instanceof ServerLevel level) {
         if (isActive(ker)) {
            return false;
         } else {
            ACTIVE.add(new KerAbsorbBeamAttackManager.Instance(level, ker, target));
            ker.beginManagedKerAttack(4, "flightsmug");
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean isActive(KerEntity ker) {
      if (ker == null) {
         return false;
      } else {
         UUID id = ker.getUUID();

         for (KerAbsorbBeamAttackManager.Instance instance : ACTIVE) {
            if (instance.kerId.equals(id)) {
               return true;
            }
         }

         return false;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE.isEmpty()) {
         Iterator<KerAbsorbBeamAttackManager.Instance> iterator = ACTIVE.iterator();

         while (iterator.hasNext()) {
            KerAbsorbBeamAttackManager.Instance instance = iterator.next();
            if (!instance.tick()) {
               iterator.remove();
            }
         }
      }
   }

   private static final class Instance {
      private final ServerLevel level;
      private final KerEntity ker;
      private final UUID kerId;
      private final UUID targetId;
      private int tick = 0;
      private Vec3 lockedAim = null;
      private Vec3 beamStart = null;
      private Vec3 beamEnd = null;
      private Vec3 beamDir = null;
      private final boolean leader;
      private Vec3 lockedAim2 = null;
      private Vec3 beamStart2 = null;
      private Vec3 beamEnd2 = null;
      private Vec3 beamDir2 = null;
      private int recoilTicks = 0;

      private Instance(ServerLevel level, KerEntity ker, LivingEntity target) {
         this.level = level;
         this.ker = ker;
         this.kerId = ker.getUUID();
         this.targetId = target.getUUID();
         this.leader = ker instanceof KeresLeaderEntity;
      }

      private boolean tick() {
         LivingEntity target = this.getTarget();
         if (this.ker != null && this.ker.isAlive() && target != null && target.isAlive()) {
            this.tick++;
            this.ker.tickManagedKerAttack(this.tick);
            if (this.recoilTicks > 0 && this.beamDir != null) {
               Vec3 recoil = this.beamDir.scale(-0.095);
               this.ker.setDeltaMovement(this.ker.getDeltaMovement().add(recoil.x, recoil.y * 0.35 + 0.012, recoil.z));
               this.ker.hasImpulse = true;
               this.recoilTicks--;
            }

            Vec3 center = this.ker.position().add(0.0, (double)this.ker.getBbHeight() * 0.5, 0.0);
            if (this.tick <= 30) {
               this.ker.useSmugFlightAnim();
               if (this.tick == 1) {
                  SoundEvent absorb = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "absorbing"));
                  if (absorb != null) {
                     this.level
                        .playSound(null, center.x, center.y, center.z, absorb, this.ker.getSoundSource(), 2.0F, 0.9F + this.level.random.nextFloat() * 0.2F);
                  }

                  KerAttackUtil.sendVfx(KerAttackVfxS2CPacket.orb(center, 30, 2.35F, 1.0F, this.level.random.nextLong()));
               }
            } else {
               this.ker.useCastingFlightAnim();
            }

            if (this.tick == 40) {
               this.lockedAim = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            }

            if (this.tick == 50 && this.lockedAim != null) {
               this.beamStart = this.ker.position().add(0.0, (double)this.ker.getBbHeight() * 0.62, 0.0);
               Vec3 dir = this.lockedAim.subtract(this.beamStart);
               if (dir.lengthSqr() < 1.0E-6) {
                  dir = this.ker.getViewVector(1.0F);
               }

               this.beamDir = dir.normalize();
               this.beamEnd = this.beamStart.add(this.beamDir.scale(42.0));
               KerAbsorbBeamAttackManager.sendShakeNearby(this.level, this.beamStart, 40, this.leader ? 1.55F : 1.15F);
               SoundEvent beamSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "absorbingbeam"));
               if (beamSound != null) {
                  this.level
                     .playSound(
                        null,
                        this.beamStart.x,
                        this.beamStart.y,
                        this.beamStart.z,
                        beamSound,
                        this.ker.getSoundSource(),
                        2.0F,
                        0.9F + this.level.random.nextFloat() * 0.2F
                     );
               }

               KerAttackUtil.sendVfx(KerAttackVfxS2CPacket.beam(this.beamStart, this.beamEnd, 30, 1.0F, this.level.random.nextLong()));

               for (int i = 1; i <= 3; i++) {
                  Vec3 torusCenter = this.beamStart.add(this.beamDir.scale((double)i));
                  KerAttackUtil.sendVfx(
                     KerAttackVfxS2CPacket.torus(torusCenter, torusCenter.add(this.beamDir), 30, 1.1F + (float)i * 0.18F, this.level.random.nextLong())
                  );
               }

               this.ker.setDeltaMovement(this.ker.getDeltaMovement().add(this.beamDir.scale(-0.55)).add(0.0, 0.08, 0.0));
               this.ker.hasImpulse = true;
               this.recoilTicks = 7;
            }

            if (this.leader && this.tick == 50) {
               Vec3 secondCenter = this.ker.position().add(0.0, (double)this.ker.getBbHeight() * 0.5, 0.0);
               SoundEvent absorb = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "absorbing"));
               if (absorb != null) {
                  this.level
                     .playSound(
                        null,
                        secondCenter.x,
                        secondCenter.y,
                        secondCenter.z,
                        absorb,
                        this.ker.getSoundSource(),
                        2.0F,
                        0.86F + this.level.random.nextFloat() * 0.18F
                     );
               }

               KerAttackUtil.sendVfx(KerAttackVfxS2CPacket.orb(secondCenter, 30, 2.35F, 1.0F, this.level.random.nextLong()));
            }

            if (this.leader && this.tick == 70) {
               this.lockedAim2 = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            }

            if (this.leader && this.tick == 80 && this.lockedAim2 != null) {
               this.beamStart2 = this.ker.position().add(0.0, (double)this.ker.getBbHeight() * 0.62, 0.0);
               Vec3 dirx = this.lockedAim2.subtract(this.beamStart2);
               if (dirx.lengthSqr() < 1.0E-6) {
                  dirx = this.ker.getViewVector(1.0F);
               }

               this.beamDir2 = dirx.normalize();
               this.beamEnd2 = this.beamStart2.add(this.beamDir2.scale(42.0));
               KerAbsorbBeamAttackManager.sendShakeNearby(this.level, this.beamStart2, 40, 1.55F);
               SoundEvent beamSound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "absorbingbeam"));
               if (beamSound != null) {
                  this.level
                     .playSound(
                        null,
                        this.beamStart2.x,
                        this.beamStart2.y,
                        this.beamStart2.z,
                        beamSound,
                        this.ker.getSoundSource(),
                        2.0F,
                        0.9F + this.level.random.nextFloat() * 0.2F
                     );
               }

               KerAttackUtil.sendVfx(KerAttackVfxS2CPacket.beam(this.beamStart2, this.beamEnd2, 30, 1.0F, this.level.random.nextLong()));

               for (int i = 1; i <= 3; i++) {
                  Vec3 torusCenter = this.beamStart2.add(this.beamDir2.scale((double)i));
                  KerAttackUtil.sendVfx(
                     KerAttackVfxS2CPacket.torus(torusCenter, torusCenter.add(this.beamDir2), 30, 1.1F + (float)i * 0.18F, this.level.random.nextLong())
                  );
               }

               this.ker.setDeltaMovement(this.ker.getDeltaMovement().add(this.beamDir2.scale(-0.55)).add(0.0, 0.08, 0.0));
               this.ker.hasImpulse = true;
               this.recoilTicks = Math.max(this.recoilTicks, 7);
            }

            if (this.tick >= 50 && this.tick < 90 && this.beamStart != null && this.beamEnd != null) {
               if (this.tick % 2 == 0) {
                  KerAttackUtil.applyBeamDamage(this.level, this.ker, this.beamStart, this.beamEnd, 1.0, 4.0F, true, false);
               }

               Vec3 tip = KerAttackUtil.traceBeamTip(this.level, this.ker, this.beamStart, this.beamEnd);
               this.level.explode(this.ker, tip.x, tip.y, tip.z, 2.0F, ExplosionInteraction.MOB);
            }

            if (this.leader && this.tick >= 80 && this.tick < 120 && this.beamStart2 != null && this.beamEnd2 != null) {
               if (this.tick % 2 == 0) {
                  KerAttackUtil.applyBeamDamage(this.level, this.ker, this.beamStart2, this.beamEnd2, 1.0, 4.0F, true, false);
               }

               Vec3 tip = KerAttackUtil.traceBeamTip(this.level, this.ker, this.beamStart2, this.beamEnd2);
               this.level.explode(this.ker, tip.x, tip.y, tip.z, 2.0F, ExplosionInteraction.MOB);
            }

            if (this.tick >= (this.leader ? 120 : 90)) {
               this.finish();
               return false;
            } else {
               return true;
            }
         } else {
            this.finish();
            return false;
         }
      }

      private LivingEntity getTarget() {
         Entity var2 = this.level.getEntity(this.targetId);
         return var2 instanceof LivingEntity ? (LivingEntity)var2 : null;
      }

      private void finish() {
         KerAttackCycleManager.finishAttack(this.ker, 4);
      }
   }
}
