package net.mcreator.thedulling.entity;

import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.Comparator;
import java.util.EnumSet;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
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

public class ShadowSearcherEntity extends Animal implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(ShadowSearcherEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(ShadowSearcherEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(ShadowSearcherEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   public static final EntityDataAccessor<Boolean> DIGGING = SynchedEntityData.defineId(ShadowSearcherEntity.class, EntityDataSerializers.BOOLEAN);
   private static final int SEARCH_IDLE = 0;
   private static final int SEARCH_APPROACH = 1;
   private static final int SEARCH_WANDER = 2;
   private static final int SEARCH_DIG = 3;
   private int searchState = 0;
   private int searchTicks = 0;
   private int digSoundCooldown = 0;
   private int wanderRepathCooldown = 0;
   private BlockPos searchOrigin = BlockPos.ZERO;
   String prevAnim = "empty";

   public ShadowSearcherEntity(SpawnEntity packet, Level world) {
      this((EntityType<ShadowSearcherEntity>)ThedullingModEntities.SHADOW_SEARCHER.get(), world);
   }

   public ShadowSearcherEntity(EntityType<ShadowSearcherEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(1.6F);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "stygian_beast_20260214193543");
      this.entityData.define(DIGGING, false);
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

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(0, new FloatGoal(this));
      this.goalSelector.addGoal(1, new PanicGoal(this, 1.2));
      this.goalSelector.addGoal(2, new ShadowSearcherEntity.ShadowSearcherSearchGoal(this, 1.1));
      this.goalSelector.addGoal(3, new BreedGoal(this, 1.0));
      this.goalSelector.addGoal(4, new TemptGoal(this, 1.1, Ingredient.of(new ItemLike[]{(ItemLike)ThedullingModItems.MOURNING_TURNIP.get()}), false));
      this.goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
      this.goalSelector.addGoal(6, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
   }

   public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
      return (AgeableMob)((EntityType)ThedullingModEntities.SHADOW_SEARCHER.get()).create(level);
   }

   public void setBaby(boolean baby) {
      this.setAge(baby ? -12000 : 0);
   }

   public boolean isFood(ItemStack stack) {
      return stack.is((Item)ThedullingModItems.MOURNING_TURNIP.get());
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.camel.step")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.mule.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.mule.death"));
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putInt("SearchState", this.searchState);
      compound.putInt("SearchTicks", this.searchTicks);
      compound.putInt("DigSoundCooldown", this.digSoundCooldown);
      compound.putInt("WanderRepathCooldown", this.wanderRepathCooldown);
      compound.putLong("SearchOrigin", this.searchOrigin.asLong());
      compound.putBoolean("Digging", this.isDiggingSearch());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.searchState = compound.getInt("SearchState");
      this.searchTicks = compound.getInt("SearchTicks");
      this.digSoundCooldown = compound.getInt("DigSoundCooldown");
      this.wanderRepathCooldown = compound.getInt("WanderRepathCooldown");
      this.searchOrigin = BlockPos.of(compound.getLong("SearchOrigin"));
      this.setDiggingSearch(compound.getBoolean("Digging"));
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public void aiStep() {
      super.aiStep();
      this.updateSwingTime();
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.SHADOW_SEARCHER.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL && Monster.isDarkEnoughToSpawn(world, pos, random)
      );
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 3.0);
      return builder.add(Attributes.FOLLOW_RANGE, 16.0);
   }

   public boolean isDiggingSearch() {
      return (Boolean)this.entityData.get(DIGGING);
   }

   public void setDiggingSearch(boolean digging) {
      this.entityData.set(DIGGING, digging);
   }

   public boolean isSearchBusy() {
      return this.searchState != 0;
   }

   private void startApproachPhase() {
      this.searchState = 1;
      this.searchTicks = 0;
      this.digSoundCooldown = 0;
      this.wanderRepathCooldown = 0;
      this.setDiggingSearch(false);
   }

   private void startWanderPhase(BlockPos origin, int ticks) {
      this.searchState = 2;
      this.searchOrigin = origin.immutable();
      this.searchTicks = ticks;
      this.wanderRepathCooldown = 0;
      this.digSoundCooldown = 0;
      this.setDiggingSearch(false);
   }

   private void startDigPhase(int ticks) {
      this.searchState = 3;
      this.searchTicks = ticks;
      this.digSoundCooldown = 0;
      this.wanderRepathCooldown = 0;
      this.getNavigation().stop();
      this.setDiggingSearch(true);
   }

   private void finishSearchPhase(ServerLevel serverLevel) {
      this.dropSearchLoot(serverLevel);
      this.resetSearchPhase();
   }

   private void resetSearchPhase() {
      this.searchState = 0;
      this.searchTicks = 0;
      this.digSoundCooldown = 0;
      this.wanderRepathCooldown = 0;
      this.searchOrigin = BlockPos.ZERO;
      this.getNavigation().stop();
      this.setDiggingSearch(false);
   }

   private void dropSearchLoot(ServerLevel serverLevel) {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("thedulling", "gameplay/search_loot");
      LootTable table = serverLevel.getServer().getLootData().getLootTable(id);
      LootParams params = new net.minecraft.world.level.storage.loot.LootParams.Builder(serverLevel)
         .withParameter(LootContextParams.ORIGIN, this.position())
         .withParameter(LootContextParams.THIS_ENTITY, this)
         .create(LootContextParamSets.GIFT);
      ObjectListIterator var5 = table.getRandomItems(params).iterator();

      while (var5.hasNext()) {
         ItemStack stack = (ItemStack)var5.next();
         if (!stack.isEmpty()) {
            this.spawnAtLocation(stack.copy());
         }
      }
   }

   private PlayState movementPredicate(AnimationState event) {
      if (this.animationprocedure.equals("empty")) {
         if (this.isDiggingSearch()) {
            return event.setAndContinue(RawAnimation.begin().thenLoop("dig"));
         } else {
            return !event.isMoving() && event.getLimbSwingAmount() > -0.15F && event.getLimbSwingAmount() < 0.15F
               ? event.setAndContinue(RawAnimation.begin().thenLoop("idle"))
               : event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
         }
      } else {
         return PlayState.STOP;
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

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 5, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 5, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static class ShadowSearcherSearchGoal extends Goal {
      private final ShadowSearcherEntity mob;
      private final double speed;
      private ItemEntity targetMemory;

      private ShadowSearcherSearchGoal(ShadowSearcherEntity mob, double speed) {
         this.mob = mob;
         this.speed = speed;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         if (!this.mob.isBaby() && !this.mob.isSearchBusy()) {
            this.targetMemory = this.findNearestMemory();
            return this.targetMemory != null;
         } else {
            return false;
         }
      }

      public boolean canContinueToUse() {
         return this.mob.isSearchBusy();
      }

      public void start() {
         this.mob.startApproachPhase();
      }

      public void stop() {
         this.targetMemory = null;
         if (this.mob.isSearchBusy()) {
            this.mob.resetSearchPhase();
         }
      }

      public void tick() {
         if (this.mob.level() instanceof ServerLevel serverLevel) {
            switch (this.mob.searchState) {
               case 1:
                  this.tickApproach();
                  break;
               case 2:
                  this.tickWander();
                  break;
               case 3:
                  this.tickDig(serverLevel);
            }
         }
      }

      private void tickApproach() {
         if (!this.isValidMemory(this.targetMemory)) {
            this.mob.resetSearchPhase();
         } else {
            this.mob.getNavigation().moveTo(this.targetMemory, this.speed);
            if (this.mob.distanceToSqr(this.targetMemory) <= 2.25) {
               BlockPos origin = this.targetMemory.blockPosition();
               ItemStack stack = this.targetMemory.getItem();
               stack.shrink(1);
               if (stack.isEmpty()) {
                  this.targetMemory.discard();
               } else {
                  this.targetMemory.setItem(stack);
               }

               this.targetMemory = null;
               this.mob.startWanderPhase(origin, 40 + this.mob.getRandom().nextInt(41));
               this.pickNewWanderTarget();
            }
         }
      }

      private void tickWander() {
         this.mob.searchTicks--;
         if (this.mob.searchTicks <= 0) {
            this.mob.startDigPhase(80 + this.mob.getRandom().nextInt(21));
         } else {
            this.mob.wanderRepathCooldown--;
            if (this.mob.wanderRepathCooldown <= 0 || this.mob.getNavigation().isDone()) {
               this.pickNewWanderTarget();
            }
         }
      }

      private void tickDig(ServerLevel serverLevel) {
         this.mob.getNavigation().stop();
         Vec3 motion = this.mob.getDeltaMovement();
         this.mob.setDeltaMovement(0.0, motion.y, 0.0);
         this.mob.searchTicks--;
         this.mob.digSoundCooldown--;
         BlockPos groundPos = this.mob.getOnPos();
         BlockState groundState = this.mob.level().getBlockState(groundPos);
         if (groundState.isAir()) {
            groundState = Blocks.DIRT.defaultBlockState();
         }

         if (this.mob.digSoundCooldown <= 0) {
            SoundType soundType = groundState.getSoundType();
            this.mob
               .level()
               .playSound(
                  null,
                  this.mob.getX(),
                  this.mob.getY(),
                  this.mob.getZ(),
                  soundType.getHitSound(),
                  SoundSource.NEUTRAL,
                  0.45F,
                  0.85F + this.mob.getRandom().nextFloat() * 0.3F
               );
            this.mob.digSoundCooldown = 5 + this.mob.getRandom().nextInt(8);
         }

         if ((this.mob.tickCount & 1) == 0) {
            serverLevel.sendParticles(
               new BlockParticleOption(ParticleTypes.BLOCK, groundState), this.mob.getX(), this.mob.getY() + 0.15, this.mob.getZ(), 6, 0.35, 0.15, 0.35, 0.05
            );
         }

         if (this.mob.searchTicks <= 0) {
            this.mob.finishSearchPhase(serverLevel);
         }
      }

      private void pickNewWanderTarget() {
         Vec3 vec = this.findSolidGroundAwayFrom(this.mob.searchOrigin);
         if (vec != null) {
            this.mob.getNavigation().moveTo(vec.x, vec.y, vec.z, this.speed);
         }

         this.mob.wanderRepathCooldown = 10 + this.mob.getRandom().nextInt(11);
      }

      private Vec3 findSolidGroundAwayFrom(BlockPos origin) {
         Vec3 awayFrom = Vec3.atCenterOf(origin);

         for (int i = 0; i < 15; i++) {
            Vec3 candidate = LandRandomPos.getPosAway(this.mob, 10, 4, awayFrom);
            if (candidate != null) {
               BlockPos feet = BlockPos.containing(candidate);
               BlockPos below = feet.below();
               if (this.mob.level().getFluidState(feet).isEmpty() && this.mob.level().getBlockState(below).isFaceSturdy(this.mob.level(), below, Direction.UP)) {
                  return candidate;
               }
            }
         }

         return null;
      }

      private ItemEntity findNearestMemory() {
         return this.mob
            .level()
            .getEntitiesOfClass(ItemEntity.class, this.mob.getBoundingBox().inflate(8.0), this::isValidMemory)
            .stream()
            .min(Comparator.comparingDouble(this.mob::distanceToSqr))
            .orElse(null);
      }

      private boolean isValidMemory(ItemEntity itemEntity) {
         return itemEntity != null && itemEntity.isAlive() && !itemEntity.getItem().isEmpty() && itemEntity.getItem().is((Item)ThedullingModItems.MEMORY.get());
      }
   }
}
