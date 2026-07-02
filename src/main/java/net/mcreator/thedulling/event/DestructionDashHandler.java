package net.mcreator.thedulling.event;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class DestructionDashHandler {
   private static final String KEY_ACTIVE = "DestructionDashActive";
   private static final String KEY_TICKS_LEFT = "DestructionDashTicksLeft";
   private static final String KEY_DIR_X = "DestructionDashDirX";
   private static final String KEY_DIR_Y = "DestructionDashDirY";
   private static final String KEY_DIR_Z = "DestructionDashDirZ";
   private static final String KEY_DASH_ID = "DestructionDashId";
   private static final String ENTITY_HIT_OWNER = "DestructionDashHitOwner";
   private static final String ENTITY_HIT_ID = "DestructionDashHitId";
   private static final int DASH_TICKS = 8;
   private static final double TOTAL_DISTANCE = 10.0;
   private static final double SPEED_PER_TICK = 1.25;
   private static final double EFFECT_RADIUS = 2.5;
   private static final double SAMPLE_STEP = 0.3;
   private static final float HIT_DAMAGE = 20.0F;
   private static final double LAUNCH_Y = 1.0;
   private static final float HEAL_PER_HIT = 2.0F;

   private DestructionDashHandler() {
   }

   public static void startDash(ServerPlayer player) {
      Vec3 look = player.getViewVector(1.0F);
      if (!(look.lengthSqr() < 1.0E-6)) {
         Vec3 dir = look.normalize();
         CompoundTag data = player.getPersistentData();
         int dashId = data.getInt("DestructionDashId") + 1;
         data.putBoolean("DestructionDashActive", true);
         data.putInt("DestructionDashTicksLeft", 8);
         data.putDouble("DestructionDashDirX", dir.x);
         data.putDouble("DestructionDashDirY", dir.y);
         data.putDouble("DestructionDashDirZ", dir.z);
         data.putInt("DestructionDashId", dashId);
         player.setDeltaMovement(Vec3.ZERO);
         player.hasImpulse = true;
         player.hurtMarked = true;
         player.fallDistance = 0.0F;
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.START) {
         if (event.player instanceof ServerPlayer player) {
            CompoundTag data = player.getPersistentData();
            if (data.getBoolean("DestructionDashActive")) {
               int ticksLeft = data.getInt("DestructionDashTicksLeft");
               if (ticksLeft <= 0) {
                  stopDash(player);
               } else {
                  Vec3 dir = new Vec3(data.getDouble("DestructionDashDirX"), data.getDouble("DestructionDashDirY"), data.getDouble("DestructionDashDirZ"));
                  if (dir.lengthSqr() < 1.0E-6) {
                     stopDash(player);
                  } else {
                     dir = dir.normalize();
                     Vec3 start = player.position();
                     Vec3 end = start.add(dir.scale(1.25));
                     int dashId = data.getInt("DestructionDashId");
                     applyDashSegment(player, start, end, dashId);
                     player.setDeltaMovement(dir.scale(1.25));
                     player.hasImpulse = true;
                     player.hurtMarked = true;
                     player.fallDistance = 0.0F;
                     if (--ticksLeft <= 0) {
                        stopDash(player);
                     } else {
                        data.putInt("DestructionDashTicksLeft", ticksLeft);
                     }
                  }
               }
            }
         }
      }
   }

   private static void stopDash(ServerPlayer player) {
      CompoundTag data = player.getPersistentData();
      data.putBoolean("DestructionDashActive", false);
      data.putInt("DestructionDashTicksLeft", 0);
      player.setDeltaMovement(Vec3.ZERO);
      player.hasImpulse = true;
      player.hurtMarked = true;
      player.fallDistance = 0.0F;
   }

   private static void applyDashSegment(ServerPlayer player, Vec3 start, Vec3 end, int dashId) {
      double segmentLength = start.distanceTo(end);
      int samples = Math.max(1, (int)Math.ceil(segmentLength / 0.3));

      for (int i = 0; i <= samples; i++) {
         double t = (double)i / (double)samples;
         Vec3 sample = start.lerp(end, t);
         breakBlocksAround(player.level(), sample, 2.5);
      }

      damageEntitiesAlongSegment(player, start, end, 2.5, dashId);
   }

   private static void breakBlocksAround(Level level, Vec3 center, double radius) {
      int minX = (int)Math.floor(center.x - radius);
      int maxX = (int)Math.floor(center.x + radius);
      int minY = (int)Math.floor(center.y - radius);
      int maxY = (int)Math.floor(center.y + radius);
      int minZ = (int)Math.floor(center.z - radius);
      int maxZ = (int)Math.floor(center.z + radius);
      double radiusSqr = radius * radius;

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               BlockPos pos = BlockPos.containing((double)x, (double)y, (double)z);
               if (level.isInWorldBounds(pos)) {
                  double dx = (double)x + 0.5 - center.x;
                  double dy = (double)y + 0.5 - center.y;
                  double dz = (double)z + 0.5 - center.z;
                  if (!(dx * dx + dy * dy + dz * dz > radiusSqr)) {
                     BlockState state = level.getBlockState(pos);
                     if (!state.isAir() && !(state.getDestroySpeed(level, pos) < 0.0F) && level.getBlockEntity(pos) == null) {
                        level.destroyBlock(pos, false);
                     }
                  }
               }
            }
         }
      }
   }

   private static void damageEntitiesAlongSegment(ServerPlayer player, Vec3 start, Vec3 end, double radius, int dashId) {
      Level level = player.level();
      UUID ownerId = player.getUUID();
      AABB broadPhase = new AABB(
            Math.min(start.x, end.x),
            Math.min(start.y, end.y),
            Math.min(start.z, end.z),
            Math.max(start.x, end.x),
            Math.max(start.y, end.y),
            Math.max(start.z, end.z)
         )
         .inflate(radius + 0.5);

      for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, broadPhase, e -> e.isAlive() && e != player)) {
         CompoundTag entityData = entity.getPersistentData();
         if (!entityData.hasUUID("DestructionDashHitOwner")
            || !ownerId.equals(entityData.getUUID("DestructionDashHitOwner"))
            || entityData.getInt("DestructionDashHitId") != dashId) {
            AABB inflatedHitbox = entity.getBoundingBox().inflate(radius);
            boolean intersects = inflatedHitbox.contains(start) || inflatedHitbox.contains(end) || inflatedHitbox.clip(start, end).isPresent();
            if (intersects && entity.hurt(level.damageSources().playerAttack(player), 20.0F)) {
               entityData.putUUID("DestructionDashHitOwner", ownerId);
               entityData.putInt("DestructionDashHitId", dashId);
               entity.setDeltaMovement(0.0, 1.0, 0.0);
               entity.hurtMarked = true;
               entity.fallDistance = 0.0F;
               player.heal(2.0F);
            }
         }
      }
   }
}
