package net.mcreator.thedulling.entity;

import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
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
public class ShadowSpitEntity extends AbstractArrow implements ItemSupplier {
   public static final ItemStack PROJECTILE_ITEM = new ItemStack((ItemLike)ThedullingModBlocks.YVXZBLOCK.get());
   private static final ResourceLocation PHANTOM_BITE = ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.bite");
   private static final float SPIT_VELOCITY = 1.6F;
   private static final float SPIT_INACCURACY = 0.0F;
   private static final double SPIT_BASE_DAMAGE = 6.5;
   private static final int SPIT_KNOCKBACK = 1;

   public ShadowSpitEntity(SpawnEntity packet, Level world) {
      super((EntityType)ThedullingModEntities.SHADOW_SPIT.get(), world);
   }

   public ShadowSpitEntity(EntityType<? extends ShadowSpitEntity> type, Level world) {
      super(type, world);
   }

   public ShadowSpitEntity(EntityType<? extends ShadowSpitEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
   }

   public ShadowSpitEntity(EntityType<? extends ShadowSpitEntity> type, LivingEntity entity, Level world) {
      super(type, entity, world);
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

   protected void doPostHurtEffects(LivingEntity entity) {
      super.doPostHurtEffects(entity);
      entity.setArrowCount(Math.max(0, entity.getArrowCount() - 1));
   }

   protected void onHitEntity(EntityHitResult hit) {
      super.onHitEntity(hit);
      Entity e = hit.getEntity();
      if (!this.level().isClientSide) {
         this.level()
            .playSound(
               null,
               e.blockPosition(),
               (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.bite")),
               SoundSource.HOSTILE,
               1.0F,
               1.0F
            );
         if (e instanceof Player p && !p.getAbilities().instabuild && this.random.nextBoolean()) {
            p.stopUsingItem();
            int slot = p.getInventory().selected;
            ItemStack held = p.getMainHandItem();
            if (!held.isEmpty()) {
               ItemStack drop = held.copy();
               p.getInventory().setItem(slot, ItemStack.EMPTY);
               p.inventoryMenu.broadcastChanges();
               ItemEntity it = new ItemEntity(this.level(), p.getX(), p.getY() + 0.5, p.getZ(), drop);
               it.setDeltaMovement(this.getDeltaMovement().scale(0.15).add(0.0, 0.15, 0.0));
               it.setDefaultPickUpDelay();
               this.level().addFreshEntity(it);
            }
         }

         this.discard();
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (!this.level().isClientSide) {
         this.level().playSound(null, hit.getBlockPos(), (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(PHANTOM_BITE), SoundSource.HOSTILE, 1.0F, 1.0F);
         this.discard();
      }
   }

   @Nullable
   protected EntityHitResult findHitEntity(Vec3 projectilePosition, Vec3 deltaPosition) {
      double d0 = Double.MAX_VALUE;
      Entity entity = null;
      AABB lookupBox = this.getBoundingBox().expandTowards(deltaPosition).inflate(1.0);

      for (Entity candidate : this.level().getEntities(this, lookupBox, x$0 -> this.canHitEntity(x$0))) {
         if (candidate != this.getOwner()) {
            AABB aabb = candidate.getBoundingBox();
            if (aabb.intersects(lookupBox)) {
               double d1 = projectilePosition.distanceToSqr(projectilePosition);
               if (d1 < d0) {
                  entity = candidate;
                  d0 = d1;
               }
            }
         }
      }

      return entity == null ? null : new EntityHitResult(entity);
   }

   public void tick() {
      super.tick();
      if (this.inGround && !this.level().isClientSide) {
         this.discard();
      }
   }

   public static ShadowSpitEntity shoot(Level world, LivingEntity shooter, RandomSource rng) {
      return shoot(world, shooter, rng, 1.6F, 6.5, 1);
   }

   public static ShadowSpitEntity shoot(Level world, LivingEntity shooter, RandomSource rng, float pullingPower) {
      float vel = Math.min(1.6F * Math.max(0.75F, pullingPower), 2.0F);
      return shoot(world, shooter, rng, vel, 6.5, 1);
   }

   public static ShadowSpitEntity shoot(Level world, LivingEntity shooter, RandomSource rng, float velocity, double damage, int knockback) {
      ShadowSpitEntity spit = new ShadowSpitEntity((EntityType<? extends ShadowSpitEntity>)ThedullingModEntities.SHADOW_SPIT.get(), shooter, world);
      spit.shoot(shooter.getViewVector(1.0F).x, shooter.getViewVector(1.0F).y, shooter.getViewVector(1.0F).z, velocity, 0.0F);
      spit.setSilent(true);
      spit.setCritArrow(false);
      spit.setBaseDamage(damage);
      spit.setKnockback(Math.max(0, knockback));
      world.addFreshEntity(spit);
      world.playSound(
         null,
         shooter.getX(),
         shooter.getY(),
         shooter.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "whispering")),
         SoundSource.PLAYERS,
         0.8F,
         0.95F + rng.nextFloat() * 0.1F
      );
      return spit;
   }

   public static ShadowSpitEntity shoot(LivingEntity shooter, LivingEntity target) {
      ShadowSpitEntity spit = new ShadowSpitEntity((EntityType<? extends ShadowSpitEntity>)ThedullingModEntities.SHADOW_SPIT.get(), shooter, shooter.level());
      double dx = target.getX() - shooter.getX();
      double dz = target.getZ() - shooter.getZ();
      double dy = target.getY() + (double)target.getEyeHeight() - 1.1;
      spit.shoot(dx, dy - spit.getY() + Math.hypot(dx, dz) * 0.2F, dz, 1.6F, 0.0F);
      spit.setSilent(true);
      spit.setCritArrow(false);
      spit.setBaseDamage(6.5);
      spit.setKnockback(1);
      shooter.level().addFreshEntity(spit);
      shooter.level()
         .playSound(
            null,
            shooter.getX(),
            shooter.getY(),
            shooter.getZ(),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "whispering")),
            SoundSource.PLAYERS,
            0.8F,
            0.95F + RandomSource.create().nextFloat() * 0.1F
         );
      return spit;
   }
}
