package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.mcreator.thedulling.entity.QuasarBombEntity;
import net.mcreator.thedulling.entity.SkycallerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class SkycallerQuasarBombAttack implements SkycallerAttackManager.SkycallerAttack {
   private static final String ID = "quasar_bomb";
   private static final int RIP_TICKS = 60;
   private static final int SPIN_TICKS = 80;
   private static final int TOTAL_TICKS = 140;
   private static final int BLOCK_COUNT = 16;
   private static final int BOMB_SUMMON_DELAY = 10;
   private static final int BOMB_PULL_TICKS = 40;
   private static final double ORBIT_RADIUS = 4.0;
   private static final double ORBIT_SPEED = 0.16;
   private final SkycallerEntity mob;
   private int tick;
   private int nextRipIndex;
   private Vec3 lockedTargetPos;
   private UUID bombId;
   private boolean convergenceInitialized;
   private final List<BlockPos> plannedBlocks = new ArrayList<>();
   private final List<SkycallerQuasarBombAttack.RippedBlock> rippedBlocks = new ArrayList<>();

   public SkycallerQuasarBombAttack(SkycallerEntity mob) {
      this.mob = mob;
   }

   @Override
   public String getId() {
      return "quasar_bomb";
   }

   @Override
   public void start() {
      this.tick = 0;
      this.nextRipIndex = 0;
      this.bombId = null;
      this.convergenceInitialized = false;
      this.plannedBlocks.clear();
      this.rippedBlocks.clear();
      LivingEntity target = this.mob.getTarget();
      if (target != null) {
         this.lockedTargetPos = target.position();
      } else {
         this.lockedTargetPos = this.mob.position();
      }

      this.mob.setIdleAnimationName("castingidle");
      if (this.mob.level() instanceof ServerLevel level) {
         this.plannedBlocks.addAll(this.findBlocksToRip(level));
      }
   }

   @Override
   public void tick() {
      if (this.mob.level() instanceof ServerLevel level) {
         if (this.tick < 60) {
            this.tickRipPhase(level);
            this.tick++;
         } else {
            int spinTick = this.tick - 60;
            if (spinTick == 0) {
               this.mob.setIdleAnimationName("spinningidle");
            }

            if (spinTick < 80) {
               if (spinTick == 10) {
                  this.spawnBomb(level);
               }

               if (spinTick < 10) {
                  this.updateOrbitingDisplays(spinTick);
               } else if (spinTick < 50) {
                  this.updateConvergingDisplays(level, spinTick - 10);
               } else {
                  this.clearDisplays();
               }
            }

            this.tick++;
         }
      } else {
         this.tick++;
      }
   }

   @Override
   public void stop() {
      this.mob.resetIdleAnimationName();
      this.clearDisplays();
      this.bombId = null;
   }

   @Override
   public boolean isFinished() {
      return this.tick >= 140;
   }

   private void tickRipPhase(ServerLevel level) {
      for (int desiredRippedCount = Math.min(16, (this.tick + 1) * 16 / 60);
         this.rippedBlocks.size() < desiredRippedCount && this.nextRipIndex < this.plannedBlocks.size();
         this.nextRipIndex++
      ) {
         this.tryRipNextBlock(level, this.plannedBlocks.get(this.nextRipIndex));
      }

      Vec3 center = this.getSkycallerCenter();

      for (int i = 0; i < this.rippedBlocks.size(); i++) {
         SkycallerQuasarBombAttack.RippedBlock rb = this.rippedBlocks.get(i);
         if (rb.display != null && rb.display.isAlive()) {
            double angle = (double)this.tick * 0.22 + (double)i * ((Math.PI * 2) / (double)Math.max(1, this.rippedBlocks.size()));
            double radius = 1.2 + (double)(i % 3) * 0.35;
            double y = center.y + 0.2 + Math.sin((double)this.tick * 0.18 + (double)i) * 0.2;
            Vec3 holdPos = new Vec3(center.x + Math.cos(angle) * radius, y, center.z + Math.sin(angle) * radius);
            this.moveDisplaySmooth(rb.display, holdPos, 0.22);
         }
      }
   }

   private void initRippedBlockDisplay(BlockDisplay bd, BlockState state) {
      CompoundTag tag = bd.saveWithoutId(new CompoundTag());
      tag.put("block_state", NbtUtils.writeBlockState(state));
      tag.putInt("interpolation_duration", 2);
      tag.putInt("teleport_duration", 2);
      bd.load(tag);
   }

   private void tryRipNextBlock(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (this.isRippableBlock(level, pos, state)) {
         BlockDisplay display = EntityType.BLOCK_DISPLAY.create(level);
         if (display instanceof BlockDisplay) {
            Vec3 spawnPos = Vec3.atCenterOf(pos);
            this.initRippedBlockDisplay(display, state);
            display.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, 0.0F, 0.0F);
            display.setNoGravity(true);
            display.setInvulnerable(true);
            display.setSilent(true);
            level.addFreshEntity(display);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            this.rippedBlocks.add(new SkycallerQuasarBombAttack.RippedBlock(display, spawnPos));
         }
      }
   }

   private void updateOrbitingDisplays(int spinTick) {
      int count = this.rippedBlocks.size();
      if (count > 0) {
         Vec3 center = this.getSkycallerCenter();

         for (int i = 0; i < count; i++) {
            SkycallerQuasarBombAttack.RippedBlock rb = this.rippedBlocks.get(i);
            if (rb.display != null && rb.display.isAlive()) {
               double angle = (double)spinTick * 0.16 + (double)i * ((Math.PI * 2) / (double)count);
               Vec3 orbitPos = new Vec3(center.x + Math.cos(angle) * 4.0, center.y, center.z + Math.sin(angle) * 4.0);
               this.moveDisplaySmooth(rb.display, orbitPos, 0.3);
            }
         }
      }
   }

   private void spawnBomb(ServerLevel level) {
      if (this.bombId == null) {
         QuasarBombEntity bomb = new QuasarBombEntity(level, this.mob);
         bomb.initFromShooter(this.mob, this.mob.getTarget());
         level.addFreshEntity(bomb);
         this.bombId = bomb.getUUID();
         this.convergenceInitialized = false;
      }
   }

   private void updateConvergingDisplays(ServerLevel level, int convergeTick) {
      if (!this.rippedBlocks.isEmpty()) {
         if (!this.convergenceInitialized) {
            for (SkycallerQuasarBombAttack.RippedBlock rb : this.rippedBlocks) {
               if (rb.display != null && rb.display.isAlive()) {
                  rb.convergeStartPos = rb.display.position();
               }
            }

            this.convergenceInitialized = true;
         }

         Vec3 bombCenter = this.getBombCenter(level);
         float t = Mth.clamp((float)(convergeTick + 1) / 40.0F, 0.0F, 1.0F);
         float eased = smoothstep(t);

         for (SkycallerQuasarBombAttack.RippedBlock rbx : this.rippedBlocks) {
            if (rbx.display != null && rbx.display.isAlive()) {
               Vec3 start = rbx.convergeStartPos != null ? rbx.convergeStartPos : rbx.display.position();
               Vec3 current = lerp(start, bombCenter, eased);
               rbx.display.moveTo(current.x, current.y, current.z, rbx.display.getYRot(), rbx.display.getXRot());
            }
         }

         if (convergeTick + 1 >= 40) {
            this.clearDisplays();
         }
      }
   }

   private Vec3 getSkycallerCenter() {
      return this.mob.position().add(0.0, (double)this.mob.getBbHeight() * 0.65, 0.0);
   }

   private Vec3 getBombCenter(ServerLevel level) {
      if (this.bombId != null) {
         Entity bomb = level.getEntity(this.bombId);
         if (bomb != null && bomb.isAlive()) {
            return bomb.position();
         }
      }

      return this.getSkycallerCenter();
   }

   private void moveDisplaySmooth(BlockDisplay display, Vec3 targetPos, double factor) {
      Vec3 current = display.position();
      Vec3 next = current.add(targetPos.subtract(current).scale(factor));
      display.moveTo(next.x, next.y, next.z, display.getYRot(), display.getXRot());
   }

   private List<BlockPos> findBlocksToRip(ServerLevel level) {
      List<BlockPos> result = new ArrayList<>();
      Set<Long> seen = new HashSet<>();
      BlockPos center = BlockPos.containing(this.lockedTargetPos.x, this.lockedTargetPos.y, this.lockedTargetPos.z);

      for (int radius = 0; radius <= 12 && result.size() < 16; radius++) {
         for (int dx = -radius; dx <= radius && result.size() < 16; dx++) {
            for (int dz = -radius; dz <= radius && result.size() < 16; dz++) {
               if (radius <= 0 || Math.abs(dx) == radius || Math.abs(dz) == radius) {
                  BlockPos found = this.findGroundBlockAt(level, center.getX() + dx, center.getZ() + dz, center.getY());
                  if (found != null && seen.add(found.asLong())) {
                     result.add(found);
                  }
               }
            }
         }
      }

      return result;
   }

   private BlockPos findGroundBlockAt(ServerLevel level, int x, int z, int aroundY) {
      int topY = aroundY + 4;
      int bottomY = aroundY - 12;

      for (int y = topY; y >= bottomY; y--) {
         BlockPos pos = new BlockPos(x, y, z);
         BlockState state = level.getBlockState(pos);
         if (this.isRippableBlock(level, pos, state)) {
            BlockPos above = pos.above();
            if (level.getFluidState(above).isEmpty() && level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
               return pos;
            }
         }
      }

      return null;
   }

   private boolean isRippableBlock(ServerLevel level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return false;
      } else if (!state.getFluidState().isEmpty()) {
         return false;
      } else if (state.hasBlockEntity()) {
         return false;
      } else {
         return state.getDestroySpeed(level, pos) < 0.0F ? false : state.isSolidRender(level, pos);
      }
   }

   private void clearDisplays() {
      for (SkycallerQuasarBombAttack.RippedBlock rb : this.rippedBlocks) {
         if (rb.display != null && rb.display.isAlive()) {
            rb.display.discard();
         }
      }

      this.rippedBlocks.clear();
   }

   private static Vec3 lerp(Vec3 from, Vec3 to, float t) {
      return new Vec3(
         (double)Mth.lerp(t, (float)from.x, (float)to.x), (double)Mth.lerp(t, (float)from.y, (float)to.y), (double)Mth.lerp(t, (float)from.z, (float)to.z)
      );
   }

   private static float smoothstep(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static class RippedBlock {
      final BlockDisplay display;
      final Vec3 rippedFrom;
      Vec3 convergeStartPos;

      RippedBlock(BlockDisplay display, Vec3 rippedFrom) {
         this.display = display;
         this.rippedFrom = rippedFrom;
      }
   }
}
