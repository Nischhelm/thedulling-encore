package net.mcreator.thedulling;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.DarkLanceEntity;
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
public final class DarkLanceVolleyAttackManager {
   private static final List<DarkLanceVolleyAttackManager.Instance> ACTIVE = new LinkedList<>();

   private DarkLanceVolleyAttackManager() {
   }

   public static boolean start(LivingEntity caster, LivingEntity target) {
      if (caster != null && target != null) {
         if (caster.level() instanceof ServerLevel level) {
            if (!caster.isAlive() || !target.isAlive()) {
               return false;
            } else if (isActive(caster)) {
               return false;
            } else {
               ACTIVE.add(new DarkLanceVolleyAttackManager.Instance(level, caster, target));
               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isActive(LivingEntity caster) {
      if (caster == null) {
         return false;
      } else {
         UUID id = caster.getUUID();

         for (DarkLanceVolleyAttackManager.Instance instance : ACTIVE) {
            if (instance.casterId.equals(id)) {
               return true;
            }
         }

         return false;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE.isEmpty()) {
         Iterator<DarkLanceVolleyAttackManager.Instance> iterator = ACTIVE.iterator();

         while (iterator.hasNext()) {
            DarkLanceVolleyAttackManager.Instance instance = iterator.next();
            if (!instance.tick()) {
               iterator.remove();
            }
         }
      }
   }

   private static final class Instance {
      private static final int LANCE_COUNT = 9;
      private final ServerLevel level;
      private final UUID casterId;
      private final UUID targetId;
      private int tick = 0;
      private boolean positionsPrepared = false;
      private boolean spawned = false;
      private final Vec3[] starts = new Vec3[9];
      private final Vec3[] hovers = new Vec3[9];

      private Instance(ServerLevel level, LivingEntity caster, LivingEntity target) {
         this.level = level;
         this.casterId = caster.getUUID();
         this.targetId = target.getUUID();
      }

      private boolean tick() {
         LivingEntity caster = this.getCaster();
         LivingEntity target = this.getTarget();
         if (caster != null && caster.isAlive() && target != null && target.isAlive()) {
            this.tick++;
            if (!this.positionsPrepared) {
               this.prepareLancePositions(caster, target);
               this.positionsPrepared = true;
            }

            if (!this.spawned && this.tick == 1) {
               this.spawnAllLances(caster, target);
               this.spawned = true;
            }

            return this.tick < 150;
         } else {
            return false;
         }
      }

      private LivingEntity getCaster() {
         Entity var2 = this.level.getEntity(this.casterId);
         return var2 instanceof LivingEntity ? (LivingEntity)var2 : null;
      }

      private LivingEntity getTarget() {
         Entity var2 = this.level.getEntity(this.targetId);
         return var2 instanceof LivingEntity ? (LivingEntity)var2 : null;
      }

      private void prepareLancePositions(LivingEntity caster, LivingEntity target) {
         Vec3 casterCenter = caster.position().add(0.0, (double)caster.getBbHeight() + 0.35, 0.0);
         Vec3 targetCenter = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 forward = targetCenter.subtract(casterCenter);
         forward = new Vec3(forward.x, 0.0, forward.z);
         if (forward.lengthSqr() < 1.0E-6) {
            forward = caster.getViewVector(1.0F);
            forward = new Vec3(forward.x, 0.0, forward.z);
         }

         if (forward.lengthSqr() < 1.0E-6) {
            forward = new Vec3(0.0, 0.0, 1.0);
         }

         forward = forward.normalize();
         Vec3 back = forward.scale(-1.0);
         Vec3 right = new Vec3(forward.z, 0.0, -forward.x).normalize();
         double arcRadius = 5.15;
         double baseHeight = (double)caster.getBbHeight() + 2.25;

         for (int i = 0; i < 9; i++) {
            double u = (double)i / 8.0;
            double angle = Math.toRadians(-80.0 + 160.0 * u);
            Vec3 horizontal = back.scale(Math.cos(angle) * arcRadius).add(right.scale(Math.sin(angle) * arcRadius));
            double arch = Math.sin(Math.PI * u);
            double yHover = baseHeight + 1.55 + arch * 1.35;
            Vec3 hover = caster.position().add(horizontal).add(0.0, yHover, 0.0);
            Vec3 start = hover.add(0.0, -2.65, 0.0);
            this.starts[i] = start;
            this.hovers[i] = hover;
         }
      }

      private void spawnAllLances(LivingEntity caster, LivingEntity target) {
         for (int i = 0; i < 9; i++) {
            if (this.starts[i] != null && this.hovers[i] != null) {
               DarkLanceEntity lance = new DarkLanceEntity((EntityType<? extends DarkLanceEntity>)ThedullingModEntities.DARK_LANCE.get(), this.level);
               int captureTick = 32 + i * 5;
               int throwTick = 42 + i * 7;
               lance.initDarkVolley(caster, target, i, this.starts[i], this.hovers[i], captureTick, throwTick);
               this.level.addFreshEntity(lance);
               this.playLanceCast(this.starts[i], caster, i);
            }
         }
      }

      private void playLanceCast(Vec3 pos, LivingEntity caster, int index) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "lancecast"));
         if (sound != null) {
            this.level
               .playSound(
                  null, pos.x, pos.y, pos.z, sound, caster.getSoundSource(), 1.65F, 0.72F + (float)index * 0.015F + this.level.random.nextFloat() * 0.08F
               );
         }
      }
   }
}
