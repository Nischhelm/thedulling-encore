package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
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
public class SlagshotEntity extends ThrowableItemProjectile {
   public static final ItemStack PROJECTILE_ITEM = new ItemStack((ItemLike)ThedullingModBlocks.DULLSLAG.get());
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private double baseDamage = 5.0;
   private int knockback = 0;
   private static final int DESPAWN_TICKS = 100;

   public SlagshotEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends SlagshotEntity>)ThedullingModEntities.SLAGSHOT.get(), world);
   }

   public SlagshotEntity(EntityType<? extends SlagshotEntity> type, Level world) {
      super(type, world);
      this.setNoGravity(true);
   }

   public SlagshotEntity(EntityType<? extends SlagshotEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
      this.setNoGravity(true);
   }

   public SlagshotEntity(EntityType<? extends SlagshotEntity> type, LivingEntity entity, Level world) {
      super(type, entity, world);
      this.setNoGravity(true);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected Item getDefaultItem() {
      return PROJECTILE_ITEM.getItem();
   }

   @OnlyIn(Dist.CLIENT)
   public ItemStack getItem() {
      return PROJECTILE_ITEM;
   }

   protected float getGravity() {
      return 0.0F;
   }

   public SlagshotEntity setBaseDamage(double damage) {
      this.baseDamage = damage;
      return this;
   }

   public SlagshotEntity setKnockback(int knockback) {
      this.knockback = knockback;
      return this;
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.tickCount >= 100) {
         this.discard();
      } else {
         if (this.level().isClientSide && this.tickCount % 2 == 0) {
            double ox = (this.random.nextDouble() - 0.5) * 0.15;
            double oy = (this.random.nextDouble() - 0.5) * 0.15;
            double oz = (this.random.nextDouble() - 0.5) * 0.15;
            this.level().addParticle(ParticleTypes.SMOKE, this.getX() + ox, this.getY() + 0.1 + oy, this.getZ() + oz, 0.0, 0.0, 0.0);
         }
      }
   }

   private void tryPlaceDullfireOnTarget(Entity target) {
      if (target != null) {
         if (!this.level().isClientSide) {
            BlockPos pos = target.blockPosition();
            BlockState at = this.level().getBlockState(pos);
            FluidState fluidAt = this.level().getFluidState(pos);
            if (at.isAir() || at.canBeReplaced()) {
               if (fluidAt.isEmpty()) {
                  BlockPos belowPos = pos.below();
                  BlockState below = this.level().getBlockState(belowPos);
                  if (below.isFaceSturdy(this.level(), belowPos, Direction.UP)) {
                     this.level().setBlock(pos, ((Block)ThedullingModBlocks.DULLFIRE.get()).defaultBlockState(), 3);
                  }
               }
            }
         }
      }
   }

   protected void onHitEntity(EntityHitResult result) {
      super.onHitEntity(result);
      Entity target = result.getEntity();
      Entity owner = this.getOwner();
      this.tryPlaceDullfireOnTarget(target);
      if (!target.getType().is(DULL_TAG)) {
         if (target.hurt(this.damageSources().thrown(this, owner), (float)this.baseDamage) && this.knockback > 0 && target instanceof LivingEntity living) {
            Vec3 kb = this.getDeltaMovement().multiply(1.0, 0.0, 1.0);
            if (kb.lengthSqr() > 1.0E-6) {
               kb = kb.normalize().scale((double)this.knockback * 0.6);
               living.push(kb.x, 0.1, kb.z);
            }
         }
      }
   }

   protected void onHit(HitResult result) {
      super.onHit(result);
      if (!this.level().isClientSide) {
         this.discard();
      }
   }

   public static SlagshotEntity shoot(Level world, LivingEntity entity, RandomSource source) {
      return shoot(world, entity, source, 1.0F, 5.0, 5);
   }

   public static SlagshotEntity shoot(Level world, LivingEntity entity, RandomSource source, float pullingPower) {
      return shoot(world, entity, source, pullingPower * 1.0F, 5.0, 5);
   }

   public static SlagshotEntity shoot(Level world, LivingEntity entity, RandomSource random, float power, double damage, int knockback) {
      SlagshotEntity bolt = new SlagshotEntity((EntityType<? extends SlagshotEntity>)ThedullingModEntities.SLAGSHOT.get(), entity, world);
      Vec3 look = entity.getViewVector(1.0F);
      bolt.shoot(look.x, look.y, look.z, power * 2.0F, 0.0F);
      bolt.setSilent(true);
      bolt.setBaseDamage(damage);
      bolt.setKnockback(knockback);
      bolt.setSecondsOnFire(100);
      world.addFreshEntity(bolt);
      world.playSound(
         null,
         entity.getX(),
         entity.getY(),
         entity.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.blaze.shoot")),
         SoundSource.PLAYERS,
         1.0F,
         1.0F / (random.nextFloat() * 0.5F + 1.0F) + power / 2.0F
      );
      return bolt;
   }

   public static SlagshotEntity shoot(LivingEntity entity, LivingEntity target) {
      SlagshotEntity bolt = new SlagshotEntity((EntityType<? extends SlagshotEntity>)ThedullingModEntities.SLAGSHOT.get(), entity, entity.level());
      double dx = target.getX() - bolt.getX();
      double dy = target.getEyeY() - bolt.getY();
      double dz = target.getZ() - bolt.getZ();
      bolt.shoot(dx, dy, dz, 2.0F, 0.0F);
      bolt.setSilent(true);
      bolt.setBaseDamage(5.0);
      bolt.setKnockback(5);
      bolt.setSecondsOnFire(100);
      entity.level().addFreshEntity(bolt);
      entity.level()
         .playSound(
            null,
            entity.getX(),
            entity.getY(),
            entity.getZ(),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.blaze.shoot")),
            SoundSource.PLAYERS,
            1.0F,
            1.0F / (RandomSource.create().nextFloat() * 0.5F + 1.0F)
         );
      return bolt;
   }
}
