package net.mcreator.thedulling.entity;

import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class IncredisporeEntity extends AbstractArrow implements ItemSupplier {
   public static final ItemStack PROJECTILE_ITEM = new ItemStack((ItemLike)ThedullingModItems.DULLSPORE.get());

   public IncredisporeEntity(SpawnEntity packet, Level world) {
      super((EntityType)ThedullingModEntities.INCREDISPORE.get(), world);
   }

   public IncredisporeEntity(EntityType<? extends IncredisporeEntity> type, Level world) {
      super(type, world);
   }

   public IncredisporeEntity(EntityType<? extends IncredisporeEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
   }

   public IncredisporeEntity(EntityType<? extends IncredisporeEntity> type, LivingEntity shooter, Level world) {
      super(type, shooter, world);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   @OnlyIn(Dist.CLIENT)
   public ItemStack getItem() {
      return PROJECTILE_ITEM;
   }

   protected ItemStack getPickupItem() {
      return ItemStack.EMPTY;
   }

   protected boolean canHitEntity(Entity entity) {
      return false;
   }

   @Nullable
   protected EntityHitResult findHitEntity(Vec3 projPos, Vec3 delta) {
      return null;
   }

   public void tick() {
      super.tick();
      if (this.inGround) {
         this.discard();
      }

      if (this.tickCount > 200) {
         this.discard();
      }
   }

   protected void onHitEntity(EntityHitResult hit) {
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      Vec3 at = new Vec3((double)hit.getBlockPos().getX() + 0.5, (double)hit.getBlockPos().getY() + 0.5, (double)hit.getBlockPos().getZ() + 0.5);
      spawnGasCloud(this.level(), at, this.getOwner());
      this.discard();
   }

   private static void spawnGasCloud(LevelAccessor levelAcc, Vec3 at, @Nullable Entity owner) {
      if (levelAcc instanceof Level level && !level.isClientSide) {
         AreaEffectCloud cloud = new AreaEffectCloud(level, at.x, at.y, at.z);
         cloud.setRadius(4.0F);
         cloud.setRadiusPerTick(0.0F);
         cloud.setDuration(200);
         cloud.setWaitTime(0);
         cloud.setParticle(ParticleTypes.SMOKE);
         cloud.setOwner(owner instanceof LivingEntity le ? le : null);
         cloud.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.HERETIC.get(), 40, 0, false, true, true));
         level.addFreshEntity(cloud);
         level.playSound(
            null,
            new BlockPos((int)at.x, (int)at.y, (int)at.z),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.campfire.crackle")),
            SoundSource.AMBIENT,
            0.5F,
            1.0F
         );
         return;
      }
   }

   public static IncredisporeEntity shoot(Level world, LivingEntity shooter, RandomSource rand) {
      return shoot(world, shooter, rand, 1.0F, 5.0, 5);
   }

   public static IncredisporeEntity shoot(Level world, LivingEntity shooter, RandomSource rand, float pullingPower) {
      return shoot(world, shooter, rand, pullingPower * 1.0F, 5.0, 5);
   }

   public static IncredisporeEntity shoot(Level world, LivingEntity shooter, RandomSource rand, float power, double damage, int knockback) {
      IncredisporeEntity proj = new IncredisporeEntity((EntityType<? extends IncredisporeEntity>)ThedullingModEntities.INCREDISPORE.get(), shooter, world);
      proj.shoot(shooter.getViewVector(1.0F).x, shooter.getViewVector(1.0F).y, shooter.getViewVector(1.0F).z, power * 2.0F, 0.0F);
      proj.setSilent(true);
      proj.setCritArrow(false);
      proj.setBaseDamage(damage);
      proj.setKnockback(knockback);
      world.addFreshEntity(proj);
      world.playSound(
         null,
         shooter.getX(),
         shooter.getY(),
         shooter.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot")),
         SoundSource.PLAYERS,
         1.0F,
         1.0F / (rand.nextFloat() * 0.5F + 1.0F) + power / 2.0F
      );
      return proj;
   }

   public static IncredisporeEntity shoot(LivingEntity shooter, LivingEntity target) {
      IncredisporeEntity proj = new IncredisporeEntity(
         (EntityType<? extends IncredisporeEntity>)ThedullingModEntities.INCREDISPORE.get(), shooter, shooter.level()
      );
      double dx = target.getX() - shooter.getX();
      double dz = target.getZ() - shooter.getZ();
      double dy = target.getY() + (double)target.getEyeHeight() - 1.1;
      proj.shoot(dx, dy - proj.getY() + Math.hypot(dx, dz) * 0.2F, dz, 2.0F, 12.0F);
      proj.setSilent(true);
      proj.setBaseDamage(5.0);
      proj.setKnockback(5);
      proj.setCritArrow(false);
      shooter.level().addFreshEntity(proj);
      shooter.level()
         .playSound(
            null,
            shooter.getX(),
            shooter.getY(),
            shooter.getZ(),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot")),
            SoundSource.PLAYERS,
            1.0F,
            1.0F / (RandomSource.create().nextFloat() * 0.5F + 1.0F)
         );
      return proj;
   }
}
