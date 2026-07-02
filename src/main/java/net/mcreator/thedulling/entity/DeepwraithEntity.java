package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Random;
import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PlayMessages.SpawnEntity;
import net.minecraftforge.registries.ForgeRegistries;

public class DeepwraithEntity extends Monster {
   private static final double MELEE_TELEPORT_MIN_DIST = 3.0;
   private static final double MELEE_TELEPORT_MAX_DIST = 4.0;
   private static final double RANGED_TELEPORT_MIN_DIST = 7.0;
   private static final double RANGED_TELEPORT_MAX_DIST = 13.0;
   private static final int COMBAT_TELEPORT_COOLDOWN = 60;
   private static final int SHIELD_DISABLE_TICKS = 100;
   private int shieldCooldownTicks = 0;
   private int shieldBlockTicks = 0;
   private int shieldDisabledTicks = 0;
   private long nextCombatTeleportTick = 0L;

   public DeepwraithEntity(SpawnEntity packet, Level world) {
      this((EntityType<DeepwraithEntity>)ThedullingModEntities.DEEPWRAITH.get(), world);
   }

   public DeepwraithEntity(EntityType<DeepwraithEntity> type, Level world) {
      super(type, world);
      this.setMaxUpStep(1.6F);
      this.xpReward = 30;
      this.setNoAi(false);
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new DeepwraithEntity.DeepwraithRangedWeaponGoal(this));
      this.goalSelector.addGoal(2, new DeepwraithEntity.DeepwraithSafeMeleeGoal(this, 1.2));
      this.goalSelector.addGoal(3, new RandomStrollGoal(this, 1.0));
      this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(6, new FloatGoal(this));
      this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, null));
      this.targetSelector.addGoal(4, new HurtByTargetGoal(this, new Class[0]));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public double getMyRidingOffset() {
      return -0.35;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.ambient"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.hurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.phantom.death"));
   }

   public boolean hurt(DamageSource src, float amount) {
      if (src.getDirectEntity() instanceof ThrownPotion || src.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (src.is(DamageTypes.FALL)) {
         return false;
      } else {
         return !this.level().isClientSide && this.tryBlockDamage(src, amount) ? false : super.hurt(src, amount);
      }
   }

   private void fireDeepwraithArrowAt(LivingEntity target, boolean crossbow) {
      if (this.level() instanceof ServerLevel serverLevel) {
         Vec3 var17 = this.getEyePosition();
         Vec3 to = target.getEyePosition();
         double dx = to.x - var17.x;
         double dy = to.y - var17.y;
         double dz = to.z - var17.z;
         double horizontal = Math.sqrt(dx * dx + dz * dz);
         dy += horizontal * 0.1;
         Arrow arrow = new Arrow(serverLevel, this);
         arrow.setPos(this.getX(), this.getEyeY() - 0.1, this.getZ());
         float velocity = crossbow ? 2.8F : 1.6F;
         float inaccuracy = crossbow ? 1.0F : 4.0F;
         arrow.shoot(dx, dy, dz, velocity, inaccuracy);
         arrow.setBaseDamage(crossbow ? 4.0 : 3.0);
         serverLevel.addFreshEntity(arrow);
         this.level()
            .playSound(
               null,
               this.blockPosition(),
               crossbow ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.SKELETON_SHOOT,
               SoundSource.HOSTILE,
               1.0F,
               0.9F + this.getRandom().nextFloat() * 0.2F
            );
      }
   }

   public void setTarget(@Nullable LivingEntity newTarget) {
      LivingEntity old = this.getTarget();
      super.setTarget(newTarget);
      if (newTarget != null && old == null && !this.level().isClientSide) {
         if (this.isHoldingRangedWeapon()) {
            if (this.tryTeleportNearSafe(newTarget, 7.0, 13.0)) {
               this.nextCombatTeleportTick = (long)(this.tickCount + 60);
            }
         } else if (this.tryTeleportNearSafe(newTarget, 3.0, 4.0)) {
            this.nextCombatTeleportTick = (long)(this.tickCount + 60);
         }
      }
   }

   public void baseTick() {
      super.baseTick();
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

         if (this.isBlocking() && (!this.hasUsableShield() || this.shieldBlockTicks <= 0 || this.shieldDisabledTicks > 0)) {
            this.stopUsingItem();
            this.shieldCooldownTicks = 10 + this.random.nextInt(8);
         }

         LivingEntity tgt = this.getTarget();
         if (tgt != null && tgt.isAlive() && !this.isHoldingRangedWeapon() && (long)this.tickCount >= this.nextCombatTeleportTick) {
            if (this.tryTeleportNearSafe(tgt, 3.0, 4.0)) {
               this.nextCombatTeleportTick = (long)(this.tickCount + 60);
            } else {
               this.nextCombatTeleportTick = (long)(this.tickCount + 20);
            }
         }
      }
   }

   private boolean tryTeleportNearSafe(LivingEntity target, double minDist, double maxDist) {
      if (!(this.level() instanceof ServerLevel serverLevel)) {
         return false;
      } else {
         minDist = Math.max(1.0, minDist);
         maxDist = Math.max(minDist + 1.0, maxDist);
         Vec3 var30 = this.position().add(0.0, (double)this.getBbHeight() * 0.5, 0.0);

         for (int attempts = 0; attempts < 36; attempts++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            double dist = minDist + this.random.nextDouble() * (maxDist - minDist);
            int dx = Mth.floor(Math.cos(angle) * dist);
            int dz = Mth.floor(Math.sin(angle) * dist);
            int dy = this.random.nextInt(5) - 2;
            if (dx != 0 || dz != 0) {
               BlockPos base = target.blockPosition().offset(dx, dy, dz);
               BlockPos pos = this.findStandableYNear(base);
               if (pos != null && this.isStandable(pos)) {
                  double x = (double)pos.getX() + 0.5;
                  double y = (double)pos.getY();
                  double z = (double)pos.getZ() + 0.5;
                  double distToTargetSqr = target.distanceToSqr(x, y, z);
                  if (!(distToTargetSqr < minDist * minDist) && !(distToTargetSqr > maxDist * maxDist)) {
                     AABB moved = this.getBoundingBox().move(x - this.getX(), y - this.getY(), z - this.getZ());
                     if (this.level().noCollision(this, moved)) {
                        Vec3 newPos = new Vec3(x, y + (double)this.getBbHeight() * 0.5, z);
                        this.spawnTeleportEffects(serverLevel, var30, newPos);
                        this.teleportTo(x, y, z);
                        this.getNavigation().stop();
                        if (target.isAlive()) {
                           this.getLookControl().setLookAt(target, 30.0F, 30.0F);
                        }

                        return true;
                     }
                  }
               }
            }
         }

         return false;
      }
   }

   private void spawnTeleportEffects(ServerLevel serverLevel, Vec3 oldPos, Vec3 newPos) {
      serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(), oldPos.x, oldPos.y, oldPos.z, 1, 0.0, 0.0, 0.0, 0.0);
      serverLevel.sendParticles((SimpleParticleType)ThedullingModParticleTypes.EFFECT.get(), newPos.x, newPos.y, newPos.z, 1, 0.0, 0.0, 0.0, 0.0);
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "wraithteleport"));
      if (sound != null) {
         serverLevel.playSound(null, oldPos.x, oldPos.y, oldPos.z, sound, SoundSource.HOSTILE, 1.0F, 0.92F + this.getRandom().nextFloat() * 0.16F);
      }
   }

   private boolean isHoldingRangedWeapon() {
      Item item = this.getMainHandItem().getItem();
      return item instanceof BowItem || item instanceof CrossbowItem;
   }

   private boolean isHoldingCrossbow() {
      return this.getMainHandItem().getItem() instanceof CrossbowItem;
   }

   private boolean hasUsableShield() {
      ItemStack offhand = this.getItemBySlot(EquipmentSlot.OFFHAND);
      return this.shieldDisabledTicks <= 0 && !offhand.isEmpty() && offhand.getItem() instanceof ShieldItem;
   }

   private void raiseShield(int ticks) {
      if (this.hasUsableShield() && this.shieldDisabledTicks <= 0) {
         this.shieldBlockTicks = Math.max(this.shieldBlockTicks, ticks);
         if (!this.isBlocking()) {
            this.startUsingItem(InteractionHand.OFF_HAND);
         }
      }
   }

   private void disableShieldFor(int ticks) {
      this.stopUsingItem();
      this.shieldDisabledTicks = Math.max(this.shieldDisabledTicks, ticks);
      this.shieldBlockTicks = 0;
      this.shieldCooldownTicks = Math.max(this.shieldCooldownTicks, ticks);
      this.level().playSound(null, this.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.0F, 0.8F + this.getRandom().nextFloat() * 0.2F);
   }

   private boolean tryBlockDamage(DamageSource source, float amount) {
      if (!this.canAttemptShieldBlock(source)) {
         return false;
      } else if (!this.shouldTryShieldAgainst(source)) {
         return false;
      } else {
         this.raiseShield(20 + this.random.nextInt(8));
         if (this.isBlocking() && this.isDamageSourceBlocked(source)) {
            this.hurtCurrentlyUsedShield(amount);
            LivingEntity attacker = this.getLivingAttacker(source);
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
      } else if (this.shieldCooldownTicks > 0 || this.shieldDisabledTicks > 0) {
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

   private boolean shouldTryShieldAgainst(DamageSource source) {
      boolean projectile = source.is(DamageTypeTags.IS_PROJECTILE) || source.getDirectEntity() instanceof Projectile;
      boolean melee = source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK) || this.isDirectLivingMeleeHit(source);
      return projectile || melee && this.getRandom().nextFloat() < 0.35F;
   }

   private boolean isDirectLivingMeleeHit(DamageSource source) {
      Entity attacker = source.getEntity();
      Entity direct = source.getDirectEntity();
      return attacker instanceof LivingEntity && attacker == direct && attacker != this;
   }

   private LivingEntity getLivingAttacker(DamageSource source) {
      Entity var3 = source.getEntity();
      if (var3 instanceof LivingEntity) {
         return (LivingEntity)var3;
      } else {
         var3 = source.getDirectEntity();
         return var3 instanceof LivingEntity ? (LivingEntity)var3 : null;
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

   private void maybeDisableShieldFromBlockedAttack(DamageSource source, LivingEntity attacker) {
      if (attacker != null && source.getDirectEntity() == attacker) {
         ItemStack weapon = attacker.getMainHandItem();
         if (!weapon.isEmpty() && weapon.getItem() instanceof AxeItem) {
            this.disableShieldFor(100);
         }
      }
   }

   @Nullable
   private BlockPos findStandableYNear(BlockPos start) {
      for (int dy = -2; dy <= 2; dy++) {
         BlockPos p = start.offset(0, dy, 0);
         if (this.isStandable(p)) {
            return p;
         }
      }

      return null;
   }

   private boolean isStandable(BlockPos pos) {
      BlockPos below = pos.below();
      BlockState floor = this.level().getBlockState(below);
      if (!floor.isFaceSturdy(this.level(), below, Direction.UP)) {
         return false;
      } else {
         BlockState at = this.level().getBlockState(pos);
         BlockState head = this.level().getBlockState(pos.above());
         return at.getCollisionShape(this.level(), pos).isEmpty() && head.getCollisionShape(this.level(), pos.above()).isEmpty();
      }
   }

   public boolean doHurtTarget(Entity victim) {
      boolean hit = super.doHurtTarget(victim);
      if (hit && victim instanceof LivingEntity le) {
         le.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, true, true));
      }

      return hit;
   }

   private void populateRandomArmor(DifficultyInstance difficulty) {
      DeepwraithEntity.ArmorTierChoice tier = this.pickArmorTier();
      int pieces = this.pickArmorPieceCount(tier);
      if (pieces > 0) {
         ArrayList<EquipmentSlot> slots = new ArrayList<>();
         slots.add(EquipmentSlot.HEAD);
         slots.add(EquipmentSlot.CHEST);
         slots.add(EquipmentSlot.LEGS);
         slots.add(EquipmentSlot.FEET);
         Collections.shuffle(slots, new Random(this.getRandom().nextLong()));

         for (int i = 0; i < pieces && i < slots.size(); i++) {
            EquipmentSlot slot = slots.get(i);
            Item armor = this.getArmorItemForSlot(tier, slot);
            if (armor != null) {
               this.setItemSlot(slot, this.maybeEnchant(new ItemStack(armor), difficulty, this.getArmorEnchantChance(tier)));
            }
         }
      }
   }

   private DeepwraithEntity.ArmorTierChoice pickArmorTier() {
      int roll = this.getRandom().nextInt(100);
      if (roll < 36) {
         return DeepwraithEntity.ArmorTierChoice.LEATHER;
      } else if (roll < 64) {
         return DeepwraithEntity.ArmorTierChoice.CHAINMAIL;
      } else if (roll < 86) {
         return DeepwraithEntity.ArmorTierChoice.IRON;
      } else {
         return roll < 97 ? DeepwraithEntity.ArmorTierChoice.GOLD : DeepwraithEntity.ArmorTierChoice.DIAMOND;
      }
   }

   private int pickArmorPieceCount(DeepwraithEntity.ArmorTierChoice tier) {
      int roll = this.getRandom().nextInt(100);

      int penalty = switch (tier) {
         case LEATHER -> 0;
         case CHAINMAIL -> 8;
         case IRON -> 16;
         case GOLD -> 20;
         case DIAMOND -> 32;
      };
      roll += penalty;
      if (roll < 35) {
         return 1;
      } else if (roll < 62) {
         return 2;
      } else if (roll < 82) {
         return 3;
      } else {
         return roll < 94 ? 4 : 0;
      }
   }

   private float getArmorEnchantChance(DeepwraithEntity.ArmorTierChoice tier) {
      return switch (tier) {
         case LEATHER -> 0.1F;
         case CHAINMAIL -> 0.14F;
         case IRON -> 0.18F;
         case GOLD -> 0.32F;
         case DIAMOND -> 0.24F;
      };
   }

   private Item getArmorItemForSlot(DeepwraithEntity.ArmorTierChoice tier, EquipmentSlot slot) {
      return switch (tier) {
         case LEATHER -> {
            switch (slot) {
               case HEAD:
                  yield Items.LEATHER_HELMET;
               case CHEST:
                  yield Items.LEATHER_CHESTPLATE;
               case LEGS:
                  yield Items.LEATHER_LEGGINGS;
               case FEET:
                  yield Items.LEATHER_BOOTS;
               default:
                  yield null;
            }
         }
         case CHAINMAIL -> {
            switch (slot) {
               case HEAD:
                  yield Items.CHAINMAIL_HELMET;
               case CHEST:
                  yield Items.CHAINMAIL_CHESTPLATE;
               case LEGS:
                  yield Items.CHAINMAIL_LEGGINGS;
               case FEET:
                  yield Items.CHAINMAIL_BOOTS;
               default:
                  yield null;
            }
         }
         case IRON -> {
            switch (slot) {
               case HEAD:
                  yield Items.IRON_HELMET;
               case CHEST:
                  yield Items.IRON_CHESTPLATE;
               case LEGS:
                  yield Items.IRON_LEGGINGS;
               case FEET:
                  yield Items.IRON_BOOTS;
               default:
                  yield null;
            }
         }
         case GOLD -> {
            switch (slot) {
               case HEAD:
                  yield Items.GOLDEN_HELMET;
               case CHEST:
                  yield Items.GOLDEN_CHESTPLATE;
               case LEGS:
                  yield Items.GOLDEN_LEGGINGS;
               case FEET:
                  yield Items.GOLDEN_BOOTS;
               default:
                  yield null;
            }
         }
         case DIAMOND -> {
            switch (slot) {
               case HEAD:
                  yield Items.DIAMOND_HELMET;
               case CHEST:
                  yield Items.DIAMOND_CHESTPLATE;
               case LEGS:
                  yield Items.DIAMOND_LEGGINGS;
               case FEET:
                  yield Items.DIAMOND_BOOTS;
               default:
                  yield null;
            }
         }
      };
   }

   private ItemStack maybeEnchant(ItemStack stack, DifficultyInstance difficulty, float chance) {
      if (stack.isEmpty()) {
         return stack;
      } else {
         float localDifficulty = difficulty == null ? 1.0F : difficulty.getEffectiveDifficulty();
         if (this.getRandom().nextFloat() > chance + localDifficulty * 0.035F) {
            return stack;
         } else {
            int level = 5 + this.getRandom().nextInt(8) + Mth.floor(localDifficulty * 3.0F);
            if (this.getRandom().nextFloat() < 0.08F) {
               level += 8 + this.getRandom().nextInt(8);
            }

            return EnchantmentHelper.enchantItem(this.getRandom(), stack, level, false);
         }
      }
   }

   private void populateDeepwraithEquipment(DifficultyInstance difficulty) {
      this.setItemSlot(EquipmentSlot.MAINHAND, this.makeRandomWeapon(difficulty));
      if (this.getRandom().nextFloat() < 0.28F) {
         this.setItemSlot(EquipmentSlot.OFFHAND, this.maybeEnchant(new ItemStack(Items.SHIELD), difficulty, 0.18F));
      }

      this.populateRandomArmor(difficulty);
      this.setDropChance(EquipmentSlot.MAINHAND, 0.08F);
      this.setDropChance(EquipmentSlot.OFFHAND, 0.05F);
      this.setDropChance(EquipmentSlot.HEAD, 0.05F);
      this.setDropChance(EquipmentSlot.CHEST, 0.05F);
      this.setDropChance(EquipmentSlot.LEGS, 0.05F);
      this.setDropChance(EquipmentSlot.FEET, 0.05F);
   }

   private ItemStack makeRandomWeapon(DifficultyInstance difficulty) {
      int rangedRoll = this.getRandom().nextInt(100);
      Item item;
      if (rangedRoll < 14) {
         item = Items.BOW;
      } else if (rangedRoll < 22) {
         item = Items.CROSSBOW;
      } else {
         item = this.pickWeightedWeapon();
      }

      return this.maybeEnchant(new ItemStack(item), difficulty, 0.3F);
   }

   private Item pickWeightedWeapon() {
      int materialRoll = this.getRandom().nextInt(100);
      Item sword;
      Item axe;
      if (materialRoll < 42) {
         sword = Items.STONE_SWORD;
         axe = Items.STONE_AXE;
      } else if (materialRoll < 78) {
         sword = Items.IRON_SWORD;
         axe = Items.IRON_AXE;
      } else if (materialRoll < 94) {
         sword = Items.GOLDEN_SWORD;
         axe = Items.GOLDEN_AXE;
      } else {
         sword = Items.DIAMOND_SWORD;
         axe = Items.DIAMOND_AXE;
      }

      return this.getRandom().nextBoolean() ? sword : axe;
   }

   public SpawnGroupData finalizeSpawn(
      ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData livingdata, @Nullable CompoundTag tag
   ) {
      SpawnGroupData data = super.finalizeSpawn(world, difficulty, reason, livingdata, tag);
      this.populateDeepwraithEquipment(difficulty);
      return data;
   }

   public static void init() {
      SpawnPlacements.register(
         (EntityType)ThedullingModEntities.DEEPWRAITH.get(),
         Type.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (entityType, world, reason, pos, random) -> world.getDifficulty() != Difficulty.PEACEFUL
               && Monster.isDarkEnoughToSpawn(world, pos, random)
               && Mob.checkMobSpawnRules(entityType, world, reason, pos, random)
      );
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.25)
         .add(Attributes.MAX_HEALTH, 20.0)
         .add(Attributes.ARMOR, 0.0)
         .add(Attributes.ATTACK_DAMAGE, 2.0)
         .add(Attributes.FOLLOW_RANGE, 24.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
         .add(Attributes.ATTACK_KNOCKBACK, 0.1);
   }

   private static enum ArmorTierChoice {
      LEATHER,
      CHAINMAIL,
      IRON,
      GOLD,
      DIAMOND;
   }

   private static class DeepwraithRangedWeaponGoal extends Goal {
      private final DeepwraithEntity mob;
      private int cooldown = 20;
      private int drawTicks = 0;
      private boolean drawing = false;
      private static final double MIN_DIST = 7.0;
      private static final double MAX_DIST = 15.0;

      private DeepwraithRangedWeaponGoal(DeepwraithEntity mob) {
         this.mob = mob;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive() && this.mob.isHoldingRangedWeapon();
      }

      public boolean canContinueToUse() {
         return this.canUse();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void stop() {
         this.mob.stopUsingItem();
         this.mob.getNavigation().stop();
         this.drawing = false;
         this.drawTicks = 0;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double distSqr = this.mob.distanceToSqr(target);
            double minSqr = 49.0;
            double maxSqr = 225.0;
            if (this.cooldown > 0) {
               this.cooldown--;
            }

            if (this.drawing) {
               this.mob.getNavigation().stop();
               this.drawTicks--;
               if (this.drawTicks <= 0) {
                  boolean crossbow = this.mob.isHoldingCrossbow();
                  this.mob.tryTeleportNearSafe(target, 7.0, 13.0);
                  this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
                  this.mob.fireDeepwraithArrowAt(target, crossbow);
                  this.mob.stopUsingItem();
                  this.drawing = false;
                  this.cooldown = crossbow ? 45 : 35;
               }
            } else if (distSqr < minSqr) {
               Vec3 away = DefaultRandomPos.getPosAway(this.mob, 10, 6, target.position());
               if (away != null) {
                  this.mob.getNavigation().moveTo(away.x, away.y, away.z, 1.1);
               }
            } else if (distSqr > maxSqr) {
               this.mob.getNavigation().moveTo(target, 1.1);
            } else {
               this.mob.getNavigation().stop();
               if (this.cooldown <= 0 && this.mob.hasLineOfSight(target)) {
                  this.drawing = true;
                  this.drawTicks = this.mob.isHoldingCrossbow() ? 25 : 20;
                  this.mob.startUsingItem(InteractionHand.MAIN_HAND);
               }
            }
         }
      }
   }

   private static class DeepwraithSafeMeleeGoal extends Goal {
      private final DeepwraithEntity mob;
      private final double speed;
      private int attackCooldown = 0;

      private DeepwraithSafeMeleeGoal(DeepwraithEntity mob, double speed) {
         this.mob = mob;
         this.speed = speed;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         LivingEntity target = this.mob.getTarget();
         return target != null && target.isAlive() && !this.mob.isHoldingRangedWeapon();
      }

      public boolean canContinueToUse() {
         return this.canUse();
      }

      public boolean requiresUpdateEveryTick() {
         return true;
      }

      public void tick() {
         LivingEntity target = this.mob.getTarget();
         if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (this.attackCooldown > 0) {
               this.attackCooldown--;
            }

            double reachSqr = (double)(this.mob.getBbWidth() * this.mob.getBbWidth() + target.getBbWidth()) + 1.5;
            if (this.mob.distanceToSqr(target) <= reachSqr) {
               this.mob.getNavigation().stop();
               if (this.attackCooldown <= 0) {
                  this.attackCooldown = 20;
                  this.mob.swing(InteractionHand.MAIN_HAND);
                  this.mob.doHurtTarget(target);
               }
            } else {
               this.mob.getNavigation().moveTo(target, this.speed);
            }
         }
      }
   }
}
