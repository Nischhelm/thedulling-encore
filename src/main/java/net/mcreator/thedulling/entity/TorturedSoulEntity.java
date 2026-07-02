package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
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
public class TorturedSoulEntity extends AbstractArrow implements ItemSupplier {
   public static final ItemStack PROJECTILE_ITEM = new ItemStack((ItemLike)ThedullingModBlocks.YVXZBLOCK.get());
   private static final float BASE_SPEED = 0.35F;
   private static final int LIFETIME_TICKS = 300;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final ResourceKey<DamageType> HERETIC_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "heretic_damage")
   );
   private static final ResourceLocation SPLAT_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "splat");

   public TorturedSoulEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends TorturedSoulEntity>)ThedullingModEntities.TORTURED_SOUL.get(), world);
   }

   public TorturedSoulEntity(EntityType<? extends TorturedSoulEntity> type, Level world) {
      super(type, world);
      this.initBolt();
   }

   public TorturedSoulEntity(EntityType<? extends TorturedSoulEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
      this.initBolt();
   }

   public TorturedSoulEntity(EntityType<? extends TorturedSoulEntity> type, LivingEntity shooter, Level world) {
      super(type, shooter, world);
      this.initBolt();
   }

   private boolean isPlayerOwned() {
      return this.getOwner() instanceof Player;
   }

   private void initBolt() {
      this.pickup = Pickup.DISALLOWED;
      this.setBaseDamage(0.0);
      this.setKnockback(0);
      this.setCritArrow(false);
      this.setPierceLevel((byte)0);
      this.setNoGravity(true);
      this.refreshDimensions();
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

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
   }

   protected boolean canHitEntity(Entity entity) {
      if (!super.canHitEntity(entity)) {
         return false;
      } else {
         Entity owner = this.getOwner();
         if (owner != null && entity == owner) {
            return false;
         } else {
            return this.isPlayerOwned() ? true : !entity.getType().is(DULL_TAG);
         }
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide && this.tickCount >= 300) {
         this.discard();
      } else {
         if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SQUID_INK, this.getX(), this.getY(), this.getZ(), 1, 0.02, 0.02, 0.02, 0.0);
         }
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      if (!this.level().isClientSide) {
         this.discard();
      }
   }

   protected void onHitEntity(EntityHitResult hit) {
      if (!this.level().isClientSide) {
         Entity target = hit.getEntity();
         Entity owner = this.getOwner();
         if (owner == null || target != owner) {
            if (this.isPlayerOwned() || !target.getType().is(DULL_TAG)) {
               SoundEvent splat = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(SPLAT_SOUND_ID);
               if (splat != null) {
                  this.level().playSound(null, this.blockPosition(), splat, SoundSource.PLAYERS, 0.2F, 0.2F);
               }

               if (target instanceof LivingEntity living) {
                  living.hurt(this.makeHereticDamage(), 10.0F);
                  living.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.TENEBROUS_CURSE.get(), 200, 0, false, true, true));
               }

               this.discard();
            }
         }
      }
   }

   private DamageSource makeHereticDamage() {
      Reference<DamageType> holder = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HERETIC_DAMAGE);
      Entity owner = this.getOwner();
      return new DamageSource(holder, this, owner);
   }

   public static TorturedSoulEntity shoot(Level world, LivingEntity shooter) {
      TorturedSoulEntity bolt = new TorturedSoulEntity((EntityType<? extends TorturedSoulEntity>)ThedullingModEntities.TORTURED_SOUL.get(), shooter, world);
      Vec3 look = shooter.getViewVector(1.0F);
      bolt.shoot(look.x, look.y, look.z, 0.35F, 0.0F);
      bolt.setSilent(true);
      world.addFreshEntity(bolt);
      return bolt;
   }

   public static TorturedSoulEntity shootAt(LivingEntity shooter, LivingEntity target) {
      Level world = shooter.level();
      TorturedSoulEntity bolt = new TorturedSoulEntity((EntityType<? extends TorturedSoulEntity>)ThedullingModEntities.TORTURED_SOUL.get(), shooter, world);
      double dx = target.getX() - shooter.getX();
      double dy = target.getY() + (double)target.getEyeHeight() - (shooter.getY() + (double)shooter.getEyeHeight());
      double dz = target.getZ() - shooter.getZ();
      bolt.shoot(dx, dy, dz, 0.35F, 0.0F);
      bolt.setSilent(true);
      world.addFreshEntity(bolt);
      return bolt;
   }
}
