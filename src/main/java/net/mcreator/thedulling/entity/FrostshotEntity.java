package net.mcreator.thedulling.entity;

import java.util.List;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class FrostshotEntity extends ThrowableItemProjectile {
   private static final int DESPAWN_TICKS = 100;

   public FrostshotEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends FrostshotEntity>)ThedullingModEntities.FROSTSHOT.get(), world);
   }

   public FrostshotEntity(EntityType<? extends FrostshotEntity> type, Level world) {
      super(type, world);
      this.setNoGravity(true);
   }

   public FrostshotEntity(EntityType<? extends FrostshotEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
      this.setNoGravity(true);
   }

   public FrostshotEntity(EntityType<? extends FrostshotEntity> type, LivingEntity shooter, Level world) {
      super(type, shooter, world);
      this.setNoGravity(true);
   }

   protected Item getDefaultItem() {
      return Items.BLUE_ICE;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void tick() {
      this.setNoGravity(true);
      super.tick();
      if (!this.level().isClientSide && this.tickCount >= 100) {
         this.discard();
      } else {
         if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel && this.random.nextInt(3) != 0) {
            serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY(), this.getZ(), 1, 0.05, 0.05, 0.05, 0.0);
         }
      }
   }

   protected void onHit(HitResult result) {
      if (result.getType() == Type.BLOCK) {
         if (!this.level().isClientSide) {
            this.level()
               .playSound(
                  null,
                  this.getX(),
                  this.getY(),
                  this.getZ(),
                  (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.amethyst_cluster.break")),
                  SoundSource.HOSTILE,
                  1.0F,
                  0.5F
               );
            this.frostImpact();
         }

         this.discard();
      }
   }

   protected boolean canHitEntity(Entity entity) {
      return false;
   }

   private static boolean isDull(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (e.getAttributes() == null) {
         return false;
      } else if (ThedullingModAttributes.DULL == null) {
         return false;
      } else if (ThedullingModAttributes.DULL.get() == null) {
         return false;
      } else if (!e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())) {
         return false;
      } else {
         return e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()) == null
            ? false
            : e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
      }
   }

   private static boolean dullEntityOccupiesBlock(Level level, BlockPos pos) {
      AABB blockBox = new AABB(pos);
      return !level.getEntitiesOfClass(LivingEntity.class, blockBox, FrostshotEntity::isDull).isEmpty();
   }

   private void frostImpact() {
      Level level = this.level();
      BlockPos center = this.blockPosition();
      RandomSource rand = this.random;
      int r = 1 + rand.nextInt(2);

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               double d2 = (double)(dx * dx + dy * dy + dz * dz);
               if (!(d2 > (double)(r * r) + 0.25)) {
                  BlockPos pos = center.offset(dx, dy, dz);
                  if (level.isLoaded(pos)) {
                     BlockState state = level.getBlockState(pos);
                     boolean isAir = state.isAir();
                     boolean isLiquidBlock = state.getBlock() instanceof LiquidBlock;
                     if (isAir || isLiquidBlock) {
                        BlockState toPlace;
                        if (state.getFluidState().is(FluidTags.WATER)) {
                           toPlace = Blocks.PACKED_ICE.defaultBlockState();
                        } else if (state.getFluidState().is(FluidTags.LAVA)) {
                           toPlace = Blocks.OBSIDIAN.defaultBlockState();
                        } else {
                           toPlace = Blocks.ICE.defaultBlockState();
                        }

                        level.setBlock(pos, toPlace, 3);
                        if (level instanceof ServerLevel serverLevel) {
                           serverLevel.sendParticles(
                              ParticleTypes.SNOWFLAKE, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 1, 0.1, 0.1, 0.1, 0.0
                           );
                        }
                     }
                  }
               }
            }
         }
      }

      AABB box = new AABB(center).inflate((double)r + 0.5);
      List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive());
      Entity owner = this.getOwner();

      for (LivingEntity le : victims) {
         DamageSource dmg = owner != null ? this.damageSources().indirectMagic(this, owner) : this.damageSources().magic();
         le.hurt(dmg, 3.0F);
         le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
      }
   }

   public static FrostshotEntity shoot(Level world, LivingEntity shooter, RandomSource random) {
      return shoot(world, shooter, random, 1.0F);
   }

   public static FrostshotEntity shoot(Level world, LivingEntity shooter, RandomSource random, float power) {
      FrostshotEntity proj = new FrostshotEntity((EntityType<? extends FrostshotEntity>)ThedullingModEntities.FROSTSHOT.get(), shooter, world);
      proj.setPos(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
      proj.setNoGravity(true);
      proj.shoot(shooter.getViewVector(1.0F).x, shooter.getViewVector(1.0F).y, shooter.getViewVector(1.0F).z, power * 2.0F, 0.0F);
      proj.setSilent(true);
      world.addFreshEntity(proj);
      world.playSound(
         null,
         shooter.getX(),
         shooter.getY(),
         shooter.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.snowball.throw")),
         SoundSource.PLAYERS,
         1.0F,
         1.0F / (random.nextFloat() * 0.4F + 0.8F)
      );
      return proj;
   }

   public static FrostshotEntity shoot(LivingEntity shooter, LivingEntity target) {
      Level world = shooter.level();
      FrostshotEntity proj = new FrostshotEntity((EntityType<? extends FrostshotEntity>)ThedullingModEntities.FROSTSHOT.get(), shooter, world);
      proj.setPos(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
      proj.setNoGravity(true);
      double dx = target.getX() - shooter.getX();
      double dy = target.getEyeY() - proj.getY();
      double dz = target.getZ() - shooter.getZ();
      proj.shoot(dx, dy, dz, 2.0F, 0.0F);
      proj.setSilent(true);
      world.addFreshEntity(proj);
      world.playSound(
         null,
         shooter.getX(),
         shooter.getY(),
         shooter.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.snowball.throw")),
         SoundSource.PLAYERS,
         1.0F,
         1.0F / (RandomSource.create().nextFloat() * 0.4F + 0.8F)
      );
      return proj;
   }
}
