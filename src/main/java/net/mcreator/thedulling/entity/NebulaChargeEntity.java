package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class NebulaChargeEntity extends ThrowableProjectile {
   private static final float BLAST_RADIUS = 3.0F;
   private static final float BLAST_DAMAGE = 20.0F;
   private static final double HORIZONTAL_KNOCKBACK = 1.75;
   private static final double VERTICAL_KNOCKBACK = 0.65;
   public static final float DEFAULT_NEBULA_SIZE = 1.0F;
   public static final int DEFAULT_OUTER_RED = 255;
   public static final int DEFAULT_OUTER_GREEN = 122;
   public static final int DEFAULT_OUTER_BLUE = 28;
   private static final float MIN_NEBULA_SIZE = 0.15F;
   private static final float MAX_NEBULA_SIZE = 12.0F;
   private static final EntityDataAccessor<Float> DATA_NEBULA_SIZE = SynchedEntityData.defineId(NebulaChargeEntity.class, EntityDataSerializers.FLOAT);
   private static final EntityDataAccessor<Integer> DATA_OUTER_RED = SynchedEntityData.defineId(NebulaChargeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_OUTER_GREEN = SynchedEntityData.defineId(NebulaChargeEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_OUTER_BLUE = SynchedEntityData.defineId(NebulaChargeEntity.class, EntityDataSerializers.INT);
   private double desiredSpeed = -1.0;
   private boolean exploded = false;

   public NebulaChargeEntity(EntityType<? extends NebulaChargeEntity> type, Level level) {
      super(type, level);
      this.noPhysics = false;
   }

   public NebulaChargeEntity(Level level, LivingEntity shooter) {
      super((EntityType)ThedullingModEntities.NEBULA_CHARGE.get(), shooter, level);
      this.noPhysics = false;
   }

   public NebulaChargeEntity(SpawnEntity packet, Level level) {
      this((EntityType<? extends NebulaChargeEntity>)ThedullingModEntities.NEBULA_CHARGE.get(), level);
   }

   protected void defineSynchedData() {
      this.entityData.define(DATA_NEBULA_SIZE, 1.0F);
      this.entityData.define(DATA_OUTER_RED, 255);
      this.entityData.define(DATA_OUTER_GREEN, 122);
      this.entityData.define(DATA_OUTER_BLUE, 28);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected float getGravity() {
      return 0.0F;
   }

   public boolean isNoGravity() {
      return true;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public void tick() {
      if (this.desiredSpeed <= 0.0) {
         double len = this.getDeltaMovement().length();
         if (len > 1.0E-6) {
            this.desiredSpeed = len;
         }
      }

      super.tick();
      if (!this.isRemoved()) {
         this.maintainSpeed();
      }
   }

   private void maintainSpeed() {
      Vec3 motion = this.getDeltaMovement();
      double len = motion.length();
      if (this.desiredSpeed <= 0.0 && len > 1.0E-6) {
         this.desiredSpeed = len;
      }

      if (!(this.desiredSpeed <= 0.0)) {
         if (len > 1.0E-6) {
            this.setDeltaMovement(motion.scale(this.desiredSpeed / len));
         } else {
            Vec3 fallback = this.getLookAngle();
            if (fallback.lengthSqr() > 1.0E-6) {
               this.setDeltaMovement(fallback.normalize().scale(this.desiredSpeed));
            }
         }
      }
   }

   protected boolean canHitEntity(Entity entity) {
      if (!super.canHitEntity(entity)) {
         return false;
      } else {
         return entity == this.getOwner() ? false : !entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull")));
      }
   }

   protected void onHitEntity(EntityHitResult result) {
      super.onHitEntity(result);
      this.explode(result.getLocation());
   }

   protected void onHitBlock(BlockHitResult result) {
      super.onHitBlock(result);
      this.explode(result.getLocation());
   }

   private void explode(Vec3 center) {
      if (!this.exploded) {
         this.exploded = true;
         if (this.level() instanceof ServerLevel serverLevel) {
            this.spawnBoomVisual(serverLevel, center);
            this.damageAndKnockback(serverLevel, center);
            this.destroyBlocks(serverLevel, center);
            this.playBoomSound(serverLevel, center);
            this.sendImpactScreenShake(serverLevel, center);
         }

         this.discard();
      }
   }

   private float getScaledBlastRadius() {
      return 3.0F * this.getNebulaSize();
   }

   private void sendImpactScreenShake(ServerLevel level, Vec3 center) {
      double shakeRange = 14.0 * Math.max(1.0, (double)this.getNebulaSize());
      double shakeRangeSqr = shakeRange * shakeRange;

      for (ServerPlayer player : level.players()) {
         if (!(player.distanceToSqr(center) > shakeRangeSqr)) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(10, 0.45F));
         }
      }
   }

   private void spawnBoomVisual(ServerLevel level, Vec3 center) {
      NebulaBoomEntity boom = new NebulaBoomEntity((EntityType<? extends NebulaBoomEntity>)ThedullingModEntities.NEBULA_BOOM.get(), level);
      boom.setNebulaVisuals(this.getNebulaSize(), this.getOuterRed(), this.getOuterGreen(), this.getOuterBlue());
      boom.moveTo(center.x, center.y, center.z, 0.0F, 0.0F);
      level.addFreshEntity(boom);
   }

   private void damageAndKnockback(ServerLevel level, Vec3 center) {
      float blastRadius = this.getScaledBlastRadius();
      AABB area = new AABB(
         center.x - (double)blastRadius,
         center.y - (double)blastRadius,
         center.z - (double)blastRadius,
         center.x + (double)blastRadius,
         center.y + (double)blastRadius,
         center.z + (double)blastRadius
      );
      Entity sourceOwner = this.getOwner();

      for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, area)) {
         if (living.isAlive()) {
            double distSqr = living.distanceToSqr(center);
            if (!(distSqr > (double)(blastRadius * blastRadius))) {
               living.hurt(level.damageSources().explosion(this, sourceOwner instanceof LivingEntity owner ? owner : null), 20.0F);
               Vec3 push = living.position().add(0.0, (double)living.getBbHeight() * 0.5, 0.0).subtract(center);
               double horizontalLen = Math.sqrt(push.x * push.x + push.z * push.z);
               double xPush;
               double zPush;
               if (horizontalLen > 1.0E-6) {
                  xPush = push.x / horizontalLen * 1.75;
                  zPush = push.z / horizontalLen * 1.75;
               } else {
                  xPush = 0.0;
                  zPush = 0.0;
               }

               living.push(xPush, 0.65, zPush);
               living.hurtMarked = true;
            }
         }
      }
   }

   private void destroyBlocks(ServerLevel level, Vec3 center) {
      if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
         float blastRadius = this.getScaledBlastRadius();
         int minX = Mth.floor(center.x - (double)blastRadius);
         int minY = Mth.floor(center.y - (double)blastRadius);
         int minZ = Mth.floor(center.z - (double)blastRadius);
         int maxX = Mth.floor(center.x + (double)blastRadius);
         int maxY = Mth.floor(center.y + (double)blastRadius);
         int maxZ = Mth.floor(center.z + (double)blastRadius);

         for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            Vec3 blockCenter = Vec3.atCenterOf(pos);
            if (!(blockCenter.distanceToSqr(center) > (double)(blastRadius * blastRadius))) {
               BlockState state = level.getBlockState(pos);
               if (this.canDestroy(level, pos, state)) {
                  level.destroyBlock(pos, false, this);
               }
            }
         }
      }
   }

   private boolean canDestroy(ServerLevel level, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return false;
      } else if (state.getDestroySpeed(level, pos) < 0.0F) {
         return false;
      } else {
         BlockEntity be = level.getBlockEntity(pos);
         return be == null;
      }
   }

   private void playBoomSound(ServerLevel level, Vec3 center) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "nebulaboom"));
      if (sound != null) {
         level.playSound(null, center.x, center.y, center.z, sound, SoundSource.HOSTILE, 1.0F, 1.0F);
      }
   }

   public void setDesiredSpeed(double speed) {
      this.desiredSpeed = speed;
   }

   public NebulaChargeEntity setNebulaVisuals(float size, int outerRed, int outerGreen, int outerBlue) {
      this.entityData.set(DATA_NEBULA_SIZE, sanitizeSize(size));
      this.entityData.set(DATA_OUTER_RED, sanitizeColor(outerRed));
      this.entityData.set(DATA_OUTER_GREEN, sanitizeColor(outerGreen));
      this.entityData.set(DATA_OUTER_BLUE, sanitizeColor(outerBlue));
      return this;
   }

   public float getNebulaSize() {
      return sanitizeSize((Float)this.entityData.get(DATA_NEBULA_SIZE));
   }

   public int getOuterRed() {
      return sanitizeColor((Integer)this.entityData.get(DATA_OUTER_RED));
   }

   public int getOuterGreen() {
      return sanitizeColor((Integer)this.entityData.get(DATA_OUTER_GREEN));
   }

   public int getOuterBlue() {
      return sanitizeColor((Integer)this.entityData.get(DATA_OUTER_BLUE));
   }

   private static float sanitizeSize(float size) {
      return !Float.isNaN(size) && !Float.isInfinite(size) ? Mth.clamp(size, 0.15F, 12.0F) : 1.0F;
   }

   private static int sanitizeColor(int value) {
      return Math.max(0, Math.min(255, value));
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putDouble("DesiredSpeed", this.desiredSpeed);
      tag.putBoolean("Exploded", this.exploded);
      tag.putFloat("NebulaSize", this.getNebulaSize());
      tag.putInt("OuterRed", this.getOuterRed());
      tag.putInt("OuterGreen", this.getOuterGreen());
      tag.putInt("OuterBlue", this.getOuterBlue());
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.desiredSpeed = tag.getDouble("DesiredSpeed");
      this.exploded = tag.getBoolean("Exploded");
      if (tag.contains("NebulaSize")) {
         this.entityData.set(DATA_NEBULA_SIZE, sanitizeSize(tag.getFloat("NebulaSize")));
      }

      if (tag.contains("OuterRed")) {
         this.entityData.set(DATA_OUTER_RED, sanitizeColor(tag.getInt("OuterRed")));
      }

      if (tag.contains("OuterGreen")) {
         this.entityData.set(DATA_OUTER_GREEN, sanitizeColor(tag.getInt("OuterGreen")));
      }

      if (tag.contains("OuterBlue")) {
         this.entityData.set(DATA_OUTER_BLUE, sanitizeColor(tag.getInt("OuterBlue")));
      }
   }

   public static NebulaChargeEntity shoot(ServerLevel level, LivingEntity shooter, float speed, float inaccuracy) {
      return shoot(level, shooter, speed, inaccuracy, 1.0F, 255, 122, 28);
   }

   public static NebulaChargeEntity shoot(
      ServerLevel level, LivingEntity shooter, float speed, float inaccuracy, float size, int outerRed, int outerGreen, int outerBlue
   ) {
      NebulaChargeEntity charge = new NebulaChargeEntity(level, shooter);
      charge.setOwner(shooter);
      charge.setNebulaVisuals(size, outerRed, outerGreen, outerBlue);
      charge.setPos(shooter.getX(), shooter.getEyeY() - 0.12, shooter.getZ());
      charge.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, speed, inaccuracy);
      charge.setDesiredSpeed(charge.getDeltaMovement().length());
      level.addFreshEntity(charge);
      return charge;
   }

   public static NebulaChargeEntity shootAt(ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 target, float speed) {
      return shootAt(level, shooter, from, target, speed, 1.0F, 255, 122, 28);
   }

   public static NebulaChargeEntity shootAt(
      ServerLevel level, LivingEntity shooter, Vec3 from, Vec3 target, float speed, float size, int outerRed, int outerGreen, int outerBlue
   ) {
      NebulaChargeEntity charge = new NebulaChargeEntity(level, shooter);
      charge.setOwner(shooter);
      charge.setNebulaVisuals(size, outerRed, outerGreen, outerBlue);
      charge.setPos(from.x, from.y, from.z);
      Vec3 dir = target.subtract(from).normalize().scale((double)speed);
      charge.setDeltaMovement(dir);
      charge.setDesiredSpeed(dir.length());
      double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
      charge.setYRot((float)(Mth.atan2(dir.x, dir.z) * (180.0 / Math.PI)));
      charge.setXRot((float)(-(Mth.atan2(dir.y, horizontal) * (180.0 / Math.PI))));
      level.addFreshEntity(charge);
      return charge;
   }
}
