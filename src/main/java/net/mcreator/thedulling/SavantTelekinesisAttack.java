package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.SavantEntity;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class SavantTelekinesisAttack {
   private static final int TRACK_TICKS = 40;
   private static final int LERP_TICKS = 10;
   private static final int MAX_BLOCKS_PER_CAST = 12;
   private static final Map<ResourceKey<Level>, Map<UUID, SavantTelekinesisAttack.LiftTask>> TASKS = new HashMap<>();
   private static final int PRESSURE_COOLDOWN_TICKS = 20;
   private static final int MAX_ACTIVE_PRESSURE_LIFTS = 2;
   private static final double PRESSURE_RANGE = 32.0;
   private static final Map<ResourceKey<Level>, Map<UUID, Integer>> PRESSURE_CD = new HashMap<>();

   private SavantTelekinesisAttack() {
   }

   public static void start(ServerLevel level, SavantEntity caster, List<? extends LivingEntity> targets) {
      if (level != null && caster != null && targets != null && !targets.isEmpty()) {
         int spawned = 0;

         for (LivingEntity target : targets) {
            if (spawned >= 12) {
               break;
            }

            if (target != null && target.isAlive()) {
               BlockPos liftPos = findLiftableBlockBelow(level, target, 12);
               if (liftPos != null) {
                  BlockState state = level.getBlockState(liftPos);
                  if (isLiftable(level, liftPos, state)) {
                     level.setBlock(liftPos, Blocks.AIR.defaultBlockState(), 3);
                     Entity display = createBlockDisplayFromState(level, state, liftPos);
                     if (display != null) {
                        level.addFreshEntity(display);
                        Vec3 startPos = display.position();
                        SavantTelekinesisAttack.LiftTask task = new SavantTelekinesisAttack.LiftTask(
                           display.getUUID(), caster.getUUID(), target.getUUID(), state, startPos, false
                        );
                        TASKS.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(display.getUUID(), task);
                        spawned++;
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel sl) {
            Map<UUID, SavantTelekinesisAttack.LiftTask> map = TASKS.get(sl.dimension());
            if (map != null && !map.isEmpty()) {
               Iterator<Entry<UUID, SavantTelekinesisAttack.LiftTask>> it = map.entrySet().iterator();

               while (it.hasNext()) {
                  SavantTelekinesisAttack.LiftTask task = it.next().getValue();
                  if (task.tick(sl)) {
                     it.remove();
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLevelUnload(Unload event) {
      if (event.getLevel() instanceof ServerLevel sl) {
         TASKS.remove(sl.dimension());
         PRESSURE_CD.remove(sl.dimension());
      }
   }

   private static Entity createBlockDisplayFromState(ServerLevel level, BlockState state, BlockPos fromPos) {
      CompoundTag tag = new CompoundTag();
      tag.putString("id", "minecraft:block_display");
      tag.put("block_state", NbtUtils.writeBlockState(state));
      tag.putInt("teleport_duration", 2);
      double x = (double)fromPos.getX();
      double y = (double)fromPos.getY();
      double z = (double)fromPos.getZ();
      return EntityType.loadEntityRecursive(tag, level, e -> {
         e.moveTo(x, y, z, 0.0F, 0.0F);
         return e;
      });
   }

   public static void tickTargetPressure(ServerLevel level, SavantEntity caster) {
      if (level != null && caster != null && caster.isAlive()) {
         if (!caster.level().isClientSide) {
            LivingEntity target = caster.getTarget();
            if (target != null && target.isAlive()) {
               if (!(caster.distanceToSqr(target) > 1024.0)) {
                  Map<UUID, Integer> cdMap = PRESSURE_CD.computeIfAbsent(level.dimension(), k -> new HashMap<>());
                  UUID casterId = caster.getUUID();
                  int cd = cdMap.getOrDefault(casterId, 0);
                  if (cd > 0) {
                     cdMap.put(casterId, cd - 1);
                  } else if (countActivePressureTasks(level, casterId) < 2) {
                     startPressureSingle(level, caster, target);
                     cdMap.put(casterId, 20);
                  }
               }
            }
         }
      }
   }

   private static int countActivePressureTasks(ServerLevel level, UUID casterId) {
      Map<UUID, SavantTelekinesisAttack.LiftTask> map = TASKS.get(level.dimension());
      if (map != null && !map.isEmpty()) {
         int count = 0;

         for (SavantTelekinesisAttack.LiftTask t : map.values()) {
            if (t.pressure && casterId.equals(t.casterId)) {
               count++;
            }
         }

         return count;
      } else {
         return 0;
      }
   }

   private static void startPressureSingle(ServerLevel level, SavantEntity caster, LivingEntity target) {
      BlockPos liftPos = findLiftableBlockBelow(level, target, 12);
      if (liftPos != null) {
         BlockState state = level.getBlockState(liftPos);
         if (isLiftable(level, liftPos, state)) {
            level.setBlock(liftPos, Blocks.AIR.defaultBlockState(), 3);
            Entity display = createBlockDisplayFromState(level, state, liftPos);
            if (display != null) {
               level.addFreshEntity(display);
               Vec3 startPos = display.position();
               SavantTelekinesisAttack.LiftTask task = new SavantTelekinesisAttack.LiftTask(
                  display.getUUID(), caster.getUUID(), target.getUUID(), state, startPos, true
               );
               TASKS.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(display.getUUID(), task);
            }
         }
      }
   }

   private static BlockPos findLiftableBlockBelow(ServerLevel level, LivingEntity target, int maxDown) {
      MutableBlockPos cur = target.blockPosition().mutable().move(Direction.DOWN);

      for (int i = 0; i < maxDown && cur.getY() > level.getMinBuildHeight(); i++) {
         BlockState state = level.getBlockState(cur);
         if (isLiftable(level, cur, state)) {
            return cur.immutable();
         }

         cur.move(Direction.DOWN);
      }

      return null;
   }

   private static boolean isLiftable(ServerLevel level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return false;
      } else if (!state.getFluidState().isEmpty()) {
         return false;
      } else if (state.getCollisionShape(level, pos).isEmpty()) {
         return false;
      } else if (state.getDestroySpeed(level, pos) < 0.0F) {
         return false;
      } else if (state.hasBlockEntity()) {
         return false;
      } else {
         BlockEntity be = level.getBlockEntity(pos);
         return be == null;
      }
   }

   private static final class LiftTask {
      private final UUID displayId;
      private final UUID casterId;
      private final UUID targetId;
      private final boolean pressure;
      private final BlockState blockState;
      private final Vec3 startPos;
      private int age = 0;

      LiftTask(UUID displayId, UUID casterId, UUID targetId, BlockState blockState, Vec3 startPos, boolean pressure) {
         this.displayId = displayId;
         this.casterId = casterId;
         this.targetId = targetId;
         this.blockState = blockState;
         this.startPos = startPos;
         this.pressure = pressure;
      }

      boolean tick(ServerLevel level) {
         Entity display = level.getEntity(this.displayId);
         if (display != null && display.isAlive()) {
            LivingEntity var10000;
            label28: {
               if (level.getEntity(this.targetId) instanceof LivingEntity le && le.isAlive()) {
                  var10000 = le;
                  break label28;
               }

               var10000 = null;
            }

            LivingEntity target = var10000;
            if (target == null) {
               this.release(level, display);
               return true;
            } else {
               double dx = target.getX() - 0.5;
               double dy = target.getY() + (double)target.getBbHeight() + 2.0;
               double dz = target.getZ() - 0.5;
               Vec3 desired = new Vec3(dx, dy, dz);
               Vec3 pos;
               if (this.age < 10) {
                  double tlerp = (double)(this.age + 1) / 10.0;
                  pos = this.startPos.lerp(desired, tlerp);
               } else {
                  pos = desired;
               }

               double jx = (level.random.nextDouble() - 0.5) * 0.1;
               double jy = (level.random.nextDouble() - 0.5) * 0.06;
               double jz = (level.random.nextDouble() - 0.5) * 0.1;
               Vec3 finalPos = pos.add(jx, jy, jz);
               display.teleportTo(finalPos.x, finalPos.y, finalPos.z);
               level.sendParticles(
                  (SimpleParticleType)ThedullingModParticleTypes.EYE.get(), finalPos.x + 0.5, finalPos.y + 0.5, finalPos.z + 0.5, 2, 0.25, 0.25, 0.25, 0.0
               );
               this.age++;
               if (this.age >= 40) {
                  this.release(level, display);
                  return true;
               } else {
                  return false;
               }
            }
         } else {
            return true;
         }
      }

      private void release(ServerLevel level, Entity display) {
         BlockPos spawnPos = BlockPos.containing(display.getX(), display.getY(), display.getZ());
         FallingBlockEntity falling = FallingBlockEntity.fall(level, spawnPos, this.blockState);
         falling.dropItem = false;
         falling.moveTo(display.getX() + 0.5, display.getY(), display.getZ() + 0.5, 0.0F, 0.0F);
         display.discard();
      }
   }
}
