package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.entity.DemigodEntity;
import net.mcreator.thedulling.world.DeathBeamManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Clearable;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DemigodAttackChargeProcedure {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final String K_DX = "dg_a2_dx";
   private static final String K_DZ = "dg_a2_dz";
   private static final String K_REM = "dg_a2_rem";
   private static final String K_CHARGING = "dg_a2_charging";
   private static final String K_CT = "dg_a2_charge_t";
   private static final int BEAM_DURATION_TICKS = 170;
   private static final double BEAM_RANGE = 48.0;
   private static final float BEAM_DAMAGE = 4.0F;
   private static final int BEAM_BRANCHES = 4;
   private static final double BEAM_SPIN_DEG_PER_TICK = 2.1176470588235294;
   private static final double BEAM_ORIGIN_Y_OFFSET_FACTOR = 0.55;

   private static boolean canSmash(ServerLevel level, BlockPos p, BlockState bs) {
      if (bs.isAir()) {
         return false;
      } else if (!bs.getFluidState().isEmpty()) {
         return false;
      } else {
         return !bs.is(Blocks.BEDROCK) && !bs.is(Blocks.BARRIER) && !bs.is(Blocks.END_PORTAL_FRAME) ? !(bs.getDestroySpeed(level, p) < 0.0F) : false;
      }
   }

   private static void breakBlocksIn(ServerLevel level, AABB box) {
      int minX = Mth.floor(box.minX);
      int maxX = Mth.floor(box.maxX);
      int minY = Mth.floor(box.minY);
      int maxY = Mth.floor(box.maxY);
      int minZ = Mth.floor(box.minZ);
      int maxZ = Mth.floor(box.maxZ);
      MutableBlockPos mp = new MutableBlockPos();

      for (int x = minX; x <= maxX; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = minZ; z <= maxZ; z++) {
               mp.set(x, y, z);
               BlockState bs = level.getBlockState(mp);
               if (canSmash(level, mp, bs)) {
                  BlockEntity be = level.getBlockEntity(mp);
                  if (be instanceof Container c) {
                     Containers.dropContents(level, mp, c);
                     c.clearContent();
                  } else if (be instanceof Clearable cl) {
                     cl.clearContent();
                  }

                  level.removeBlockEntity(mp);
                  level.setBlock(mp, Blocks.AIR.defaultBlockState(), 2);
               }
            }
         }
      }
   }

   private static void damageEntitiesDuringCharge(ServerLevel level, Entity charger) {
      if (charger instanceof LivingEntity le) {
         long now = level.getGameTime();
         AABB hitBox = charger.getBoundingBox().inflate(0.75);

         for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, hitBox)) {
            if (e.isAlive() && e != charger && !e.getType().is(DULL_TAG) && e.getPersistentData().getLong("dg_charge_hit_until") <= now) {
               e.getPersistentData().putLong("dg_charge_hit_until", now + 100L);
               float dmg = e.getMaxHealth();
               e.hurt(le.damageSources().mobAttack(le), dmg);
            }
         }
      }
   }

   private static void finishChargeWithDeathBeam(ServerLevel level, Entity entity, CompoundTag pd) {
      if (entity != null && entity.isAlive()) {
         Vec3 spinAxis = new Vec3(0.0, 1.0, 0.0);
         Vec3 baseDir = DeathBeamManager.normalizeOr(new Vec3(pd.getDouble("dg_a2_dx"), 0.0, pd.getDouble("dg_a2_dz")), new Vec3(1.0, 0.0, 0.0));
         Vec3 originOffset = new Vec3(0.0, (double)entity.getBbHeight() * 0.55, 0.0);
         Vec3 initialOrigin = entity.position().add(originOffset);
         DeathBeamManager.start(
            level,
            initialOrigin,
            new DeathBeamManager.Settings()
               .owner(entity)
               .durationTicks(170)
               .introTicks(5)
               .fadeTicks(10)
               .beamThickness(6.0)
               .damagePerPulse(4.0F)
               .maxRange(48.0)
               .trackingSpeedDegPerTick(2.1176470588235294)
               .branches(4)
               .branchAxis(spinAxis)
               .initialDirection(baseDir)
               .directionController(DeathBeamManager.spin(baseDir, spinAxis, 2.1176470588235294))
               .originController(DeathBeamManager.followEntity(entity, originOffset))
         );
         pd.putBoolean("dg_a2_charging", false);
         pd.putDouble("dg_a2_rem", 0.0);
         pd.putInt("dg_attack", 0);
         pd.putInt("dg_last_attack", 2);
      } else {
         pd.putBoolean("dg_a2_charging", false);
         pd.putDouble("dg_a2_rem", 0.0);
         pd.putInt("dg_attack", 0);
         pd.putInt("dg_last_attack", 2);
      }
   }

   public static void execute(Entity entity) {
      if (entity != null) {
         if (entity.level() instanceof ServerLevel sLevel) {
            CompoundTag pd = entity.getPersistentData();
            int t = pd.getInt("dg_attack_t");
            if (t == 0) {
               double tx = pd.getDouble("dg_ltx");
               double tz = pd.getDouble("dg_ltz");
               Vec3 dir = new Vec3(tx - entity.getX(), 0.0, tz - entity.getZ());
               if (dir.lengthSqr() < 1.0E-4) {
                  Vec3 look = entity.getLookAngle();
                  dir = new Vec3(look.x, 0.0, look.z);
               }

               dir = dir.normalize();
               pd.putDouble("dg_a2_dx", dir.x);
               pd.putDouble("dg_a2_dz", dir.z);
               pd.putDouble("dg_a2_rem", 32.0);
               pd.putBoolean("dg_a2_charging", false);
               pd.putInt("dg_a2_charge_t", 0);
            }

            double tx = pd.getDouble("dg_ltx");
            double ty = pd.getDouble("dg_lty");
            double tz = pd.getDouble("dg_ltz");
            if (t == 0) {
               Vec3 start = new Vec3(entity.getX(), entity.getEyeY(), entity.getZ());
               Vec3 end = new Vec3(tx, ty + 1.0, tz);
               Vec3 delta = end.subtract(start);
               int steps = 48;

               for (int i = 0; i <= steps; i++) {
                  double f = (double)i / (double)steps;
                  double px = start.x + delta.x * f;
                  double py = start.y + delta.y * f;
                  double pz = start.z + delta.z * f;
                  sLevel.sendParticles(ParticleTypes.END_ROD, px, py, pz, 2, 0.0, 0.0, 0.0, 0.0);
               }
            }

            if (t == 40) {
               pd.putBoolean("dg_a2_charging", true);
               pd.putInt("dg_a2_charge_t", 0);
            }

            if (pd.getBoolean("dg_a2_charging")) {
               if (entity instanceof DemigodEntity dg && dg.isSlamLocked()) {
                  return;
               }

               double dx = pd.getDouble("dg_a2_dx");
               double dz = pd.getDouble("dg_a2_dz");
               double rem = pd.getDouble("dg_a2_rem");
               if (rem <= 0.0) {
                  finishChargeWithDeathBeam(sLevel, entity, pd);
                  return;
               }

               double stepLen = 5.0;
               double step = Math.min(stepLen, rem);
               Vec3 move = new Vec3(dx * step, 0.0, dz * step);
               AABB sweep = entity.getBoundingBox().expandTowards(move).inflate(0.25);
               breakBlocksIn(sLevel, sweep);
               Vec3 old = entity.position();
               entity.move(MoverType.SELF, move);
               if (entity.position().distanceToSqr(old) < step * step * 0.25) {
                  entity.setPos(old.x + move.x, old.y, old.z + move.z);
               }

               damageEntitiesDuringCharge(sLevel, entity);
               pd.putDouble("dg_a2_rem", rem - step);
               pd.putInt("dg_a2_charge_t", pd.getInt("dg_a2_charge_t") + 1);
               if (pd.getDouble("dg_a2_rem") <= 0.0 || pd.getInt("dg_a2_charge_t") >= 20) {
                  finishChargeWithDeathBeam(sLevel, entity, pd);
               }
            }
         }
      }
   }
}
