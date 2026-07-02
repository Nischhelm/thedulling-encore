package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.mcreator.thedulling.network.SpawnCrossBeamS2CPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PacketDistributor.TargetPoint;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class CrossBeamManager {
   private static final Map<ResourceKey<Level>, List<CrossBeamManager.ActiveCrossBeam>> ACTIVE = new HashMap<>();

   public static void start(ServerLevel level, Entity owner, Vec3 frozenTargetPoint, CrossBeamManager.Settings settings) {
      if (level != null && frozenTargetPoint != null && settings != null) {
         CrossBeamManager.Settings s = settings.copy().sanitize();
         CrossBeamManager.ActiveCrossBeam beam = new CrossBeamManager.ActiveCrossBeam(owner, frozenTargetPoint, s);
         ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(beam);
         DullingNetwork.CHANNEL
            .send(
               PacketDistributor.NEAR
                  .with(() -> new TargetPoint(frozenTargetPoint.x, frozenTargetPoint.y, frozenTargetPoint.z, s.viewDistance, level.dimension())),
               new SpawnCrossBeamS2CPacket(
                  owner != null ? owner.getId() : -1,
                  frozenTargetPoint.x,
                  frozenTargetPoint.y,
                  frozenTargetPoint.z,
                  s.sphereYOffset,
                  s.sphereRadius,
                  s.beamRange,
                  s.beamRadius,
                  s.fadeInTicks,
                  s.beamIntroTicks,
                  s.sweepTicks,
                  s.fadeOutTicks
               )
            );
      }
   }

   @SubscribeEvent
   public static void onServerTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            List<CrossBeamManager.ActiveCrossBeam> list = ACTIVE.get(level.dimension());
            if (list != null && !list.isEmpty()) {
               Iterator<CrossBeamManager.ActiveCrossBeam> it = list.iterator();

               while (it.hasNext()) {
                  CrossBeamManager.ActiveCrossBeam active = it.next();
                  if (!active.soundPlayed && active.age == active.settings.fadeInTicks) {
                     playCrossBeamSound(level, active);
                     active.soundPlayed = true;
                  }

                  if (!active.exploded && active.age == active.settings.fadeInTicks + active.settings.beamIntroTicks + active.settings.sweepTicks) {
                     triggerExplosion(level, active);
                     active.exploded = true;
                  }

                  active.age++;
                  if (active.age >= active.settings.totalTicks()) {
                     it.remove();
                  }
               }

               if (list.isEmpty()) {
                  ACTIVE.remove(level.dimension());
               }
            }
         }
      }
   }

   private static void playCrossBeamSound(ServerLevel level, CrossBeamManager.ActiveCrossBeam active) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "crossbeam"));
      if (sound != null) {
         Vec3 anchor = active.owner != null ? active.owner.position() : active.frozenTargetPoint;
         level.playSound(null, anchor.x, anchor.y, anchor.z, sound, SoundSource.HOSTILE, 1.5F, 0.95F + level.random.nextFloat() * 0.1F);
      }
   }

   private static void triggerExplosion(ServerLevel level, CrossBeamManager.ActiveCrossBeam active) {
      level.explode(
         active.owner,
         active.frozenTargetPoint.x,
         active.frozenTargetPoint.y,
         active.frozenTargetPoint.z,
         active.settings.explosionPower,
         ExplosionInteraction.MOB
      );
   }

   private static class ActiveCrossBeam {
      private final Entity owner;
      private final Vec3 frozenTargetPoint;
      private final CrossBeamManager.Settings settings;
      private int age = 0;
      private boolean soundPlayed = false;
      private boolean exploded = false;

      private ActiveCrossBeam(Entity owner, Vec3 frozenTargetPoint, CrossBeamManager.Settings settings) {
         this.owner = owner;
         this.frozenTargetPoint = frozenTargetPoint;
         this.settings = settings;
      }
   }

   public static class Settings {
      private double sphereYOffset = 4.0;
      private double sphereRadius = 1.0;
      private double beamRange = 12.0;
      private double beamRadius = 0.25;
      private int fadeInTicks = 10;
      private int beamIntroTicks = 5;
      private int sweepTicks = 30;
      private int fadeOutTicks = 5;
      private float explosionPower = 3.0F;
      private double viewDistance = 160.0;

      public CrossBeamManager.Settings sphereYOffset(double value) {
         this.sphereYOffset = value;
         return this;
      }

      public CrossBeamManager.Settings sphereRadius(double value) {
         this.sphereRadius = value;
         return this;
      }

      public CrossBeamManager.Settings beamRange(double value) {
         this.beamRange = value;
         return this;
      }

      public CrossBeamManager.Settings beamRadius(double value) {
         this.beamRadius = value;
         return this;
      }

      public CrossBeamManager.Settings fadeInTicks(int value) {
         this.fadeInTicks = value;
         return this;
      }

      public CrossBeamManager.Settings beamIntroTicks(int value) {
         this.beamIntroTicks = value;
         return this;
      }

      public CrossBeamManager.Settings sweepTicks(int value) {
         this.sweepTicks = value;
         return this;
      }

      public CrossBeamManager.Settings fadeOutTicks(int value) {
         this.fadeOutTicks = value;
         return this;
      }

      public CrossBeamManager.Settings explosionPower(float value) {
         this.explosionPower = value;
         return this;
      }

      public CrossBeamManager.Settings viewDistance(double value) {
         this.viewDistance = value;
         return this;
      }

      private int totalTicks() {
         return this.fadeInTicks + this.beamIntroTicks + this.sweepTicks + this.fadeOutTicks;
      }

      private CrossBeamManager.Settings sanitize() {
         this.sphereYOffset = Math.max(0.0, this.sphereYOffset);
         this.sphereRadius = Math.max(0.05, this.sphereRadius);
         this.beamRange = Math.max(0.25, this.beamRange);
         this.beamRadius = Math.max(0.03, this.beamRadius);
         this.fadeInTicks = Math.max(1, this.fadeInTicks);
         this.beamIntroTicks = Math.max(1, this.beamIntroTicks);
         this.sweepTicks = Math.max(1, this.sweepTicks);
         this.fadeOutTicks = Math.max(1, this.fadeOutTicks);
         this.explosionPower = Math.max(0.0F, this.explosionPower);
         this.viewDistance = Math.max(16.0, this.viewDistance);
         return this;
      }

      private CrossBeamManager.Settings copy() {
         CrossBeamManager.Settings s = new CrossBeamManager.Settings();
         s.sphereYOffset = this.sphereYOffset;
         s.sphereRadius = this.sphereRadius;
         s.beamRange = this.beamRange;
         s.beamRadius = this.beamRadius;
         s.fadeInTicks = this.fadeInTicks;
         s.beamIntroTicks = this.beamIntroTicks;
         s.sweepTicks = this.sweepTicks;
         s.fadeOutTicks = this.fadeOutTicks;
         s.explosionPower = this.explosionPower;
         s.viewDistance = this.viewDistance;
         return s;
      }
   }
}
