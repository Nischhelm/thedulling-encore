package net.mcreator.thedulling.entity;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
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
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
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

public class CollectorEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(CollectorEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(CollectorEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(CollectorEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private static final double NUTRITION_THRESHOLD = 20.0;
   private static final int BOOKMARK_LIMIT = 64;
   private final ArrayDeque<BlockPos> nutrientBookmarks = new ArrayDeque<>();
   private final HashSet<Long> bookmarkSet = new HashSet<>();
   private static final int HARVEST_REPATH_TICKS = 20;
   private static final int HARVEST_RESELECT_TICKS = 20;
   private static final int HARVEST_STUCK_LIMIT = 40;
   private static final int HARVEST_MAX_CHASE = 200;
   private static final int HARVEST_FAIL_BACKOFF = 40;
   private static final int HARVEST_MAX_NODES = 256;
   private static final int HARVEST_MAX_NODES_NEAR = 160;
   private static final int SCAN_RX = 24;
   private static final int SCAN_RY = 6;
   private static final int SCAN_RZ = 24;
   private static final int NEAR_RX = 12;
   private static final int NEAR_RY = 3;
   private static final int NEAR_RZ = 12;
   private static final double SWITCH_IMPROVEMENT_BLOCKS = 4.0;
   private static final double SWITCH_IMPROVEMENT_SQ = 16.0;
   private static final int TOPK_PATH_CANDIDATES = 4;
   private static final String[] HARVEST_KEYS = new String[]{
      "crop",
      "melon",
      "pumpkin",
      "leaves",
      "fern",
      "sugar_cane",
      "cactus",
      "carrot",
      "potato",
      "wheat",
      "log",
      "planks",
      "grass",
      "oak",
      "spruce",
      "birch",
      "moss",
      "vine",
      "flesh",
      "biomass",
      "bone",
      "sculk",
      "infested",
      "infestation",
      "root",
      "nidus",
      "mound",
      "soul",
      "wither"
   };

   public CollectorEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends Monster>)ThedullingModEntities.COLLECTOR.get(), world);
   }

   public CollectorEntity(EntityType<? extends Monster> type, Level world) {
      super(type, world);
      this.setNoAi(false);
      this.setMaxUpStep(2.1F);
      this.moveControl = new FlyingMoveControl(this, 10, true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "collectorfinal");
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected FlyingPathNavigation createNavigation(Level level) {
      FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
      nav.setCanOpenDoors(false);
      nav.setCanFloat(true);
      nav.setCanPassDoors(true);
      return nav;
   }

   public boolean causeFallDamage(float f, float g, DamageSource s) {
      return false;
   }

   public void setNoGravity(boolean ignored) {
      super.setNoGravity(true);
   }

   public void aiStep() {
      super.aiStep();
      this.setNoGravity(true);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new CollectorEntity.HarvestGoal());
      this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, false) {
         protected double getAttackReachSqr(LivingEntity e) {
            return 9.0;
         }
      });
      this.goalSelector.addGoal(8, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.targetSelector.addGoal(2, new NearestAttackableTargetGoal(this, Animal.class, false, false));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal(this, TamableAnimal.class, false, false));
      this.targetSelector.addGoal(4, new NearestAttackableTargetGoal(this, Villager.class, false, false));
      this.targetSelector
         .addGoal(
            5,
            new NearestAttackableTargetGoal(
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
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullgrumble"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("thedulling:dullcrumble"));
   }

   public boolean hurt(DamageSource src, float amt) {
      return !src.is(DamageTypes.FALL) && !src.is(DamageTypes.DROWN) && !"inWall".equals(src.getMsgId()) ? super.hurt(src, amt) : false;
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
      if (!this.nutrientBookmarks.isEmpty()) {
         int i = 0;

         for (BlockPos p : this.nutrientBookmarks) {
            tag.putLong("NB" + i++, p.asLong());
         }

         tag.putInt("NBCount", this.nutrientBookmarks.size());
      }
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }

      this.bookmarkSet.clear();
      this.nutrientBookmarks.clear();
      int n = tag.getInt("NBCount");

      for (int i = 0; i < n; i++) {
         long v = tag.getLong("NB" + i);
         BlockPos p = BlockPos.of(v);
         if (this.bookmarkSet.add(v)) {
            this.nutrientBookmarks.addLast(p);
            if (this.nutrientBookmarks.size() >= 64) {
               break;
            }
         }
      }
   }

   public void setTexture(String t) {
      this.entityData.set(TEXTURE, t);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String a) {
      this.entityData.set(ANIMATION, a);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private PlayState movementPredicate(AnimationState event) {
      return "empty".equals(this.animationprocedure) ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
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

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   private void spawnTerracube() {
      if (this.level() instanceof ServerLevel s) {
         EntityType<?> type = (EntityType<?>)ThedullingModEntities.DULLHOVER.get();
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
         (EntityType)ThedullingModEntities.COLLECTOR.get(),
         Type.NO_RESTRICTIONS,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (type, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(type, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.3)
         .add(Attributes.FLYING_SPEED, 0.36)
         .add(Attributes.MAX_HEALTH, 20.0)
         .add(Attributes.ARMOR, 5.0)
         .add(Attributes.ATTACK_DAMAGE, 7.0)
         .add(Attributes.FOLLOW_RANGE, 16.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
         .add(Attributes.ATTACK_KNOCKBACK, 0.3);
   }

   private class HarvestGoal extends Goal {
      private BlockPos targetBlock;
      private int stuckTicks = 0;
      private double lastDistSq = Double.MAX_VALUE;
      private int repathCooldown = 0;
      private int reselectCooldown = 0;
      private int failCooldown = 0;
      private int chaseTicks = 0;

      HarvestGoal() {
         this.setFlags(EnumSet.of(Flag.MOVE));
      }

      private boolean hungry() {
         AttributeInstance a = CollectorEntity.this.getAttribute((Attribute)ThedullingModAttributes.NUTRITION.get());
         return a == null || a.getValue() < 20.0;
      }

      public boolean canUse() {
         if (!this.hungry()) {
            return false;
         } else if (this.failCooldown > 0) {
            this.failCooldown--;
            return false;
         } else {
            return this.useBookmark() ? true : this.findTargetBlock();
         }
      }

      public boolean canContinueToUse() {
         return this.hungry()
            && this.targetBlock != null
            && !CollectorEntity.this.level().getBlockState(this.targetBlock).isAir()
            && this.stuckTicks < 40
            && this.chaseTicks < 200;
      }

      public void start() {
         this.stuckTicks = 0;
         this.chaseTicks = 0;
         this.repathCooldown = 0;
         this.lastDistSq = this.distSq();
         if (this.targetBlock != null && !CollectorEntity.this.getNavigation().isInProgress()) {
            CollectorEntity.this.getNavigation().moveTo((double)this.targetBlock.getX(), (double)this.targetBlock.getY(), (double)this.targetBlock.getZ(), 1.0);
         }
      }

      public void stop() {
         this.targetBlock = null;
         CollectorEntity.this.getNavigation().stop();
      }

      public void tick() {
         if (this.targetBlock != null) {
            if (!this.hungry()) {
               this.stop();
            } else {
               this.chaseTicks++;
               if (CollectorEntity.this.level().getBlockState(this.targetBlock).isAir()) {
                  this.giveUpShort();
               } else {
                  if (--this.repathCooldown <= 0 || !CollectorEntity.this.getNavigation().isInProgress()) {
                     this.repathCooldown = 20;
                     PathNavigation nav = CollectorEntity.this.getNavigation();
                     Path p = nav.createPath((double)this.targetBlock.getX(), (double)this.targetBlock.getY(), (double)this.targetBlock.getZ(), 0);
                     if (p == null || p.getNodeCount() > 256) {
                        this.giveUpBackoff();
                        return;
                     }

                     nav.moveTo(p, 1.0);
                  }

                  if (CollectorEntity.this.getNavigation().isDone() && !CollectorEntity.this.blockPosition().closerThan(this.targetBlock, 1.75)) {
                     this.stuckTicks += 5;
                  }

                  if (this.distSq() > 2304.0) {
                     this.giveUpBackoff();
                  } else {
                     double now = this.distSq();
                     if (now <= this.lastDistSq - 0.25) {
                        this.stuckTicks = 0;
                     } else {
                        this.stuckTicks++;
                     }

                     this.lastDistSq = now;
                     if (--this.reselectCooldown <= 0 && this.targetBlock != null) {
                        this.reselectCooldown = 20;
                        BlockPos closer = this.findCloserBlockThan(now - 16.0);
                        if (closer != null) {
                           this.targetBlock = closer;
                           this.stuckTicks = 0;
                           this.chaseTicks = 0;
                           this.repathCooldown = 0;
                           this.lastDistSq = this.distSq();
                           CollectorEntity.this.getNavigation()
                              .moveTo((double)this.targetBlock.getX(), (double)this.targetBlock.getY(), (double)this.targetBlock.getZ(), 1.0);
                        }
                     }

                     if (CollectorEntity.this.blockPosition().closerThan(this.targetBlock, 2.5)) {
                        BlockState state = CollectorEntity.this.level().getBlockState(this.targetBlock);
                        if (!state.isAir()) {
                           CollectorEntity.this.level().levelEvent(2001, this.targetBlock, Block.getId(state));
                           CollectorEntity.this.level().removeBlock(this.targetBlock, false);
                           this.bookmarkNeighborhood(this.targetBlock);
                           AttributeInstance a = CollectorEntity.this.getAttribute((Attribute)ThedullingModAttributes.NUTRITION.get());
                           if (a != null) {
                              double newVal = a.getBaseValue() + 1.0;
                              a.setBaseValue(newVal);
                              if (newVal >= 20.0) {
                                 CollectorEntity.this.spawnTerracube();
                                 a.setBaseValue(0.0);
                              }
                           }
                        }

                        this.targetBlock = null;
                     }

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

      private double distSq() {
         return this.targetBlock == null
            ? Double.MAX_VALUE
            : CollectorEntity.this.distanceToSqr(
               (double)this.targetBlock.getX() + 0.5, (double)this.targetBlock.getY() + 0.5, (double)this.targetBlock.getZ() + 0.5
            );
      }

      private boolean isHarvestable(Block b) {
         ResourceLocation key = ForgeRegistries.BLOCKS.getKey(b);
         if (key == null) {
            return false;
         } else {
            String name = key.getPath();

            for (String s : CollectorEntity.HARVEST_KEYS) {
               if (name.contains(s)) {
                  return true;
               }
            }

            return false;
         }
      }

      private boolean useBookmark() {
         while (!CollectorEntity.this.nutrientBookmarks.isEmpty()) {
            BlockPos cand = CollectorEntity.this.nutrientBookmarks.peekFirst();
            if (cand != null && !CollectorEntity.this.level().getBlockState(cand).isAir()) {
               Path path = CollectorEntity.this.getNavigation().createPath((double)cand.getX(), (double)cand.getY(), (double)cand.getZ(), 0);
               if (path != null && path.getNodeCount() <= 160) {
                  this.targetBlock = cand;
                  return true;
               }

               long k = cand.asLong();
               CollectorEntity.this.nutrientBookmarks.pollFirst();
               CollectorEntity.this.bookmarkSet.remove(k);
            } else {
               long k = cand == null ? 0L : cand.asLong();
               CollectorEntity.this.nutrientBookmarks.pollFirst();
               CollectorEntity.this.bookmarkSet.remove(k);
            }
         }

         return false;
      }

      private void bookmarkNeighborhood(BlockPos center) {
         this.tryAddBookmark(center);
         this.tryAddBookmark(center.north());
         this.tryAddBookmark(center.south());
         this.tryAddBookmark(center.east());
         this.tryAddBookmark(center.west());
      }

      private void tryAddBookmark(BlockPos p) {
         if (this.isHarvestable(CollectorEntity.this.level().getBlockState(p).getBlock())) {
            long k = p.asLong();
            if (CollectorEntity.this.bookmarkSet.add(k)) {
               CollectorEntity.this.nutrientBookmarks.addLast(p.immutable());

               while (CollectorEntity.this.nutrientBookmarks.size() > 64) {
                  BlockPos drop = CollectorEntity.this.nutrientBookmarks.pollFirst();
                  if (drop != null) {
                     CollectorEntity.this.bookmarkSet.remove(drop.asLong());
                  }
               }
            }
         }
      }

      private boolean findTargetBlock() {
         MutableBlockPos pos = new MutableBlockPos();
         BlockPos best = null;
         double bestDist = Double.MAX_VALUE;
         int ox = Mth.floor(CollectorEntity.this.getX());
         int oy = Mth.floor(CollectorEntity.this.getY());
         int oz = Mth.floor(CollectorEntity.this.getZ());

         for (int dx = -24; dx <= 24; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
               for (int dz = -24; dz <= 24; dz++) {
                  pos.set(ox + dx, oy + dy, oz + dz);
                  if (this.isHarvestable(CollectorEntity.this.level().getBlockState(pos).getBlock())) {
                     double d = CollectorEntity.this.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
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
            Path path = CollectorEntity.this.getNavigation().createPath((double)best.getX(), (double)best.getY(), (double)best.getZ(), 0);
            if (path != null && path.getNodeCount() <= 256) {
               this.targetBlock = best;
               return true;
            } else {
               return false;
            }
         }
      }

      private BlockPos findCloserBlockThan(double maxAllowedSq) {
         if (maxAllowedSq <= 0.0) {
            return null;
         } else {
            MutableBlockPos pos = new MutableBlockPos();
            int ox = Mth.floor(CollectorEntity.this.getX());
            int oy = Mth.floor(CollectorEntity.this.getY());
            int oz = Mth.floor(CollectorEntity.this.getZ());
            BlockPos[] top = new BlockPos[4];
            double[] topD = new double[4];
            Arrays.fill(topD, Double.MAX_VALUE);

            for (int dx = -12; dx <= 12; dx++) {
               for (int dy = -3; dy <= 3; dy++) {
                  for (int dz = -12; dz <= 12; dz++) {
                     pos.set(ox + dx, oy + dy, oz + dz);
                     if (this.isHarvestable(CollectorEntity.this.level().getBlockState(pos).getBlock())) {
                        double dsq = CollectorEntity.this.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5);
                        if (!(dsq >= maxAllowedSq)) {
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

            PathNavigation nav = CollectorEntity.this.getNavigation();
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
}
