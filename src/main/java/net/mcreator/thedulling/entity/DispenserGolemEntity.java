package net.mcreator.thedulling.entity;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.animation.AnimationController.State;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class DispenserGolemEntity extends AbstractGolem implements GeoEntity, MenuProvider {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DispenserGolemEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DispenserGolemEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DispenserGolemEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final String NBT_INV = "thedulling_dispenser_golem_inv";
   private final SimpleContainer inventory = new SimpleContainer(27);
   private final LazyOptional<IItemHandler> itemHandler = LazyOptional.of(() -> new InvWrapper(this.inventory));
   private static final int FIRE_RATE_TICKS = 10;
   private static final float NO_CONSUME_CHANCE = 0.2F;
   private int shootCooldown = 0;
   private int retargetCooldown = 0;
   private final Random shootRng = new Random();
   String prevAnim = "empty";

   public DispenserGolemEntity(SpawnEntity packet, Level world) {
      this((EntityType<DispenserGolemEntity>)ThedullingModEntities.DISPENSER_GOLEM.get(), world);
   }

   public DispenserGolemEntity(EntityType<DispenserGolemEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.0F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "dispensergolem1");
   }

   public Component getDisplayName() {
      return Component.translatable("entity.thedulling.dispenser_golem");
   }

   public InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (player != null && player.isCrouching()) {
         if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
            NetworkHooks.openScreen(sp, this);
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         return super.mobInteract(player, hand);
      }
   }

   public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
      return ChestMenu.threeRows(id, playerInv, this.inventory);
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
      return cap == ForgeCapabilities.ITEM_HANDLER ? this.itemHandler.cast() : super.getCapability(cap, side);
   }

   public void invalidateCaps() {
      super.invalidateCaps();
      this.itemHandler.invalidate();
   }

   protected void registerGoals() {
      super.registerGoals();
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
         public boolean canUse() {
            if (!super.canUse()) {
               return false;
            } else {
               LivingEntity attacker = this.mob.getLastHurtByMob();
               return attacker != null && !(attacker instanceof Player);
            }
         }
      });
      this.targetSelector
         .addGoal(
            2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, e -> e instanceof Enemy && !(e instanceof Player) && e.isAlive())
         );
      this.goalSelector.addGoal(1, new DispenserGolemEntity.DispenserShootGoal(this));
   }

   private void playDispenseFx(ServerLevel level, LivingEntity target) {
      BlockPos p = this.blockPosition();
      Vec3 dir = this.getAimDir(target);
      Direction face = Direction.getNearest(dir.x, dir.y, dir.z);
      level.levelEvent(1000, p, 0);
      level.levelEvent(2000, p, face.get3DDataValue());
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   protected void doPush(Entity e) {
   }

   public boolean isPushedByFluid() {
      return false;
   }

   public void knockback(double strength, double x, double z) {
   }

   public void aiStep() {
      super.aiStep();
      this.setDeltaMovement(Vec3.ZERO);
      this.setNoGravity(true);
      this.getNavigation().stop();
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.stone.break"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "block.stone.break"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else if (source.is(DamageTypes.FALLING_ANVIL)) {
         return false;
      } else if (source.getDirectEntity() instanceof AbstractArrow) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      NonNullList<ItemStack> items = NonNullList.withSize(this.inventory.getContainerSize(), ItemStack.EMPTY);

      for (int i = 0; i < this.inventory.getContainerSize(); i++) {
         items.set(i, this.inventory.getItem(i));
      }

      CompoundTag invTag = new CompoundTag();
      ContainerHelper.saveAllItems(invTag, items);
      compound.put("thedulling_dispenser_golem_inv", invTag);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("thedulling_dispenser_golem_inv")) {
         CompoundTag invTag = compound.getCompound("thedulling_dispenser_golem_inv");
         NonNullList<ItemStack> items = NonNullList.withSize(this.inventory.getContainerSize(), ItemStack.EMPTY);
         ContainerHelper.loadAllItems(invTag, items);

         for (int i = 0; i < items.size(); i++) {
            this.inventory.setItem(i, (ItemStack)items.get(i));
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 8.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 14.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   private LivingEntity findNearestEnemy(ServerLevel level) {
      double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
      AABB box = this.getBoundingBox().inflate(range);
      List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, box, ex -> ex instanceof Enemy && !(ex instanceof Player) && ex.isAlive());
      LivingEntity best = null;
      double bestD = Double.MAX_VALUE;

      for (LivingEntity e : list) {
         double d = this.distanceToSqr(e);
         if (d < bestD) {
            bestD = d;
            best = e;
         }
      }

      return best;
   }

   private void faceTargetYaw(LivingEntity target) {
      double dx = target.getX() - this.getX();
      double dz = target.getZ() - this.getZ();
      float yaw = (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
      this.setYRot(yaw);
      this.setYHeadRot(yaw);
      this.yBodyRot = yaw;
   }

   private Vec3 getAimDir(LivingEntity target) {
      double sx = this.getX();
      double sy = this.getEyeY() - 0.1;
      double sz = this.getZ();
      double tx = target.getX();
      double ty = target.getEyeY();
      double tz = target.getZ();
      Vec3 dir = new Vec3(tx - sx, ty - sy, tz - sz);
      return dir.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : dir.normalize();
   }

   private boolean tryFireOne(ServerLevel level, LivingEntity target) {
      int[] slots = new int[this.inventory.getContainerSize()];
      int n = 0;

      for (int i = 0; i < this.inventory.getContainerSize(); i++) {
         if (!this.inventory.getItem(i).isEmpty()) {
            slots[n++] = i;
         }
      }

      if (n <= 0) {
         return false;
      } else {
         int slot = slots[this.shootRng.nextInt(n)];
         ItemStack stack = this.inventory.getItem(slot);
         if (stack.isEmpty()) {
            return false;
         } else {
            ItemStack one = stack.copy();
            one.setCount(1);
            boolean fired = this.fireItemAtTarget(level, target, one);
            if (!fired) {
               return false;
            } else {
               this.playDispenseFx(level, target);
               boolean consume = this.shootRng.nextFloat() >= 0.2F;
               if (consume) {
                  stack.shrink(1);
                  if (stack.isEmpty()) {
                     this.inventory.setItem(slot, ItemStack.EMPTY);
                  } else {
                     this.inventory.setItem(slot, stack);
                  }
               }

               return true;
            }
         }
      }
   }

   private boolean fireItemAtTarget(ServerLevel level, LivingEntity target, ItemStack one) {
      Item item = one.getItem();
      Vec3 dir = this.getAimDir(target);
      double sx = this.getX();
      double sy = this.getEyeY() - 0.1;
      double sz = this.getZ();
      if (item instanceof ArrowItem ai) {
         AbstractArrow arrow = ai.createArrow(level, one, this);
         arrow.setOwner(this);
         arrow.setPos(sx, sy, sz);
         arrow.shoot(dir.x, dir.y, dir.z, 1.8F, 0.0F);
         level.addFreshEntity(arrow);
         return true;
      } else if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem) {
         ThrownPotion pot = new ThrownPotion(level, this);
         pot.setItem(one);
         pot.setPos(sx, sy, sz);
         pot.shoot(dir.x, dir.y, dir.z, 1.2F, 0.35F);
         level.addFreshEntity(pot);
         return true;
      } else if (one.is(Items.FIRE_CHARGE)) {
         SmallFireball fb = new SmallFireball(level, this, dir.x, dir.y, dir.z);
         fb.setPos(sx, sy, sz);
         fb.shoot(dir.x, dir.y, dir.z, 1.0F, 0.0F);
         level.addFreshEntity(fb);
         return true;
      } else if (one.is(Items.SNOWBALL)) {
         Snowball sb = new Snowball(level, this);
         sb.setPos(sx, sy, sz);
         sb.shoot(dir.x, dir.y, dir.z, 1.6F, 0.0F);
         level.addFreshEntity(sb);
         return true;
      } else if (one.is(Items.EGG)) {
         ThrownEgg egg = new ThrownEgg(level, this);
         egg.setPos(sx, sy, sz);
         egg.shoot(dir.x, dir.y, dir.z, 1.6F, 0.0F);
         level.addFreshEntity(egg);
         return true;
      } else {
         return item instanceof FireworkRocketItem ? this.shootFireworkCrossbowStyle(level, one, dir, sx, sy, sz) : this.spitItem(level, one, dir, sx, sy, sz);
      }
   }

   private boolean spitItem(ServerLevel level, ItemStack one, Vec3 dir, double sx, double sy, double sz) {
      ItemEntity ie = new ItemEntity(level, sx, sy, sz, one);
      ie.setDeltaMovement(dir.scale(0.35));
      level.addFreshEntity(ie);
      return true;
   }

   private boolean shootFireworkCrossbowStyle(ServerLevel level, ItemStack one, Vec3 dir, double sx, double sy, double sz) {
      try {
         Constructor<?> c = FireworkRocketEntity.class
            .getConstructor(Level.class, ItemStack.class, LivingEntity.class, double.class, double.class, double.class, boolean.class);
         FireworkRocketEntity fw = (FireworkRocketEntity)c.newInstance(level, one, this, sx, sy, sz, true);
         fw.shoot(dir.x, dir.y, dir.z, 1.6F, 0.0F);
         level.addFreshEntity(fw);
         return true;
      } catch (Throwable var16) {
         try {
            Constructor<?> c2 = FireworkRocketEntity.class
               .getConstructor(Level.class, ItemStack.class, LivingEntity.class, double.class, double.class, double.class);
            FireworkRocketEntity fwx = (FireworkRocketEntity)c2.newInstance(level, one, this, sx, sy, sz);

            try {
               Method m = FireworkRocketEntity.class.getMethod("setShotAtAngle", boolean.class);
               m.invoke(fwx, true);
            } catch (Throwable var14) {
            }

            fwx.shoot(dir.x, dir.y, dir.z, 1.6F, 0.0F);
            level.addFreshEntity(fwx);
            return true;
         } catch (Throwable var15) {
            return this.spitItem(level, one, dir, sx, sy, sz);
         }
      }
   }

   private PlayState movementPredicate(AnimationState event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState procedurePredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty") && event.getController().getAnimationState() == State.STOPPED
         || !this.animationprocedure.equals(this.prevAnim) && !this.animationprocedure.equals("empty")) {
         if (!this.animationprocedure.equals(this.prevAnim)) {
            event.getController().forceAnimationReset();
         }

         event.getController().setAnimation(RawAnimation.begin().thenPlay(this.animationprocedure));
         if (event.getController().getAnimationState() == State.STOPPED) {
            this.animationprocedure = "empty";
            event.getController().forceAnimationReset();
         }
      } else if (this.animationprocedure.equals("empty")) {
         this.prevAnim = "empty";
         return PlayState.STOP;
      }

      this.prevAnim = this.animationprocedure;
      return PlayState.CONTINUE;
   }

   public void die(DamageSource source) {
      if (!this.level().isClientSide) {
         Containers.dropContents(this.level(), this, this.inventory);
         this.inventory.clearContent();
      }

      super.die(source);
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class DispenserShootGoal extends Goal {
      private final DispenserGolemEntity golem;

      DispenserShootGoal(DispenserGolemEntity g) {
         this.golem = g;
         this.setFlags(EnumSet.of(Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity t = this.golem.getTarget();
         return t != null && t.isAlive();
      }

      public boolean canContinueToUse() {
         return this.canUse();
      }

      public void tick() {
         if (!this.golem.level().isClientSide) {
            if (this.golem.level() instanceof ServerLevel sl) {
               LivingEntity target = this.golem.getTarget();
               if (target != null && target.isAlive()) {
                  if (--this.golem.retargetCooldown <= 0) {
                     this.golem.retargetCooldown = 5;
                     LivingEntity nearest = this.golem.findNearestEnemy(sl);
                     if (nearest != null && nearest != target) {
                        this.golem.setTarget(nearest);
                        target = nearest;
                     }
                  }

                  this.golem.getLookControl().setLookAt(target, 30.0F, 30.0F);
                  this.golem.faceTargetYaw(target);
                  double range = this.golem.getAttributeValue(Attributes.FOLLOW_RANGE);
                  if (!(this.golem.distanceToSqr(target) > range * range)) {
                     if (this.golem.getSensing().hasLineOfSight(target)) {
                        if (this.golem.shootCooldown > 0) {
                           this.golem.shootCooldown--;
                        } else {
                           boolean fired = this.golem.tryFireOne(sl, target);
                           if (fired) {
                              this.golem.shootCooldown = 10;
                           } else {
                              this.golem.shootCooldown = 10;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
