package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ArmoredDeepwraithReplacementEvents {
   private static final ResourceLocation ARMORED_DEEPWRAITH_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "armored_deepwraith");
   private static final ResourceLocation DEEPWRAITH_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "deepwraith");
   private static final int MAX_REPLACEMENTS_PER_TICK = 8;
   private static final int MAX_REQUEUE_ATTEMPTS = 40;
   private static final Queue<ArmoredDeepwraithReplacementEvents.PendingReplacement> PENDING = new ArrayDeque<>();

   @SubscribeEvent
   public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
      Entity entity = event.getEntity();
      if (event.getLevel() instanceof ServerLevel serverLevel) {
         if (isArmoredDeepwraith(entity)) {
            event.setCanceled(true);
            queueReplacement(serverLevel, entity, false);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      Entity entity = event.getEntity();
      if (entity.level() instanceof ServerLevel serverLevel) {
         if (isArmoredDeepwraith(entity)) {
            queueReplacement(serverLevel, entity, false);
            entity.discard();
         }
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!PENDING.isEmpty()) {
            int processed = 0;
            int initialSize = PENDING.size();

            while (processed < 8 && processed < initialSize && !PENDING.isEmpty()) {
               processed++;
               ArmoredDeepwraithReplacementEvents.PendingReplacement pending = PENDING.poll();
               if (pending != null && pending.level != null && !pending.level.isClientSide() && !trySpawnReplacement(pending) && pending.attempts < 40) {
                  pending.attempts++;
                  PENDING.add(pending);
               }
            }
         }
      }
   }

   private static boolean isArmoredDeepwraith(Entity entity) {
      if (entity == null) {
         return false;
      } else {
         ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
         return ARMORED_DEEPWRAITH_ID.equals(id);
      }
   }

   private static void queueReplacement(ServerLevel serverLevel, Entity oldEntity, boolean persistent) {
      if (serverLevel != null && oldEntity != null) {
         PENDING.add(
            new ArmoredDeepwraithReplacementEvents.PendingReplacement(
               serverLevel,
               oldEntity.getX(),
               oldEntity.getY(),
               oldEntity.getZ(),
               oldEntity.getYRot(),
               oldEntity.getXRot(),
               oldEntity.getDeltaMovement(),
               oldEntity.hasCustomName() ? oldEntity.getCustomName() : null,
               oldEntity.isCustomNameVisible(),
               persistent
            )
         );
      }
   }

   private static boolean trySpawnReplacement(ArmoredDeepwraithReplacementEvents.PendingReplacement pending) {
      ServerLevel serverLevel = pending.level;
      BlockPos pos = BlockPos.containing(pending.x, pending.y, pending.z);
      int chunkX = ChunkPos.getX(pos.asLong());
      int chunkZ = ChunkPos.getZ(pos.asLong());
      LevelChunk chunk = serverLevel.getChunkSource().getChunkNow(chunkX, chunkZ);
      if (chunk == null) {
         return false;
      } else {
         EntityType<?> replacementType = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(DEEPWRAITH_ID);
         if (replacementType == null) {
            return true;
         } else {
            Entity replacement = replacementType.create(serverLevel);
            if (replacement == null) {
               return true;
            } else {
               replacement.moveTo(pending.x, pending.y, pending.z, pending.yRot, pending.xRot);
               replacement.setDeltaMovement(pending.motion);
               if (pending.customName != null) {
                  replacement.setCustomName(pending.customName);
                  replacement.setCustomNameVisible(pending.customNameVisible);
               }

               if (replacement instanceof Mob mob) {
                  DifficultyInstance difficulty = new DifficultyInstance(
                     serverLevel.getDifficulty(), serverLevel.getDayTime(), chunk.getInhabitedTime(), serverLevel.getMoonBrightness()
                  );
                  mob.finalizeSpawn(serverLevel, difficulty, MobSpawnType.CONVERSION, (SpawnGroupData)null, null);
               }

               serverLevel.addFreshEntity(replacement);
               return true;
            }
         }
      }
   }

   private static final class PendingReplacement {
      private final ServerLevel level;
      private final double x;
      private final double y;
      private final double z;
      private final float yRot;
      private final float xRot;
      private final Vec3 motion;
      private final Component customName;
      private final boolean customNameVisible;
      private final boolean persistent;
      private int attempts = 0;

      private PendingReplacement(
         ServerLevel level,
         double x,
         double y,
         double z,
         float yRot,
         float xRot,
         Vec3 motion,
         Component customName,
         boolean customNameVisible,
         boolean persistent
      ) {
         this.level = level;
         this.x = x;
         this.y = y;
         this.z = z;
         this.yRot = yRot;
         this.xRot = xRot;
         this.motion = motion;
         this.customName = customName;
         this.customNameVisible = customNameVisible;
         this.persistent = persistent;
      }
   }
}
