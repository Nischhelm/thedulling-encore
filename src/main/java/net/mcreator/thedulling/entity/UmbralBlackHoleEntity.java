package net.mcreator.thedulling.entity;

import java.util.List;
import net.mcreator.thedulling.client.sounds.UmbralBlackHoleSoundInstance;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class UmbralBlackHoleEntity extends Entity {
   private static final int LIFETIME_TICKS = 300;
   private static final int BLOCK_CLEAR_RADIUS = 5;
   private static final int SOUL_FIRE_INTERVAL = 5;
   private static final double DEFAULT_SPEED = 0.55;
   private static final double PULL_RANGE_NON_PLAYER = 15.0;
   private static final double PULL_RANGE_PLAYER = 9.0;
   private static final double INNER_RADIUS = 2.5;
   public static final int VISUAL_GROW_TICKS = 60;
   public static final float VISUAL_START_SCALE = 0.1F;
   private static final int BLOCK_DISPLAY_LIFETIME = 20;
   private static final double BLOCK_DISPLAY_TRACK_RANGE = 192.0;
   private static final double BLOCK_DISPLAY_RADIUS_SHRINK = 0.68;
   private static final double BLOCK_DISPLAY_Y_SHRINK = 0.72;
   private static final double BLOCK_DISPLAY_DELETE_RADIUS = 0.35;
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final String TAG_DISPLAY_OWNER = "UmbralBHOwner";
   private static final String TAG_DISPLAY_LIFE = "UmbralBHLife";
   private static final String TAG_DISPLAY_RADIUS = "UmbralBHRadius";
   private static final String TAG_DISPLAY_ANGLE = "UmbralBHAngle";
   private static final String TAG_DISPLAY_YOFF = "UmbralBHYOff";
   private static final String TAG_DISPLAY_SPIN = "UmbralBHSpin";
   private LivingEntity owner;

   public float getVisualScale(float partialTicks) {
      float age = (float)this.tickCount + partialTicks;
      float t = Mth.clamp(age / 60.0F, 0.0F, 1.0F);
      return Mth.lerp(t, 0.1F, 1.0F);
   }

   public UmbralBlackHoleEntity(EntityType<? extends UmbralBlackHoleEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
   }

   public void setOwner(LivingEntity owner) {
      this.owner = owner;
   }

   public void setTravelDirection(Vec3 direction) {
      this.setTravelDirection(direction, 0.55);
   }

   public void setTravelDirection(Vec3 direction, double speed) {
      if (direction != null && direction.lengthSqr() > 1.0E-6) {
         this.setDeltaMovement(direction.normalize().scale(speed));
      }
   }

   public boolean displayFireAnimation() {
      return false;
   }

   protected void defineSynchedData() {
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
   }

   public void tick() {
      super.tick();
      Vec3 motion = this.getDeltaMovement();
      if (motion.lengthSqr() > 0.0) {
         this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
      }

      if (this.level().isClientSide) {
         if (this.tickCount == 1) {
            UmbralBlackHoleSoundInstance.play(this);
         }
      } else {
         ServerLevel sl = (ServerLevel)this.level();
         this.clearBlocksAndLiquids(sl);
         this.tickOwnedBlockDisplays(sl);
         this.pullAndAffectEntities();
         if (this.tickCount % 5 == 0) {
            this.fireTorturedSoulAtOwnerTarget();
         }

         if (this.tickCount >= 300) {
            this.level().explode(this, this.getX(), this.getY(0.5), this.getZ(), 10.0F, ExplosionInteraction.MOB);
            this.discardOwnedBlockDisplays(sl);
            this.discard();
         }
      }
   }

   private void clearBlocksAndLiquids(ServerLevel sl) {
      BlockPos center = this.blockPosition();
      int r = 5;
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               double distSq = (double)(dx * dx + dy * dy + dz * dz);
               if (!(distSq > (double)(r * r))) {
                  pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                  if (sl.hasChunkAt(pos)) {
                     BlockState state = sl.getBlockState(pos);
                     if (!state.isAir() && state.getDestroySpeed(sl, pos) != -1.0F) {
                        if (!state.getFluidState().isEmpty()) {
                           sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        } else {
                           this.spawnPulledBlockDisplay(sl, pos, state);
                           sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void spawnPulledBlockDisplay(ServerLevel sl, BlockPos pos, BlockState state) {
      BlockDisplay bd = EntityType.BLOCK_DISPLAY.create(sl);
      if (bd instanceof BlockDisplay) {
         initPulledBlockDisplay(bd, state);
         double sx = (double)pos.getX() + 0.5;
         double sy = (double)pos.getY() + 0.5;
         double sz = (double)pos.getZ() + 0.5;
         bd.moveTo(sx, sy, sz, 0.0F, 0.0F);
         bd.setNoGravity(true);
         bd.setInvulnerable(true);
         bd.setSilent(true);
         Vec3 center = new Vec3(this.getX(), this.getY(0.5), this.getZ());
         Vec3 offset = new Vec3(sx, sy, sz).subtract(center);
         double horizontalRadius = Math.sqrt(offset.x * offset.x + offset.z * offset.z);
         double baseAngle = Math.atan2(offset.z, offset.x);
         double spin = (this.random.nextBoolean() ? 1.0 : -1.0) * (0.55 + this.random.nextDouble() * 0.35);
         CompoundTag data = bd.getPersistentData();
         data.putUUID("UmbralBHOwner", this.getUUID());
         data.putInt("UmbralBHLife", 0);
         data.putDouble("UmbralBHRadius", horizontalRadius);
         data.putDouble("UmbralBHAngle", baseAngle);
         data.putDouble("UmbralBHYOff", offset.y);
         data.putDouble("UmbralBHSpin", spin);
         sl.addFreshEntity(bd);
      }
   }

   private static void initPulledBlockDisplay(BlockDisplay bd, BlockState state) {
      CompoundTag tag = bd.saveWithoutId(new CompoundTag());
      tag.put("block_state", NbtUtils.writeBlockState(state));
      tag.putInt("teleport_duration", 1);
      tag.putFloat("width", 1.0F);
      tag.putFloat("height", 1.0F);
      tag.putFloat("view_range", 1.0F);
      bd.load(tag);
   }

   private void tickOwnedBlockDisplays(ServerLevel sl) {
      AABB box = this.getBoundingBox().inflate(192.0);
      List<BlockDisplay> displays = sl.getEntitiesOfClass(BlockDisplay.class, box, bdx -> {
         CompoundTag datax = bdx.getPersistentData();
         return datax.hasUUID("UmbralBHOwner") && this.getUUID().equals(datax.getUUID("UmbralBHOwner"));
      });
      Vec3 center = new Vec3(this.getX(), this.getY(0.5), this.getZ());

      for (BlockDisplay bd : displays) {
         CompoundTag data = bd.getPersistentData();
         int life = data.getInt("UmbralBHLife") + 1;
         data.putInt("UmbralBHLife", life);
         double radius = data.getDouble("UmbralBHRadius") * 0.68;
         double angle = data.getDouble("UmbralBHAngle") + data.getDouble("UmbralBHSpin");
         double yOff = data.getDouble("UmbralBHYOff") * 0.72;
         data.putDouble("UmbralBHRadius", radius);
         data.putDouble("UmbralBHAngle", angle);
         data.putDouble("UmbralBHYOff", yOff);
         if (life < 20 && (!(radius <= 0.35) || !(Math.abs(yOff) <= 0.35))) {
            double nx = center.x + Math.cos(angle) * radius;
            double ny = center.y + yOff;
            double nz = center.z + Math.sin(angle) * radius;
            bd.setPos(nx, ny, nz);
         } else {
            bd.discard();
         }
      }
   }

   private void discardOwnedBlockDisplays(ServerLevel sl) {
      AABB box = this.getBoundingBox().inflate(192.0);

      for (BlockDisplay bd : sl.getEntitiesOfClass(BlockDisplay.class, box, bdx -> {
         CompoundTag data = bdx.getPersistentData();
         return data.hasUUID("UmbralBHOwner") && this.getUUID().equals(data.getUUID("UmbralBHOwner"));
      })) {
         bd.discard();
      }
   }

   private void fireTorturedSoulAtOwnerTarget() {
      if (this.owner instanceof Mob mobOwner) {
         LivingEntity target = mobOwner.getTarget();
         if (target != null && target.isAlive() && !target.isRemoved()) {
            TorturedSoulEntity soul = new TorturedSoulEntity((EntityType<? extends TorturedSoulEntity>)ThedullingModEntities.TORTURED_SOUL.get(), this.level());
            soul.setOwner(this.owner);
            soul.setPos(this.getX(), this.getY(0.5), this.getZ());
            Vec3 aim = target.getEyePosition().subtract(soul.position());
            if (!(aim.lengthSqr() <= 1.0E-6)) {
               soul.setDeltaMovement(aim.normalize().scale(0.35));
               this.level().addFreshEntity(soul);
            }
         }
      }
   }

   private void pullAndAffectEntities() {
      AABB box = this.getBoundingBox().inflate(15.0);
      List<Entity> entities = this.level()
         .getEntities(
            this,
            box,
            entityx -> {
               if (!entityx.isAlive() || entityx == this) {
                  return false;
               } else if (entityx == this.owner) {
                  return false;
               } else if (entityx instanceof Display) {
                  return false;
               } else if (entityx instanceof UmbralBlackHoleEntity) {
                  return false;
               } else if (entityx.getType().is(DULL_ENTITY_TAG)) {
                  return false;
               } else {
                  if (entityx instanceof Player player && (player.isCreative() || player.isSpectator())) {
                     return false;
                  }

                  if (entityx instanceof LivingEntity livingx
                     && livingx.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                     && livingx.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0) {
                     return false;
                  }

                  return true;
               }
            }
         );
      Vec3 center = new Vec3(this.getX(), this.getY(0.5), this.getZ());

      for (Entity entity : entities) {
         double range = entity instanceof Player ? 9.0 : 15.0;
         Vec3 delta = center.subtract(entity.position());
         double distance = delta.length();
         if (!(distance > range) && !(distance <= 1.0E-4)) {
            double baseStrength = entity instanceof Player ? 0.25 : 1.0;
            double strength = baseStrength * (1.0 - distance / range);
            Vec3 pull = delta.normalize().scale(strength);
            entity.setDeltaMovement(entity.getDeltaMovement().add(pull));
            entity.hurtMarked = true;
            if (distance <= 2.5 && entity instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)entity;
               if (living instanceof Player) {
                  living.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.HERETIC.get(), 100, 0, false, true));
               } else {
                  living.remove(RemovalReason.KILLED);
               }
            }
         }
      }
   }

   public boolean isPickable() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }
}
