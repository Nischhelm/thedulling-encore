package net.mcreator.thedulling.entity;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.pathfinder.Path;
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

public class SnatcherEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(SnatcherEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(SnatcherEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(SnatcherEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private long lastSwing;
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private static final double NUTRITION_THRESHOLD = 10.0;

   public SnatcherEntity(SpawnEntity packet, Level world) {
      this((EntityType<SnatcherEntity>)ThedullingModEntities.SNATCHER.get(), world);
   }

   public SnatcherEntity(EntityType<SnatcherEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(2.1F);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "snatcherfinal");
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new SnatcherEntity.SnatcherBlockBreakingGoal(this));
      this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return 9.0;
         }
      });
      this.goalSelector.addGoal(8, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Animal.class, false, false));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, TamableAnimal.class, false, false));
      this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Villager.class, false, false));
      this.targetSelector
         .addGoal(
            5,
            new NearestAttackableTargetGoal<>(
               this,
               LivingEntity.class,
               10,
               true,
               false,
               entity -> {
                  if (entity == null) {
                     return false;
                  } else if (entity.getType() == this.getType()) {
                     return false;
                  } else if (NoTargetNamespaceData.isEntityBlocked(this.level(), entity)) {
                     return false;
                  } else {
                     if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
                        return false;
                     }

                     return entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
                        ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
                        : true;
                  }
               }
            )
         );
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullgrumble"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      return !source.is(DamageTypes.FALL) && !source.is(DamageTypes.DROWN) && !"inWall".equals(source.getMsgId()) ? super.hurt(source, amount) : false;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         return !event.isMoving() && !(Math.abs(event.getLimbSwingAmount()) > 0.15F)
            ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return PlayState.STOP;
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 7L <= this.level().getGameTime()) {
         this.swinging = false;
      }

      if (this.swinging && event.getController().getAnimationState() == State.STOPPED) {
         event.getController().forceAnimationReset();
         return event.setAndContinue(RawAnimation.begin().thenPlay("attack"));
      } else {
         return PlayState.CONTINUE;
      }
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

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   private void spawnTerracube() {
      if (this.level() instanceof ServerLevel s) {
         EntityType<?> type = (EntityType<?>)ThedullingModEntities.SHAMBLING.get();
         if (type != null) {
            Entity e = type.create(s);
            if (e != null) {
               e.moveTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), this.getXRot());
               s.addFreshEntity(e);
            }
         }
      }
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.SNATCHER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.3)
         .add(Attributes.MAX_HEALTH, 20.0)
         .add(Attributes.ARMOR, 5.0)
         .add(Attributes.ATTACK_DAMAGE, 7.0)
         .add(Attributes.FOLLOW_RANGE, 16.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
         .add(Attributes.ATTACK_KNOCKBACK, 0.3);
   }

   class SnatcherBlockBreakingGoal extends Goal {
      private final SnatcherEntity snatcher;
      private final AttributeInstance nutrition;
      private BlockPos targetBlock;
      private int stuckTicks = 0;
      private double lastDistSq = Double.MAX_VALUE;
      private int repathCooldown = 0;
      private int reselectCooldown = 0;
      private static final int RESELECT_PERIOD = 20;
      private static final double SWITCH_IMPROVEMENT = 4.0;
      private int failCooldown = 0;
      private int chaseTicks = 0;
      private static final int MAX_CHASE_TICKS = 200;
      private static final int TOPK_PATH_CANDIDATES = 4;
      private static final int NEAR_RX = 12;
      private static final int NEAR_RY = 3;
      private static final int NEAR_RZ = 12;
      private final IdentityHashMap<Block, Boolean> harvestableCache = new IdentityHashMap<>();

      public SnatcherBlockBreakingGoal(SnatcherEntity snatcher) {
         this.snatcher = snatcher;
         this.nutrition = snatcher.getAttribute((Attribute)ThedullingModAttributes.NUTRITION.get());
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      private boolean needsFood() {
         return this.nutrition == null || this.nutrition.getValue() < 10.0;
      }

      public boolean canUse() {
         if (!this.needsFood()) {
            return false;
         } else if (this.failCooldown > 0) {
            this.failCooldown--;
            return false;
         } else {
            return this.findTargetBlock();
         }
      }

      public boolean canContinueToUse() {
         return this.needsFood()
            && this.targetBlock != null
            && !this.snatcher.level().getBlockState(this.targetBlock).isAir()
            && this.stuckTicks < 40
            && this.chaseTicks < 200;
      }

      public void start() {
         this.stuckTicks = 0;
         this.chaseTicks = 0;
         this.repathCooldown = 0;
         this.lastDistSq = this.distSqToTarget();
         if (this.targetBlock != null && !this.snatcher.getNavigation().isInProgress()) {
            this.snatcher.getNavigation().moveTo((double)this.targetBlock.getX(), (double)this.targetBlock.getY(), (double)this.targetBlock.getZ(), 1.0);
         }
      }

      public void stop() {
         this.targetBlock = null;
         this.snatcher.getNavigation().stop();
      }

      public void tick() {
         if (this.targetBlock != null) {
            this.chaseTicks++;
            if (this.snatcher.level().getBlockState(this.targetBlock).isAir()) {
               this.giveUpShort();
            } else {
               PathNavigation nav = this.snatcher.getNavigation();
               if (--this.repathCooldown <= 0 || !nav.isInProgress()) {
                  this.repathCooldown = 20;
                  Path path = nav.createPath((double)this.targetBlock.getX(), (double)this.targetBlock.getY(), (double)this.targetBlock.getZ(), 0);
                  if (path == null || path.getNodeCount() > 256) {
                     this.giveUpBackoff();
                     return;
                  }

                  nav.moveTo(path, 1.0);
               }

               if (nav.isDone() && !this.snatcher.blockPosition().closerThan(this.targetBlock, 1.75)) {
                  this.stuckTicks += 5;
               }

               if (this.distSqToTarget() > 2304.0) {
                  this.giveUpBackoff();
               } else {
                  double now = this.distSqToTarget();
                  if (now <= this.lastDistSq - 0.25) {
                     this.stuckTicks = 0;
                  } else {
                     this.stuckTicks++;
                  }

                  this.lastDistSq = now;
                  if (--this.reselectCooldown <= 0 && this.targetBlock != null) {
                     this.reselectCooldown = 20;
                     double curDist = Math.sqrt(this.distSqToTarget());
                     BlockPos closer = this.findCloserBlockThan(curDist - 4.0);
                     if (closer != null) {
                        this.targetBlock = closer;
                        this.stuckTicks = 0;
                        this.chaseTicks = 0;
                        this.repathCooldown = 0;
                        this.lastDistSq = this.distSqToTarget();
                        this.snatcher
                           .getNavigation()
                           .moveTo((double)this.targetBlock.getX(), (double)this.targetBlock.getY(), (double)this.targetBlock.getZ(), 1.0);
                     }
                  }

                  if (this.snatcher.blockPosition().closerThan(this.targetBlock, 2.5)) {
                     BlockState state = this.snatcher.level().getBlockState(this.targetBlock);
                     if (!state.isAir()) {
                        this.snatcher.level().levelEvent(2001, this.targetBlock, Block.getId(state));
                        this.snatcher.level().removeBlock(this.targetBlock, false);
                        if (this.nutrition != null) {
                           double newVal = this.nutrition.getBaseValue() + 1.0;
                           this.nutrition.setBaseValue(newVal);
                           if (newVal >= 10.0) {
                              this.snatcher.spawnTerracube();
                              this.nutrition.setBaseValue(0.0);
                           }
                        }
                     }

                     this.targetBlock = null;
                  } else {
                     if (this.stuckTicks >= 40 || this.chaseTicks >= 200) {
                        this.giveUpBackoff();
                     }
                  }
               }
            }
         }
      }

      private void giveUpShort() {
         this.targetBlock = null;
         this.stuckTicks = 0;
         this.chaseTicks = 0;
         this.repathCooldown = 0;
      }

      private void giveUpBackoff() {
         this.giveUpShort();
         this.failCooldown = 40;
      }

      private double distSqToTarget() {
         return this.targetBlock == null
            ? Double.MAX_VALUE
            : this.snatcher.distanceToSqr((double)this.targetBlock.getX() + 0.5, (double)this.targetBlock.getY() + 0.5, (double)this.targetBlock.getZ() + 0.5);
      }

      private boolean isHarvestable(BlockState state) {
         Block b = state.getBlock();
         Boolean known = this.harvestableCache.get(b);
         if (known != null) {
            return known;
         } else {
            ResourceLocation key = ForgeRegistries.BLOCKS.getKey(b);
            boolean ok = key != null
               && (
                  key.getPath().contains("crop")
                     || key.getPath().contains("melon")
                     || key.getPath().contains("pumpkin")
                     || key.getPath().contains("leaves")
                     || key.getPath().contains("fern")
                     || key.getPath().contains("sugar_cane")
                     || key.getPath().contains("cactus")
                     || key.getPath().contains("carrot")
                     || key.getPath().contains("potato")
                     || key.getPath().contains("wheat")
                     || key.getPath().contains("log")
                     || key.getPath().contains("planks")
                     || key.getPath().contains("grass")
               );
            this.harvestableCache.put(b, ok);
            return ok;
         }
      }

      private boolean findTargetBlock() {
         MutableBlockPos pos = new MutableBlockPos();
         BlockPos best = null;
         double bestDist = Double.MAX_VALUE;
         int RX = 24;
         int RY = 6;
         int RZ = 24;
         int ox = (int)Math.floor(this.snatcher.getX());
         int oy = (int)Math.floor(this.snatcher.getY());
         int oz = (int)Math.floor(this.snatcher.getZ());

         for (int dx = -24; dx <= 24; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
               for (int dz = -24; dz <= 24; dz++) {
                  pos.set(ox + dx, oy + dy, oz + dz);
                  BlockState state = this.snatcher.level().getBlockState(pos);
                  if (!state.isAir() && this.isHarvestable(state)) {
                     double d = this.snatcher.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
                     if (d < bestDist) {
                        bestDist = d;
                        best = pos.immutable();
                     }
                  }
               }
            }
         }

         if (best == null) {
            return false;
         } else {
            PathNavigation nav = this.snatcher.getNavigation();
            Path path = nav.createPath((double)best.getX(), (double)best.getY(), (double)best.getZ(), 0);
            if (path == null) {
               return false;
            } else if (path.getNodeCount() > 256) {
               return false;
            } else {
               this.targetBlock = best;
               return true;
            }
         }
      }

      private BlockPos findCloserBlockThan(double maxAllowedDistanceFromSnatcher) {
         double maxDsq = maxAllowedDistanceFromSnatcher == Double.MAX_VALUE
            ? Double.MAX_VALUE
            : maxAllowedDistanceFromSnatcher * maxAllowedDistanceFromSnatcher;
         MutableBlockPos pos = new MutableBlockPos();
         int ox = (int)Math.floor(this.snatcher.getX());
         int oy = (int)Math.floor(this.snatcher.getY());
         int oz = (int)Math.floor(this.snatcher.getZ());
         BlockPos[] top = new BlockPos[4];
         double[] topD = new double[4];
         Arrays.fill(topD, Double.MAX_VALUE);

         for (int dx = -12; dx <= 12; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
               for (int dz = -12; dz <= 12; dz++) {
                  pos.set(ox + dx, oy + dy, oz + dz);
                  BlockState state = this.snatcher.level().getBlockState(pos);
                  if (!state.isAir() && this.isHarvestable(state)) {
                     double dsq = this.snatcher.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
                     if (!(dsq >= maxDsq)) {
                        int worst = -1;
                        double worstVal = -1.0;

                        for (int i = 0; i < 4; i++) {
                           if (topD[i] > worstVal) {
                              worstVal = topD[i];
                              worst = i;
                           }
                        }

                        if (dsq < worstVal) {
                           top[worst] = pos.immutable();
                           topD[worst] = dsq;
                        }
                     }
                  }
               }
            }
         }

         PathNavigation nav = this.snatcher.getNavigation();
         int bestIdx = -1;
         double bestVal = Double.MAX_VALUE;

         for (int ix = 0; ix < 4; ix++) {
            BlockPos cand = top[ix];
            if (cand != null) {
               Path path = nav.createPath((double)cand.getX(), (double)cand.getY(), (double)cand.getZ(), 0);
               if (path != null && path.getNodeCount() <= 160 && topD[ix] < bestVal) {
                  bestVal = topD[ix];
                  bestIdx = ix;
               }
            }
         }

         return bestIdx >= 0 ? top[bestIdx] : null;
      }
   }
}
