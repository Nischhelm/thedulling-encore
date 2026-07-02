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
public final class KerOverheadLanceAttackManager {
   private static final List<KerOverheadLanceAttackManager.Instance> ACTIVE = new LinkedList<>();

   private KerOverheadLanceAttackManager() {
   }

   public static boolean start(KerEntity ker, LivingEntity target) {
      if (ker.level() instanceof ServerLevel level) {
         if (isActive(ker)) {
            return false;
         } else {
            ACTIVE.add(new KerOverheadLanceAttackManager.Instance(level, ker, target));
            ker.beginManagedKerAttack(2, "flightsmug");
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

         for (KerOverheadLanceAttackManager.Instance instance : ACTIVE) {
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
         Iterator<KerOverheadLanceAttackManager.Instance> iterator = ACTIVE.iterator();

         while (iterator.hasNext()) {
            KerOverheadLanceAttackManager.Instance instance = iterator.next();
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
      private static final int MAX_SMALL = 4;
      private static final int MAX_LARGE = 2;
      private final Vec3[] smallLocked = new Vec3[4];
      private final Vec3[] largeLocked = new Vec3[2];
      private final boolean[] smallSpawned = new boolean[4];
      private final boolean[] largeSpawned = new boolean[2];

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
            this.ker.useSmugFlightAnim();
            if (this.isLeader()) {
               this.tickLeaderPattern(target);
            } else {
               this.tickNormalPattern(target);
            }

            int endTick = this.isLeader() ? 130 : 100;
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

      private Vec3 targetCenter(LivingEntity target) {
         return target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
      }

      private boolean isLeader() {
         return this.ker instanceof KeresLeaderEntity;
      }

      private void tickNormalPattern(LivingEntity target) {
         if (this.tick == 15) {
            this.smallLocked[0] = this.targetCenter(target);
         }

         if (this.tick == 20 && !this.smallSpawned[0]) {
            this.spawnOverhead(this.smallLocked[0], false);
            this.smallSpawned[0] = true;
         }

         if (this.tick == 25) {
            this.smallLocked[1] = this.targetCenter(target);
         }

         if (this.tick == 30 && !this.smallSpawned[1]) {
            this.spawnOverhead(this.smallLocked[1], false);
            this.smallSpawned[1] = true;
         }

         if (this.tick == 30) {
            this.largeLocked[0] = this.targetCenter(target);
         }

         if (this.tick == 40 && !this.largeSpawned[0]) {
            this.spawnOverhead(this.largeLocked[0], true);
            this.largeSpawned[0] = true;
         }
      }

      private void tickLeaderPattern(LivingEntity target) {
         for (int i = 0; i < 4; i++) {
            int lockTick = 12 + i * 6;
            int spawnTick = 18 + i * 6;
            if (this.tick == lockTick) {
               this.smallLocked[i] = this.targetCenter(target).add(this.smallOffset(i));
            }

            if (this.tick == spawnTick && !this.smallSpawned[i]) {
               this.spawnOverhead(this.smallLocked[i], false);
               this.smallSpawned[i] = true;
            }
         }

         for (int i = 0; i < 2; i++) {
            int lockTickx = 38 + i * 10;
            int spawnTickx = 46 + i * 10;
            if (this.tick == lockTickx) {
               this.largeLocked[i] = this.targetCenter(target).add(this.largeOffset(i));
            }

            if (this.tick == spawnTickx && !this.largeSpawned[i]) {
               this.spawnOverhead(this.largeLocked[i], true);
               this.largeSpawned[i] = true;
            }
         }
      }

      private Vec3 smallOffset(int index) {
         return switch (index) {
            case 0 -> new Vec3(2.4, 0.0, 0.0);
            case 1 -> new Vec3(-2.4, 0.0, 0.0);
            case 2 -> new Vec3(0.0, 0.0, 2.4);
            default -> new Vec3(0.0, 0.0, -2.4);
         };
      }

      private Vec3 largeOffset(int index) {
         return index == 0 ? new Vec3(3.2, 0.0, 3.2) : new Vec3(-3.2, 0.0, -3.2);
      }

      private void spawnOverhead(Vec3 impact, boolean large) {
         if (impact != null) {
            KeresLanceEntity lance = new KeresLanceEntity((EntityType<? extends KeresLanceEntity>)ThedullingModEntities.KERES_LANCE.get(), this.level);
            lance.initOverhead(this.ker, this.getTarget(), impact, large);
            this.level.addFreshEntity(lance);
            double height = large ? 8.5 : 6.0;
            this.playLanceCast(impact.add(0.0, height, 0.0));
         }
      }

      private void playLanceCast(Vec3 pos) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "lancecast"));
         if (sound != null) {
            this.level.playSound(null, pos.x, pos.y, pos.z, sound, this.ker.getSoundSource(), 2.0F, 0.92F + this.level.random.nextFloat() * 0.16F);
         }
      }

      private void finish() {
         KerAttackCycleManager.finishAttack(this.ker, 2);
      }
   }
}
