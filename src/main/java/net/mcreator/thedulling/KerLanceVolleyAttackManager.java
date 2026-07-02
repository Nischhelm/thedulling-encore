package net.mcreator.thedulling;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.KerEntity;
import net.mcreator.thedulling.entity.KeresLanceEntity;
import net.mcreator.thedulling.entity.KeresLeaderEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class KerLanceVolleyAttackManager {
   private static final List<KerLanceVolleyAttackManager.Instance> ACTIVE = new LinkedList<>();

   private KerLanceVolleyAttackManager() {
   }

   public static boolean start(KerEntity ker, LivingEntity target) {
      if (ker.level() instanceof ServerLevel level) {
         if (isActive(ker)) {
            return false;
         } else {
            ACTIVE.add(new KerLanceVolleyAttackManager.Instance(level, ker, target));
            ker.beginManagedKerAttack(1, "flightcasting");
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

         for (KerLanceVolleyAttackManager.Instance instance : ACTIVE) {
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
         Iterator<KerLanceVolleyAttackManager.Instance> iterator = ACTIVE.iterator();

         while (iterator.hasNext()) {
            KerLanceVolleyAttackManager.Instance instance = iterator.next();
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
      private static final int MAX_LANCES = 5;
      private final Vec3[] starts = new Vec3[5];
      private final Vec3[] hovers = new Vec3[5];
      private final boolean[] spawned = new boolean[5];
      private boolean positionsPrepared = false;

      private Instance(ServerLevel level, KerEntity ker, LivingEntity target) {
         this.level = level;
         this.ker = ker;
         this.kerId = ker.getUUID();
         this.targetId = target.getUUID();
      }

      private boolean tick() {
         LivingEntity target = this.getTarget();
         if (this.ker != null && this.ker.isAlive() && target != null && target.isAlive()) {
            this.tick++;
            this.ker.tickManagedKerAttack(this.tick);
            this.ker.useCastingFlightAnim();
            if (!this.positionsPrepared) {
               this.prepareLancePositions();
               this.positionsPrepared = true;
            }

            int count = this.lanceCount();

            for (int i = 0; i < count; i++) {
               int spawnTick = 1 + i * 4;
               if (this.tick == spawnTick) {
                  this.spawnVolleyLance(i, target, spawnTick);
               }
            }

            int endTick = this.isLeader() ? 125 : 100;
            if (this.tick >= endTick) {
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

      private void prepareLancePositions() {
         Vec3 back = this.ker.getViewVector(1.0F).normalize().scale(-2.6);
         Vec3 right = new Vec3(-back.z, 0.0, back.x);
         if (right.lengthSqr() < 1.0E-6) {
            right = new Vec3(1.0, 0.0, 0.0);
         }

         right = right.normalize();
         Vec3 base = this.ker.position().add(back).add(0.0, (double)this.ker.getBbHeight() + 1.0, 0.0);
         this.starts[0] = base.add(0.0, -1.2, 0.0);
         this.starts[1] = base.add(right.scale(1.25)).add(0.0, -2.15, 0.0);
         this.starts[2] = base.add(right.scale(-1.25)).add(0.0, -2.15, 0.0);
         this.starts[3] = base.add(right.scale(2.45)).add(0.0, -3.05, 0.0);
         this.starts[4] = base.add(right.scale(-2.45)).add(0.0, -3.05, 0.0);
         this.hovers[0] = base.add(0.0, 1.55, 0.0);
         this.hovers[1] = base.add(right.scale(1.85)).add(0.0, 0.1, 0.0);
         this.hovers[2] = base.add(right.scale(-1.85)).add(0.0, 0.1, 0.0);
         this.hovers[3] = base.add(right.scale(3.05)).add(0.0, -0.85, 0.0);
         this.hovers[4] = base.add(right.scale(-3.05)).add(0.0, -0.85, 0.0);
      }

      private boolean isLeader() {
         return this.ker instanceof KeresLeaderEntity;
      }

      private int lanceCount() {
         return this.isLeader() ? 5 : 3;
      }

      private void spawnVolleyLance(int index, LivingEntity target, int spawnTick) {
         if (!this.spawned[index]) {
            if (this.starts[index] != null && this.hovers[index] != null) {
               this.spawned[index] = true;
               KeresLanceEntity lance = new KeresLanceEntity((EntityType<? extends KeresLanceEntity>)ThedullingModEntities.KERES_LANCE.get(), this.level);
               int absoluteCaptureTick = 25 + index * 10;
               int absoluteThrowTick = 30 + index * 10;
               int localCaptureTick = Math.max(1, absoluteCaptureTick - spawnTick);
               int localThrowTick = Math.max(localCaptureTick + 1, absoluteThrowTick - spawnTick);
               lance.initVolley(this.ker, target, index, this.starts[index], this.hovers[index], localCaptureTick, localThrowTick);
               this.level.addFreshEntity(lance);
               this.playLanceCast(this.starts[index]);
            }
         }
      }

      private void playLanceCast(Vec3 pos) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "lancecast"));
         if (sound != null) {
            this.level.playSound(null, pos.x, pos.y, pos.z, sound, this.ker.getSoundSource(), 2.0F, 0.92F + this.level.random.nextFloat() * 0.16F);
         }
      }

      private void finish() {
         KerAttackCycleManager.finishAttack(this.ker, 1);
      }
   }
}
