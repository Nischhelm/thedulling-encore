package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.procedures.DullshotProjectileHitsBlockProcedure;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

@OnlyIn(
   value = Dist.CLIENT,
   _interface = ItemSupplier.class
)
public class DullshotEntity extends AbstractArrow implements ItemSupplier {
   public static final ItemStack PROJECTILE_ITEM = new ItemStack((ItemLike)ThedullingModBlocks.NUTRIENT_CASING.get());
   public static final EntityDataAccessor<String> VARIANT = SynchedEntityData.defineId(DullshotEntity.class, EntityDataSerializers.STRING);
   private static final String NBT_VARIANT = "DullshotVariant";
   private static final int MAX_LIFETIME_TICKS = 100;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private double lockedSpeed = -1.0;

   public DullshotEntity(SpawnEntity packet, Level world) {
      super((EntityType)ThedullingModEntities.DULLSHOT.get(), world);
      this.setNoGravity(true);
   }

   public DullshotEntity(EntityType<? extends DullshotEntity> type, Level world) {
      super(type, world);
      this.setNoGravity(true);
   }

   public DullshotEntity(EntityType<? extends DullshotEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
      this.setNoGravity(true);
   }

   public DullshotEntity(EntityType<? extends DullshotEntity> type, LivingEntity entity, Level world) {
      super(type, entity, world);
      this.setNoGravity(true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(VARIANT, DullshotEntity.DullshotVariant.NORMAL.id());
   }

   public DullshotEntity.DullshotVariant getVariant() {
      return DullshotEntity.DullshotVariant.byId((String)this.entityData.get(VARIANT));
   }

   public void setVariant(DullshotEntity.DullshotVariant variant) {
      if (variant == null) {
         variant = DullshotEntity.DullshotVariant.NORMAL;
      }

      this.entityData.set(VARIANT, variant.id());
      this.setNoGravity(variant != DullshotEntity.DullshotVariant.ROCK);
      this.refreshDimensions();
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("DullshotVariant", this.getVariant().id());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("DullshotVariant")) {
         this.setVariant(DullshotEntity.DullshotVariant.byId(compound.getString("DullshotVariant")));
      } else {
         this.setVariant(DullshotEntity.DullshotVariant.NORMAL);
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   @OnlyIn(Dist.CLIENT)
   public ItemStack getItem() {
      return PROJECTILE_ITEM;
   }

   protected ItemStack getPickupItem() {
      return PROJECTILE_ITEM;
   }

   public EntityDimensions getDimensions(Pose pose) {
      EntityDimensions base = super.getDimensions(pose);
      return this.getVariant() == DullshotEntity.DullshotVariant.ROCK ? base.scale(1.35F) : base;
   }

   protected void doPostHurtEffects(LivingEntity entity) {
      super.doPostHurtEffects(entity);
      entity.setArrowCount(entity.getArrowCount() - 1);
   }

   public void onHitBlock(BlockHitResult blockHitResult) {
      super.onHitBlock(blockHitResult);
      DullshotProjectileHitsBlockProcedure.execute(this);
   }

   protected void onHitEntity(EntityHitResult hit) {
      Entity target = hit.getEntity();
      if (target.getType().is(DULL_TAG)) {
         if (!this.level().isClientSide) {
            this.discard();
         }
      } else {
         super.onHitEntity(hit);
         if (!this.level().isClientSide && target instanceof LivingEntity livingTarget) {
            this.applyVariantHitEffect(livingTarget);
         }

         if (!this.level().isClientSide) {
            this.discard();
         }
      }
   }

   private void applyVariantHitEffect(LivingEntity target) {
      switch (this.getVariant()) {
         case ICE:
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 0), this);
            break;
         case FIRE:
            target.setSecondsOnFire(5);
            break;
         case PLAGUE:
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.VIRAL_PLAGUE.get(), 300, 0), this);
            break;
         case SHADOW:
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.SHADOWCREEP.get(), 200, 1), this);
            break;
         case ROCK:
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.ARMOR_CRUSH.get(), 100, 0, false, false, false), this);
            break;
         case BLOOD:
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.BLEEDING.get(), 200, 0, false, false, false), this);
            break;
         case CURSE:
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.HERETIC.get(), 100, 0), this);
            target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.PERSECUTED.get(), 400, 0), this);
            break;
         case EXOTIC:
            target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 0), this);
         case NORMAL:
      }
   }

   public boolean isNoGravity() {
      return this.getVariant() != DullshotEntity.DullshotVariant.ROCK;
   }

   public void tick() {
      DullshotEntity.DullshotVariant variant = this.getVariant();
      boolean rock = variant == DullshotEntity.DullshotVariant.ROCK;
      if (!rock && !this.isNoGravity()) {
         this.setNoGravity(true);
      }

      if (!rock) {
         Vec3 v = this.getDeltaMovement();
         double speed = v.length();
         if (this.lockedSpeed < 0.0 && speed > 0.0) {
            this.lockedSpeed = speed;
         }
      }

      super.tick();
      if (!this.level().isClientSide && this.tickCount >= 100) {
         this.discard();
      } else if (this.inGround) {
         this.discard();
      } else {
         if (rock) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.035, 0.0));
         } else {
            Vec3 v2 = this.getDeltaMovement();
            double len = v2.length();
            if (this.lockedSpeed > 0.0 && len > 0.0) {
               this.setDeltaMovement(v2.scale(this.lockedSpeed / len));
            }
         }

         if (!this.level().isClientSide && this.tickCount > 1 && this.tickCount % 2 == 0) {
            this.spawnVariantTrail(variant);
         }
      }
   }

   private void spawnVariantTrail(DullshotEntity.DullshotVariant variant) {
      if (this.level() instanceof ServerLevel serverLevel) {
         ParticleOptions particle = getTrailParticle(variant);
         if (particle != null) {
            serverLevel.sendParticles(particle, this.getX(), this.getY() + (double)this.getBbHeight() * 0.5, this.getZ(), 1, 0.035, 0.035, 0.035, 0.005);
         }
      }
   }

   private static ParticleOptions getTrailParticle(DullshotEntity.DullshotVariant variant) {
      return switch (variant) {
         case ICE -> ParticleTypes.SNOWFLAKE;
         case FIRE -> ParticleTypes.FLAME;
         case PLAGUE -> getCustomSimpleParticle("plague_spore");
         case SHADOW -> ParticleTypes.SQUID_INK;
         case ROCK -> getCustomSimpleParticle("rubble");
         case BLOOD -> getCustomSimpleParticle("blood");
         case CURSE -> getCustomSimpleParticle("eye");
         case EXOTIC -> getCustomSimpleParticle("ripple");
         case NORMAL -> null;
      };
   }

   private static SimpleParticleType getCustomSimpleParticle(String path) {
      Object particle = ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", path));
      return particle instanceof SimpleParticleType ? (SimpleParticleType)particle : null;
   }

   private static double adjustDamageForVariant(double damage, DullshotEntity.DullshotVariant variant) {
      return variant == DullshotEntity.DullshotVariant.ROCK ? damage * 1.5 : damage;
   }

   public static DullshotEntity shoot(Level world, LivingEntity shooter, RandomSource rng) {
      return shoot(world, shooter, rng, DullshotEntity.DullshotVariant.NORMAL);
   }

   public static DullshotEntity shoot(Level world, LivingEntity shooter, RandomSource rng, DullshotEntity.DullshotVariant variant) {
      return shoot(world, shooter, rng, 1.0F, 5.0, 5, variant);
   }

   public static DullshotEntity shoot(Level world, LivingEntity shooter, RandomSource rng, float pullingPower) {
      return shoot(world, shooter, rng, pullingPower, DullshotEntity.DullshotVariant.NORMAL);
   }

   public static DullshotEntity shoot(Level world, LivingEntity shooter, RandomSource rng, float pullingPower, DullshotEntity.DullshotVariant variant) {
      return shoot(world, shooter, rng, pullingPower * 1.0F, 5.0, 5, variant);
   }

   public static DullshotEntity shoot(Level world, LivingEntity shooter, RandomSource rng, float power, double damage, int knockback) {
      return shoot(world, shooter, rng, power, damage, knockback, DullshotEntity.DullshotVariant.NORMAL);
   }

   public static DullshotEntity shoot(
      Level world, LivingEntity shooter, RandomSource rng, float power, double damage, int knockback, DullshotEntity.DullshotVariant variant
   ) {
      if (variant == null) {
         variant = DullshotEntity.DullshotVariant.NORMAL;
      }

      DullshotEntity arrow = new DullshotEntity((EntityType<? extends DullshotEntity>)ThedullingModEntities.DULLSHOT.get(), shooter, world);
      arrow.setVariant(variant);
      Vec3 dir = shooter.getViewVector(1.0F).normalize();
      arrow.shoot(dir.x, dir.y, dir.z, power * 2.0F, 0.0F);
      arrow.setSilent(true);
      arrow.setCritArrow(false);
      arrow.setBaseDamage(adjustDamageForVariant(damage, variant));
      arrow.setKnockback(knockback);
      world.addFreshEntity(arrow);
      world.playSound(
         null,
         shooter.getX(),
         shooter.getY(),
         shooter.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullingshoot")),
         SoundSource.PLAYERS,
         1.0F,
         1.0F / (rng.nextFloat() * 0.5F + 1.0F) + power / 2.0F
      );
      return arrow;
   }

   public static DullshotEntity shoot(LivingEntity shooter, LivingEntity target) {
      return shoot(shooter, target, DullshotEntity.DullshotVariant.NORMAL);
   }

   public static DullshotEntity shoot(LivingEntity shooter, LivingEntity target, DullshotEntity.DullshotVariant variant) {
      if (variant == null) {
         variant = DullshotEntity.DullshotVariant.NORMAL;
      }

      Level world = shooter.level();
      DullshotEntity arrow = new DullshotEntity((EntityType<? extends DullshotEntity>)ThedullingModEntities.DULLSHOT.get(), shooter, world);
      arrow.setVariant(variant);
      Vec3 from = shooter.getEyePosition();
      Vec3 to = new Vec3(target.getX(), target.getEyeY(), target.getZ());
      Vec3 dir = to.subtract(from).normalize();
      arrow.moveTo(from.x, from.y - 0.1, from.z, shooter.getYRot(), shooter.getXRot());
      arrow.shoot(dir.x, dir.y, dir.z, 2.0F, 0.0F);
      arrow.setSilent(true);
      arrow.setBaseDamage(adjustDamageForVariant(5.0, variant));
      arrow.setKnockback(5);
      arrow.setCritArrow(false);
      world.addFreshEntity(arrow);
      world.playSound(
         null,
         shooter.getX(),
         shooter.getY(),
         shooter.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot")),
         SoundSource.PLAYERS,
         1.0F,
         1.0F / (RandomSource.create().nextFloat() * 0.5F + 1.0F)
      );
      return arrow;
   }

   public static enum DullshotVariant {
      NORMAL("normal"),
      ICE("ice"),
      FIRE("fire"),
      PLAGUE("plague"),
      SHADOW("shadow"),
      ROCK("rock"),
      BLOOD("blood"),
      CURSE("curse"),
      EXOTIC("exotic");

      private final String id;

      private DullshotVariant(String id) {
         this.id = id;
      }

      public String id() {
         return this.id;
      }

      public static DullshotEntity.DullshotVariant byId(String id) {
         if (id != null && !id.isEmpty()) {
            for (DullshotEntity.DullshotVariant variant : values()) {
               if (variant.id.equalsIgnoreCase(id) || variant.name().equalsIgnoreCase(id)) {
                  return variant;
               }
            }

            return NORMAL;
         } else {
            return NORMAL;
         }
      }
   }
}
