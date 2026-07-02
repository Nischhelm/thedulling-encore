package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

@OnlyIn(
   value = Dist.CLIENT,
   _interface = ItemSupplier.class
)
public class ThoriumArrowProjectileEntity extends AbstractArrow implements ItemSupplier {
   public static final ItemStack PROJECTILE_ITEM = new ItemStack(Items.ARROW);

   public ThoriumArrowProjectileEntity(SpawnEntity packet, Level world) {
      super((EntityType)ThedullingModEntities.THORIUM_ARROW_PROJECTILE.get(), world);
   }

   public ThoriumArrowProjectileEntity(EntityType<? extends ThoriumArrowProjectileEntity> type, Level world) {
      super(type, world);
   }

   public ThoriumArrowProjectileEntity(EntityType<? extends ThoriumArrowProjectileEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
   }

   public ThoriumArrowProjectileEntity(EntityType<? extends ThoriumArrowProjectileEntity> type, LivingEntity entity, Level world) {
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
      return new ItemStack((ItemLike)ThedullingModItems.THORIUM_ARROW.get());
   }

   protected void doPostHurtEffects(LivingEntity entity) {
      super.doPostHurtEffects(entity);
   }

   public static ThoriumArrowProjectileEntity shoot(Level world, LivingEntity shooter, RandomSource random) {
      return shoot(world, shooter, random, 1.0F);
   }

   public static ThoriumArrowProjectileEntity shoot(Level world, LivingEntity shooter, RandomSource random, float pullingPower) {
      ThoriumArrowProjectileEntity arrow = new ThoriumArrowProjectileEntity(
         (EntityType<? extends ThoriumArrowProjectileEntity>)ThedullingModEntities.THORIUM_ARROW_PROJECTILE.get(), shooter, world
      );
      arrow.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, pullingPower * 3.0F, 1.0F);
      arrow.setBaseDamage(2.0);
      arrow.setKnockback(0);
      arrow.setCritArrow(pullingPower >= 1.0F);
      world.addFreshEntity(arrow);
      world.playSound(
         null,
         shooter.getX(),
         shooter.getY(),
         shooter.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.arrow.shoot")),
         SoundSource.PLAYERS,
         1.0F,
         1.0F / (random.nextFloat() * 0.5F + 1.0F) + pullingPower / 2.0F
      );
      return arrow;
   }

   public static ThoriumArrowProjectileEntity shoot(Level world, LivingEntity entity, RandomSource random, float power, double damage, int knockback) {
      ThoriumArrowProjectileEntity entityarrow = new ThoriumArrowProjectileEntity(
         (EntityType<? extends ThoriumArrowProjectileEntity>)ThedullingModEntities.THORIUM_ARROW_PROJECTILE.get(), entity, world
      );
      entityarrow.shoot(entity.getViewVector(1.0F).x, entity.getViewVector(1.0F).y, entity.getViewVector(1.0F).z, power * 2.0F, 0.0F);
      entityarrow.setSilent(true);
      entityarrow.setCritArrow(true);
      entityarrow.setBaseDamage(damage);
      entityarrow.setKnockback(knockback);
      world.addFreshEntity(entityarrow);
      world.playSound(
         null,
         entity.getX(),
         entity.getY(),
         entity.getZ(),
         (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.arrow.shoot")),
         SoundSource.PLAYERS,
         1.0F,
         1.0F / (random.nextFloat() * 0.5F + 1.0F) + power / 2.0F
      );
      return entityarrow;
   }

   public static ThoriumArrowProjectileEntity shoot(LivingEntity shooter, LivingEntity target) {
      ThoriumArrowProjectileEntity arrow = new ThoriumArrowProjectileEntity(
         (EntityType<? extends ThoriumArrowProjectileEntity>)ThedullingModEntities.THORIUM_ARROW_PROJECTILE.get(), shooter, shooter.level()
      );
      double dx = target.getX() - shooter.getX();
      double dy = target.getEyeY() - 1.1;
      double dz = target.getZ() - shooter.getZ();
      arrow.shoot(dx, dy - arrow.getY() + Math.hypot(dx, dz) * 0.2, dz, 1.6F, 14.0F);
      arrow.setBaseDamage(2.0);
      arrow.setKnockback(0);
      arrow.setCritArrow(false);
      shooter.level().addFreshEntity(arrow);
      shooter.level()
         .playSound(
            null,
            shooter.getX(),
            shooter.getY(),
            shooter.getZ(),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.arrow.shoot")),
            SoundSource.PLAYERS,
            1.0F,
            1.0F / (RandomSource.create().nextFloat() * 0.5F + 1.0F)
         );
      return arrow;
   }
}
