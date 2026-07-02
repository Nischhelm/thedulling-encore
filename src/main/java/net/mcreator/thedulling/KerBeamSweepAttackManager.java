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
public final class KerBeamSweepAttackManager {
   private static final List<KerBeamSweepAttackManager.Instance> ACTIVE = new LinkedList<>();
   private static final int SMALL_SWEEP_TICKS = 55;
   private static final int CONVERGE_HOLD_TICKS = 15;
   private static final int BIG_SWEEP_TICKS = 35;
   private static final int TOTAL_ATTACK_TICKS = 105;
   private static final int LEADER_SMALL_SWEEP_TICKS = 38;
   private static final int LEADER_CONVERGE_HOLD_TICKS = 8;
   private static final int LEADER_BIG_SWEEP_TICKS = 25;
   private static final int LEADER_TOTAL_ATTACK_TICKS = 71;
   private static final double SCREEN_SHAKE_RANGE = 64.0;

   private static void sendShakeNearby(ServerLevel level, Vec3 pos, int ticks, float intensity) {
      double rangeSqr = 4096.0;

      for (ServerPlayer player : level.players()) {
         if (player.distanceToSqr(pos.x, pos.y, pos.z) <= rangeSqr) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(ticks, intensity));
         }
      }
   }

   private KerBeamSweepAttackManager() {
   }

   public static boolean start(KerEntity ker, LivingEntity target) {
      if (ker.level() instanceof ServerLevel level) {
         if (isActive(ker)) {
            return false;
         } else {
            ACTIVE.add(new KerBeamSweepAttackManager.Instance(level, ker, target));
            ker.beginManagedKerAttack(3, "flightcasting");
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

         for (KerBeamSweepAttackManager.Instance instance : ACTIVE) {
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
         Iterator<KerBeamSweepAttackManager.Instance> iterator = ACTIVE.iterator();

         while (iterator.hasNext()) {
            KerBeamSweepAttackManager.Instance instance = iterator.next();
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
      private final boolean leader;
      private final int smallSweepTicks;
      private final int convergeHoldTicks;
      private final int bigSweepTicks;
      private final int totalAttackTicks;
      private int tick = 0;
      private Vec3 lockedTarget = Vec3.ZERO;

      private Instance(ServerLevel level, KerEntity ker, LivingEntity target) {
         this.level = level;
         this.ker = ker;
         this.kerId = ker.getUUID();
         this.targetId = target.getUUID();
         this.lockedTarget = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         this.leader = ker instanceof KeresLeaderEntity;
         this.smallSweepTicks = this.leader ? 38 : 55;
         this.convergeHoldTicks = this.leader ? 8 : 15;
         this.bigSweepTicks = this.leader ? 25 : 35;
         this.totalAttackTicks = this.leader ? 71 : 105;
      }

      private boolean tick() {
         LivingEntity target = this.getTarget();
         if (this.ker != null && this.ker.isAlive() && target != null && target.isAlive()) {
            this.tick++;
            this.ker.tickManagedKerAttack(this.tick);
            this.ker.useCastingFlightAnim();
            Vec3 orb = this.orbPos();
            if (this.tick == 1) {
               this.lockedTarget = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
               SoundEvent charge = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "energycharge"));
               if (charge != null) {
                  this.level.playSound(null, orb.x, orb.y, orb.z, charge, this.ker.getSoundSource(), 1.35F, 0.9F + this.level.random.nextFloat() * 0.2F);
               }

               KerBeamSweepAttackManager.sendShakeNearby(this.level, orb, this.totalAttackTicks, this.leader ? 0.78F : 0.45F);
               KerAttackUtil.sendVfx(
                  KerAttackVfxS2CPacket.sweep(orb, this.lockedTarget, this.totalAttackTicks, this.leader ? 1.35F : 1.0F, this.level.random.nextLong())
               );
            }

            int bigSweepStart = this.smallSweepTicks + this.convergeHoldTicks;
            if (this.leader && this.tick == Math.max(1, bigSweepStart - 4)) {
               this.lockedTarget = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
            }

            if (this.tick % 2 == 0) {
               this.applyDamage(orb);
            }

            if (this.tick >= this.totalAttackTicks) {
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

      private Vec3 orbPos() {
         return this.ker.position().add(0.0, (double)this.ker.getBbHeight() + 1.25, 0.0);
      }

      private void applyDamage(Vec3 orb) {
         if (this.tick > this.smallSweepTicks) {
            int convergeStart = this.smallSweepTicks;
            int bigSweepStart = this.smallSweepTicks + this.convergeHoldTicks;
            if (this.tick > convergeStart && this.tick <= bigSweepStart) {
               Vec3 dir = new Vec3(0.0, 1.0, 0.0);
               KerAttackUtil.applyBeamDamage(
                  this.level, this.ker, orb, orb.add(dir.scale(this.leader ? 34.0 : 28.0)), this.leader ? 0.8 : 0.55, this.leader ? 4.0F : 3.0F, true, false
               );
            } else {
               if (this.tick > bigSweepStart) {
                  float raw = Math.min(1.0F, (float)(this.tick - bigSweepStart) / (float)this.bigSweepTicks);
                  float progress = smoothStep(raw);
                  Vec3 flat = this.lockedTarget.subtract(orb);
                  flat = new Vec3(flat.x, 0.0, flat.z);
                  if (flat.lengthSqr() < 1.0E-6) {
                     flat = this.ker.getViewVector(1.0F);
                  }

                  flat = flat.normalize();
                  double theta = Math.PI * (double)progress;
                  double horizontal = Math.sin(theta);
                  double y = Math.cos(theta);
                  Vec3 dir = new Vec3(flat.x * horizontal, y, flat.z * horizontal).normalize();
                  KerAttackUtil.applyBeamDamage(
                     this.level,
                     this.ker,
                     orb,
                     orb.add(dir.scale(this.leader ? 44.0 : 36.0)),
                     this.leader ? 1.35 : 0.85,
                     this.leader ? 5.5F : 4.0F,
                     true,
                     false
                  );
               }
            }
         } else {
            float raw = (float)this.tick / (float)this.smallSweepTicks;
            float progress = smoothStep(raw);
            double theta = Math.PI * (double)progress;

            for (int i = 0; i < 8; i++) {
               double yaw = (Math.PI * 2) * ((double)i / 8.0);
               double horizontal = Math.sin(theta);
               double y = -Math.cos(theta);
               Vec3 dir = new Vec3(Math.cos(yaw) * horizontal, y, Math.sin(yaw) * horizontal).normalize();
               KerAttackUtil.applyBeamDamage(this.level, this.ker, orb, orb.add(dir.scale(32.0)), 0.35, 2.0F, true, false);
            }
         }
      }

      private static float smoothStep(float t) {
         t = Math.max(0.0F, Math.min(1.0F, t));
         return t * t * (3.0F - 2.0F * t);
      }

      private void finish() {
         KerAttackCycleManager.finishAttack(this.ker, 3);
      }
   }
}
