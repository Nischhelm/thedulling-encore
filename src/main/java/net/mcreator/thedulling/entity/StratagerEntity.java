package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.item.BreakerMaceItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.SpawnPlacements.Type;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class StratagerEntity extends Raider {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private int shieldCooldownTicks = 0;
   private int shieldBlockTicks = 0;
   private int shieldScanCooldownTicks = 0;
   private int shieldDisabledTicks = 0;

   public StratagerEntity(SpawnEntity packet, Level world) {
      this((EntityType<StratagerEntity>)ThedullingModEntities.STRATAGER.get(), world);
   }

   public StratagerEntity(EntityType<StratagerEntity> type, Level world) {
      super(type, world);
      this.setMaxUpStep(0.6F);
      this.xpReward = 15;
      this.setNoAi(false);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, false) {
         public boolean canUse() {
            return !StratagerEntity.this.isBlocking() && super.canUse();
         }

         public boolean canContinueToUse() {
            return !StratagerEntity.this.isBlocking() && super.canContinueToUse();
         }

         protected double getAttackReachSqr(LivingEntity entity) {
            return 4.0 + (double)entity.getBbWidth();
         }
      });
      this.goalSelector.addGoal(2, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
      this.targetSelector.addGoal(1, new HurtByTargetGoal(this, new Class[0]).setAlertOthers(new Class[0]));
      this.targetSelector
         .addGoal(
            2,
            new NearestAttackableTargetGoal<>(
               this, LivingEntity.class, 10, true, false, target -> target != null && target.isAlive() && target.getType().is(DULL_TAG)
            )
         );
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide) {
         if (this.shieldCooldownTicks > 0) {
            this.shieldCooldownTicks--;
         }

         if (this.shieldBlockTicks > 0) {
            this.shieldBlockTicks--;
         }

         if (this.shieldDisabledTicks > 0) {
            this.shieldDisabledTicks--;
            if (this.isBlocking()) {
               this.stopUsingItem();
            }
         }

         if (this.isBlocking()) {
            if (!this.hasUsableShield() || this.shieldBlockTicks <= 0 || !this.shouldKeepShieldRaised()) {
               this.stopUsingItem();
               this.shieldCooldownTicks = 10 + this.random.nextInt(8);
            }
         } else if (this.shieldCooldownTicks <= 0 && this.shouldRaiseShieldNow()) {
            this.raiseShield(20 + this.random.nextInt(8));
         }
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!this.level().isClientSide && this.tryBlockDamage(source, amount)) {
         return false;
      } else {
         if (this.isDamageFromDull(source)) {
            amount *= 0.2F;
         }

         amount = Math.min(amount, 10.0F);
         boolean result = super.hurt(source, amount);
         if (result
            && !this.level().isClientSide
            && this.isTrueMeleeHit(source)
            && source.getEntity() instanceof LivingEntity attacker
            && attacker != this
            && attacker.isAlive()) {
            attacker.hurt(this.damageSources().mobAttack(this), 2.0F + (float)this.random.nextInt(3));
         }

         return result;
      }
   }

   public boolean doHurtTarget(Entity entity) {
      boolean hit = super.doHurtTarget(entity);
      if (hit && entity instanceof LivingEntity living) {
         ItemStack main = this.getMainHandItem();
         if (!main.isEmpty() && main.is((Item)ThedullingModItems.BREAKER_MACE.get())) {
            BreakerMaceItem.applyBreakerEffects(living);
         }

         if (living.getType().is(DULL_TAG) && !living.isAlive()) {
            this.heal(5.0F);
         }
      }

      return hit;
   }

   private boolean isTrueMeleeHit(DamageSource source) {
      if (!source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.IS_EXPLOSION)) {
         Entity attacker = source.getEntity();
         Entity direct = source.getDirectEntity();
         return attacker instanceof LivingEntity && attacker != this ? attacker == direct : false;
      } else {
         return false;
      }
   }

   private boolean hasUsableShield() {
      ItemStack offhand = this.getItemBySlot(EquipmentSlot.OFFHAND);
      return !offhand.isEmpty() && offhand.getItem() instanceof ShieldItem;
   }

   private void raiseShield(int ticks) {
      if (this.hasUsableShield() && this.shieldDisabledTicks <= 0) {
         this.shieldBlockTicks = Math.max(this.shieldBlockTicks, ticks);
         if (!this.isBlocking()) {
            this.startUsingItem(InteractionHand.OFF_HAND);
         }
      }
   }

   private boolean shouldRaiseShieldNow() {
      if (!this.hasUsableShield()) {
         return false;
      } else if (this.shieldDisabledTicks > 0) {
         return false;
      } else {
         LivingEntity target = this.getTarget();
         return target != null && target.isAlive() && this.isThreatInFront(target.getEyePosition()) && this.distanceToSqr(target) <= 16.0
            ? true
            : this.hasIncomingProjectileOrTntInFront();
      }
   }

   private boolean shouldKeepShieldRaised() {
      LivingEntity target = this.getTarget();
      if (this.shieldDisabledTicks > 0) {
         return false;
      } else {
         return target != null && target.isAlive() && this.isThreatInFront(target.getEyePosition()) && this.distanceToSqr(target) <= 25.0
            ? true
            : this.hasIncomingProjectileOrTntInFront();
      }
   }

   private void disableShieldFor(int ticks) {
      this.stopUsingItem();
      this.shieldDisabledTicks = Math.max(this.shieldDisabledTicks, ticks);
      this.shieldBlockTicks = 0;
      this.shieldCooldownTicks = Math.max(this.shieldCooldownTicks, ticks);
   }

   private void maybeDisableShieldFromBlockedAttack(DamageSource source, LivingEntity attacker) {
      if (attacker != null && source.getDirectEntity() == attacker) {
         ItemStack weapon = attacker.getMainHandItem();
         if (!weapon.isEmpty() && weapon.getItem() instanceof AxeItem) {
            float chance = 0.25F;
            chance += 0.05F * (float)EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_EFFICIENCY, weapon);
            if (attacker.isSprinting()) {
               chance += 0.75F;
            }

            if (this.random.nextFloat() < Math.min(chance, 1.0F)) {
               this.disableShieldFor(100);
            }
         }
      }
   }

   private boolean hasIncomingProjectileOrTntInFront() {
      Vec3 myEye = this.getEyePosition();
      double hitRadius = Math.max(0.9, (double)this.getBbWidth() * 0.75);

      for (Projectile projectile : this.level().getEntitiesOfClass(Projectile.class, this.getBoundingBox().inflate(12.0))) {
         if (!projectile.isRemoved() && projectile.getOwner() != this) {
            Vec3 motion = projectile.getDeltaMovement();
            double speedSqr = motion.lengthSqr();
            if (!(speedSqr < 0.04)) {
               Vec3 toMe = myEye.subtract(projectile.position());
               double timeToClosest = toMe.dot(motion) / speedSqr;
               if (!(timeToClosest < 0.0) && !(timeToClosest > 12.0)) {
                  Vec3 closestPoint = projectile.position().add(motion.scale(timeToClosest));
                  if (closestPoint.distanceToSqr(myEye) <= hitRadius * hitRadius && this.isThreatInFront(projectile.position())) {
                     return true;
                  }
               }
            }
         }
      }

      for (PrimedTnt tnt : this.level().getEntitiesOfClass(PrimedTnt.class, this.getBoundingBox().inflate(7.0))) {
         if (tnt.getFuse() <= 30 && this.isThreatInFront(tnt.position())) {
            return true;
         }
      }

      return false;
   }

   private boolean tryBlockDamage(DamageSource source, float amount) {
      if (!this.canAttemptShieldBlock(source)) {
         return false;
      } else {
         this.raiseShield(20 + this.random.nextInt(8));
         if (this.isBlocking() && this.isDamageSourceBlocked(source)) {
            this.hurtCurrentlyUsedShield(amount);
            LivingEntity attacker = null;
            if (source.getEntity() instanceof LivingEntity living) {
               attacker = living;
            } else if (source.getDirectEntity() instanceof LivingEntity living) {
               attacker = living;
            }

            if (attacker != null) {
               this.blockUsingShield(attacker);
               this.maybeDisableShieldFromBlockedAttack(source, attacker);
            }

            this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.9F + this.random.nextFloat() * 0.2F);
            this.shieldBlockTicks = Math.max(this.shieldBlockTicks, 14);
            return true;
         } else {
            return false;
         }
      }
   }

   private boolean canAttemptShieldBlock(DamageSource source) {
      if (!this.hasUsableShield()) {
         return false;
      } else if (source.is(DamageTypeTags.BYPASSES_SHIELD)) {
         return false;
      } else {
         Vec3 sourcePos = source.getSourcePosition();
         if (sourcePos == null && source.getDirectEntity() != null) {
            sourcePos = source.getDirectEntity().position();
         }

         if (sourcePos == null && source.getEntity() != null) {
            sourcePos = source.getEntity().position();
         }

         return sourcePos == null ? false : this.isThreatInFront(sourcePos);
      }
   }

   private boolean isThreatInFront(Vec3 threatPos) {
      Vec3 toThreat = threatPos.subtract(this.position());
      if (toThreat.lengthSqr() < 1.0E-4) {
         return true;
      } else {
         Vec3 look = this.getViewVector(1.0F).normalize();
         return look.dot(toThreat.normalize()) > 0.15;
      }
   }

   protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
      this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((ItemLike)ThedullingModItems.BREAKER_MACE.get()));
      this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
   }

   protected void populateDefaultEquipmentEnchantments(RandomSource random, DifficultyInstance difficulty) {
      ItemStack main = this.getItemBySlot(EquipmentSlot.MAINHAND);
      if (!main.isEmpty() && random.nextInt(20) == 0) {
         this.setItemSlot(EquipmentSlot.MAINHAND, EnchantmentHelper.enchantItem(random, main.copy(), 18 + random.nextInt(7), false));
      }

      ItemStack off = this.getItemBySlot(EquipmentSlot.OFFHAND);
      if (!off.isEmpty() && random.nextInt(20) == 0) {
         this.setItemSlot(EquipmentSlot.OFFHAND, EnchantmentHelper.enchantItem(random, off.copy(), 10 + random.nextInt(6), false));
      }
   }

   public SpawnGroupData finalizeSpawn(ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data, CompoundTag tag) {
      SpawnGroupData result = super.finalizeSpawn(world, difficulty, reason, data, tag);
      this.populateDefaultEquipmentSlots(this.random, difficulty);
      this.populateDefaultEquipmentEnchantments(this.random, difficulty);
      return result;
   }

   public boolean canHoldItem(ItemStack stack) {
      return stack.getItem() instanceof ShieldItem || stack.is((Item)ThedullingModItems.BREAKER_MACE.get()) || super.canHoldItem(stack);
   }

   public boolean isAlliedTo(Entity entity) {
      if (super.isAlliedTo(entity)) {
         return true;
      } else {
         return entity instanceof LivingEntity living ? living.getMobType() == MobType.ILLAGER : false;
      }
   }

   private boolean isDamageFromDull(DamageSource source) {
      Entity attacker = source.getEntity();
      if (attacker != null && attacker.getType().is(DULL_TAG)) {
         return true;
      } else {
         Entity direct = source.getDirectEntity();
         return direct != null && direct.getType().is(DULL_TAG);
      }
   }

   public boolean canBeAffected(MobEffectInstance effectInstance) {
      return effectInstance.getEffect().getCategory() != MobEffectCategory.HARMFUL && super.canBeAffected(effectInstance);
   }

   public MobType getMobType() {
      return MobType.ILLAGER;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.vindicator.ambient"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.zombie_villager.step")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.vindicator.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.vindicator.death"));
   }

   public SoundEvent getCelebrateSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.vindicator.celebrate"));
   }

   public void applyRaidBuffs(int wave, boolean unused) {
   }

   public static void init() {
      SpawnPlacements.register((EntityType)ThedullingModEntities.STRATAGER.get(), Type.ON_GROUND, Types.MOTION_BLOCKING_NO_LEAVES, StratagerEntity::canSpawn);
   }

   public static boolean canSpawn(EntityType<StratagerEntity> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
      return Monster.checkMonsterSpawnRules(type, level, reason, pos, random)
         && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 20.0);
      builder = builder.add(Attributes.ARMOR, 20.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 4.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 1.0);
   }
}
