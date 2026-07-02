package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.network.SpawnColossusLaserS2CPacket;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ColossusLaserManager {
   private static final TagKey<EntityType<?>> ANGELIMMUNE_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelimmune"));
   private static final ResourceKey<DamageType> ANGELIC_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelic_damage")
   );
   public static final int ORB_INTRO_TICKS = 5;
   public static final int ORB_OUTRO_TICKS = 5;
   public static final int BEAM_FADE_TICKS = 5;
   private static final float DAMAGE_PER_PULSE = 4.0F;
   private static final double BEAM_RADIUS = 0.375;
   private static final Map<ResourceKey<Level>, List<ColossusLaserManager.LaserInstance>> ACTIVE = new HashMap<>();

   private ColossusLaserManager() {
   }

   public static void start(ServerLevel level, LivingEntity owner, Vec3 ownerOffset, Vec3 lockedTargetPos, int durationTicks, double maxRange) {
      if (level != null && owner != null && lockedTargetPos != null && durationTicks > 0 && !(maxRange <= 0.0)) {
         ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>())
            .add(new ColossusLaserManager.LaserInstance(owner.getUUID(), ownerOffset, lockedTargetPos, durationTicks, maxRange, level.getGameTime()));
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "energycharge"));
         if (sound != null) {
            level.playSound(null, owner.blockPosition(), sound, SoundSource.HOSTILE, 4.0F, 1.45F + level.random.nextFloat() * 0.05F);
         }

         DullingNetwork.CHANNEL
            .send(
               PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> owner),
               new SpawnColossusLaserS2CPacket(
                  owner.getId(),
                  ownerOffset.x,
                  ownerOffset.y,
                  ownerOffset.z,
                  lockedTargetPos.x,
                  lockedTargetPos.y,
                  lockedTargetPos.z,
                  durationTicks,
                  (float)maxRange
               )
            );
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         List<ColossusLaserManager.LaserInstance> lasers = ACTIVE.get(level.dimension());
         if (lasers != null && !lasers.isEmpty()) {
            Iterator<ColossusLaserManager.LaserInstance> it = lasers.iterator();

            while (it.hasNext()) {
               ColossusLaserManager.LaserInstance laser = it.next();
               if (!tickLaser(level, laser)) {
                  it.remove();
               }
            }

            if (lasers.isEmpty()) {
               ACTIVE.remove(level.dimension());
            }
         }
      }
   }

   private static boolean tickLaser(ServerLevel level, ColossusLaserManager.LaserInstance laser) {
      if (level.getEntity(laser.ownerUuid) instanceof LivingEntity owner && owner.isAlive() && !owner.isRemoved()) {
         int age = (int)(level.getGameTime() - laser.startTick);
         if (age >= laser.durationTicks) {
            return false;
         }

         if (age < 5) {
            return true;
         }

         if (age >= laser.durationTicks - 5) {
            return true;
         }

         if ((age & 1) != 0) {
            return true;
         }

         Vec3 origin = owner.position().add(laser.ownerOffset);
         float progress = laser.durationTicks <= 1 ? 1.0F : Mth.clamp((float)age / (float)(laser.durationTicks - 1), 0.0F, 1.0F);
         Vec3 direction = computeSweepDirection(origin, laser.lockedTargetPos, progress, owner.getLookAngle());
         applyBeamDamage(level, owner, origin, direction, laser.maxRange);
         return true;
      }

      return false;
   }

   private static void applyBeamDamage(ServerLevel level, LivingEntity owner, Vec3 origin, Vec3 direction, double maxRange) {
      Vec3 end = origin.add(direction.scale(maxRange));
      AABB beamBox = new AABB(origin, end).inflate(1.375);

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class, beamBox, e -> e != null && e.isAlive() && !e.isRemoved() && e != owner && !e.getType().is(ANGELIMMUNE_TAG)
      )) {
         if (target.getBoundingBox().inflate(0.375).clip(origin, end).isPresent()) {
            target.hurt(angelicDamage(level, owner), 4.0F);
         }
      }
   }

   private static DamageSource angelicDamage(ServerLevel level, LivingEntity owner) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ANGELIC_DAMAGE), owner);
   }

   public static Vec3 computeSweepDirection(Vec3 origin, Vec3 lockedTargetPos, float progress, Vec3 fallbackLook) {
      Vec3 horizontal = lockedTargetPos.subtract(origin);
      horizontal = new Vec3(horizontal.x, 0.0, horizontal.z);
      if (horizontal.lengthSqr() < 1.0E-6) {
         Vec3 fallback = fallbackLook == null ? new Vec3(0.0, 0.0, 1.0) : fallbackLook;
         horizontal = new Vec3(fallback.x, 0.0, fallback.z);
         if (horizontal.lengthSqr() < 1.0E-6) {
            horizontal = new Vec3(0.0, 0.0, 1.0);
         }
      }

      horizontal = horizontal.normalize();
      double angleRad = Math.toRadians(-90.0 + 180.0 * (double)Mth.clamp(progress, 0.0F, 1.0F));
      double cos = Math.cos(angleRad);
      double sin = Math.sin(angleRad);
      return new Vec3(horizontal.x * cos, sin, horizontal.z * cos).normalize();
   }

   private static final class LaserInstance {
      final UUID ownerUuid;
      final Vec3 ownerOffset;
      final Vec3 lockedTargetPos;
      final int durationTicks;
      final double maxRange;
      final long startTick;

      LaserInstance(UUID ownerUuid, Vec3 ownerOffset, Vec3 lockedTargetPos, int durationTicks, double maxRange, long startTick) {
         this.ownerUuid = ownerUuid;
         this.ownerOffset = ownerOffset;
         this.lockedTargetPos = lockedTargetPos;
         this.durationTicks = durationTicks;
         this.maxRange = maxRange;
         this.startTick = startTick;
      }
   }
}
