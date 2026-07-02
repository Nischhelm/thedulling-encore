package net.mcreator.thedulling.entity;

import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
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
public class WyrdshotEntity extends AbstractArrow implements ItemSupplier {
   public static final ItemStack PROJECTILE_ITEM = new ItemStack((ItemLike)ThedullingModBlocks.WYRD_BLOOM.get());
   private static final float WYRDSHOT_VELOCITY = 2.8F;
   private static final float WYRDSHOT_INACCURACY = 6.0F;
   private static final double WYRDSHOT_DAMAGE = 4.0;
   private static final int WYRDSHOT_KNOCKBACK = 2;
   private static final int MAX_LIFETIME_TICKS = 70;
   private int age;

   public WyrdshotEntity(SpawnEntity packet, Level world) {
      super((EntityType)ThedullingModEntities.WYRDSHOT.get(), world);
   }

   public WyrdshotEntity(EntityType<? extends WyrdshotEntity> type, Level world) {
      super(type, world);
   }

   public WyrdshotEntity(EntityType<? extends WyrdshotEntity> type, double x, double y, double z, Level world) {
      super(type, x, y, z, world);
   }

   public WyrdshotEntity(EntityType<? extends WyrdshotEntity> type, LivingEntity entity, Level world) {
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
      if (!this.level().isClientSide) {
         if (hit.getEntity() instanceof Player p && p.isAlive()) {
            this.placeSwardtanglePlusAdjacents(footBlockOf(p));
         }

         this.discard();
      }
   }

   protected void onHitBlock(BlockHitResult hit) {
      super.onHitBlock(hit);
      if (!this.level().isClientSide) {
         BlockPos center = hit.getBlockPos().relative(hit.getDirection());
         this.placeSwardtanglePlusAdjacents(center);
         this.discard();
      }
   }

   private static BlockPos footBlockOf(Player p) {
      return BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ());
   }

   private void placeSwardtanglePlusAdjacents(BlockPos center) {
      BlockPos[] targets = new BlockPos[]{center, center.east(), center.west(), center.north(), center.south()};

      for (BlockPos base : targets) {
         this.tryPlaceSwardtangleNearY(base);
      }
   }

   private void tryPlaceSwardtangleNearY(BlockPos base) {
      BlockState tangle = ((Block)ThedullingModBlocks.SWARDTANGLE.get()).defaultBlockState();
      BlockPos[] tries = new BlockPos[]{base, base.above(), base.below()};

      for (BlockPos pos : tries) {
         if (this.level().isInWorldBounds(pos) && this.level().isEmptyBlock(pos) && tangle.canSurvive(this.level(), pos)) {
            this.level().setBlock(pos, tangle, 3);
            break;
         }
      }
   }

   @Nullable
   protected EntityHitResult findHitEntity(Vec3 projectilePosition, Vec3 deltaPosition) {
      double d0 = Double.MAX_VALUE;
      Entity entity = null;
      AABB lookupBox = this.getBoundingBox().expandTowards(deltaPosition).inflate(1.0);

      for (Entity entity1 : this.level().getEntities(this, lookupBox, x$0 -> this.canHitEntity(x$0))) {
         if (entity1 != this.getOwner()) {
            AABB aabb = entity1.getBoundingBox();
            if (aabb.intersects(lookupBox)) {
               double d1 = projectilePosition.distanceToSqr(projectilePosition);
               if (d1 < d0) {
                  entity = entity1;
                  d0 = d1;
               }
            }
         }
      }

      return entity == null ? null : new EntityHitResult(entity);
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.inGround) {
            this.discard();
            return;
         }

         if (++this.age > 70) {
            this.discard();
            return;
         }
      }
   }

   public static WyrdshotEntity shoot(LivingEntity shooter, LivingEntity target) {
      WyrdshotEntity proj = new WyrdshotEntity((EntityType<? extends WyrdshotEntity>)ThedullingModEntities.WYRDSHOT.get(), shooter, shooter.level());
      double dx = target.getX() - shooter.getX();
      double dz = target.getZ() - shooter.getZ();
      double dy = target.getY() + (double)target.getEyeHeight() - 0.1 - shooter.getEyeY();
      proj.shoot(dx, dy + Math.hypot(dx, dz) * 0.2F, dz, 2.8F, 6.0F);
      proj.setSilent(true);
      proj.setCritArrow(false);
      proj.setBaseDamage(4.0);
      proj.setKnockback(2);
      shooter.level().addFreshEntity(proj);
      shooter.level()
         .playSound(
            null,
            shooter.getX(),
            shooter.getY(),
            shooter.getZ(),
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullshot")),
            SoundSource.PLAYERS,
            0.9F,
            0.95F + RandomSource.create().nextFloat() * 0.1F
         );
      return proj;
   }

   public static WyrdshotEntity shoot(Level world, LivingEntity shooter, RandomSource rng) {
      return shootWorld(world, shooter, rng, 2.8F, 4.0, 2);
   }

   public static WyrdshotEntity shoot(Level world, LivingEntity shooter, RandomSource rng, float pullingPower) {
      float vel = Math.min(2.8F + pullingPower * 0.3F, 3.6F);
      return shootWorld(world, shooter, rng, vel, 4.0, 2);
   }

   private static WyrdshotEntity shootWorld(Level world, LivingEntity shooter, RandomSource rng, float velocity, double damage, int knockback) {
      WyrdshotEntity proj = new WyrdshotEntity((EntityType<? extends WyrdshotEntity>)ThedullingModEntities.WYRDSHOT.get(), shooter, world);
      Vec3 look = shooter.getViewVector(1.0F);
      proj.shoot(look.x, look.y, look.z, velocity, 6.0F);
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
         0.9F,
         0.95F + rng.nextFloat() * 0.1F
      );
      return proj;
   }
}
