package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

@OnlyIn(
   value = Dist.CLIENT,
   _interface = ItemSupplier.class
)
public class ObsidianBlastEntity extends AbstractArrow implements ItemSupplier {
   public static final ItemStack PROJECTILE_ITEM = new ItemStack((ItemLike)ThedullingModBlocks.EXOTIC_OBSIDIAN.get());
   private static final float EXPLOSION_POWER = 2.0F;
   private static final double EFFECT_RADIUS = 4.0;
   private static final int LEVITATION_DURATION_TICKS = 80;
   private static final int LEVITATION_AMPLIFIER = 1;
   private static final int MAX_LIFETIME_TICKS = 200;
   private int life;

   public ObsidianBlastEntity(SpawnEntity packet, Level world) {
      super((EntityType)ThedullingModEntities.OBSIDIAN_BLAST.get(), world);
      this.initBoltDefaults();
   }

   public ObsidianBlastEntity(EntityType<? extends ObsidianBlastEntity> type, Level world) {
      super(type, world);
      this.initBoltDefaults();
   }

   public ObsidianBlastEntity(EntityType<? extends ObsidianBlastEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
      this.initBoltDefaults();
   }

   public ObsidianBlastEntity(EntityType<? extends ObsidianBlastEntity> type, LivingEntity entity, Level world) {
      super(type, entity, world);
      this.initBoltDefaults();
   }

   private void initBoltDefaults() {
      this.pickup = Pickup.DISALLOWED;
      this.setNoGravity(true);
      this.setCritArrow(false);
      this.setPierceLevel((byte)0);
      this.life = 0;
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

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         this.life++;
         if (this.life > 200) {
            this.discard();
         }
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      if (!this.level().isClientSide) {
         this.explodeAndLevitate();
         this.discard();
      }
   }

   protected void onHitEntity(EntityHitResult hit) {
      if (!this.level().isClientSide) {
         this.explodeAndLevitate();
         this.discard();
      }
   }

   private void explodeAndLevitate() {
      Level level = this.level();
      level.explode(this, this.getX(), this.getY(), this.getZ(), 2.0F, ExplosionInteraction.TNT);
      AABB box = new AABB(this.getX() - 4.0, this.getY() - 4.0, this.getZ() - 4.0, this.getX() + 4.0, this.getY() + 4.0, this.getZ() + 4.0);

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
         if (e.isAlive() && !isDull(e)) {
            e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 80, 1));
         }
      }
   }

   private static boolean isDull(LivingEntity e) {
      if (ThedullingModAttributes.DULL != null && ThedullingModAttributes.DULL.get() != null) {
         return e.getAttributes() != null && e.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? e.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            : false;
      } else {
         return false;
      }
   }

   public static ObsidianBlastEntity shoot(Level world, LivingEntity entity, RandomSource source) {
      return shoot(world, entity, source, 1.0F);
   }

   public static ObsidianBlastEntity shoot(Level world, LivingEntity entity, RandomSource source, float pullingPower) {
      return shoot(world, entity, source, pullingPower * 1.0F, 0.0, 0);
   }

   public static ObsidianBlastEntity shoot(Level world, LivingEntity entity, RandomSource random, float power, double damage, int knockback) {
      ObsidianBlastEntity bolt = new ObsidianBlastEntity((EntityType<? extends ObsidianBlastEntity>)ThedullingModEntities.OBSIDIAN_BLAST.get(), entity, world);
      bolt.shoot(entity.getViewVector(1.0F).x, entity.getViewVector(1.0F).y, entity.getViewVector(1.0F).z, power * 2.0F, 0.0F);
      bolt.setSilent(true);
      bolt.setBaseDamage(0.0);
      bolt.setKnockback(0);
      world.addFreshEntity(bolt);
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
      return bolt;
   }

   public static ObsidianBlastEntity shoot(LivingEntity entity, LivingEntity target) {
      ObsidianBlastEntity bolt = new ObsidianBlastEntity(
         (EntityType<? extends ObsidianBlastEntity>)ThedullingModEntities.OBSIDIAN_BLAST.get(), entity, entity.level()
      );
      double dx = target.getX() - entity.getX();
      double dy = target.getY() + (double)target.getEyeHeight() - 1.1;
      double dz = target.getZ() - entity.getZ();
      bolt.shoot(dx, dy - bolt.getY() + Math.hypot(dx, dz) * 0.2F, dz, 2.0F, 12.0F);
      bolt.setSilent(true);
      bolt.setBaseDamage(0.0);
      bolt.setKnockback(0);
      bolt.setCritArrow(false);
      entity.level().addFreshEntity(bolt);
      entity.level()
         .playSound(
            null,
            entity.getX(),
            entity.getY(),
            entity.getZ(),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.arrow.shoot")),
            SoundSource.PLAYERS,
            1.0F,
            1.0F / (RandomSource.create().nextFloat() * 0.5F + 1.0F)
         );
      return bolt;
   }

   @EventBusSubscriber(
      modid = "thedulling"
   )
   public static class ObsidianBlastExplosionImmunity {
      @SubscribeEvent
      public static void onLivingHurt(LivingHurtEvent event) {
         if (event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            Entity src = event.getSource().getEntity();
            Entity direct = event.getSource().getDirectEntity();
            boolean fromThis = src instanceof ObsidianBlastEntity || direct instanceof ObsidianBlastEntity;
            if (fromThis) {
               LivingEntity victim = event.getEntity();
               if (ObsidianBlastEntity.isDull(victim)) {
                  event.setAmount(0.0F);
               }
            }
         }
      }
   }
}
