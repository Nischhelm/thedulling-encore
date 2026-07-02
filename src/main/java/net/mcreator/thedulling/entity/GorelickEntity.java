package net.mcreator.thedulling.entity;

import com.google.common.collect.Multimap;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.GorelickEatFoodGoal;
import net.mcreator.thedulling.GorelickMenu;
import net.mcreator.thedulling.GorelickTrust;
import net.mcreator.thedulling.VeilMindControl;
import net.mcreator.thedulling.event.DullingAdvancementEvents;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.procedures.GreetanimProcedure;
import net.mcreator.thedulling.procedures.SearchanimProcedure;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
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

public class GorelickEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(GorelickEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(GorelickEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(GorelickEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final ResourceKey<Structure> GORELICK_SETTLEMENT = ResourceKey.create(
      Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath("thedulling", "gorelick_settlement")
   );
   private static final String NBT_SETTLEMENT_HOME = "GorelickSettlementHome";
   private static final String NBT_HOME_SET = "Set";
   private static final String NBT_HOME_X = "X";
   private static final String NBT_HOME_Y = "Y";
   private static final String NBT_HOME_Z = "Z";
   private static final String NBT_HOME_R = "R";
   private boolean hasSettlementHome = false;
   private BlockPos settlementHome = BlockPos.ZERO;
   private int settlementHomeRadius = 0;
   private long nextSettlementScanTick = 0L;
   private static final int SLOT_MAINHAND = 0;
   private static final int SLOT_OFFHAND = 1;
   private static final int SLOT_HEAD = 2;
   private static final int SLOT_CHEST = 3;
   private static final int SLOT_LEGS = 4;
   private static final int SLOT_FEET = 5;
   private static final int FIRST_BACKPACK_SLOT = 6;
   private static final int LAST_BACKPACK_SLOT = 26;
   private static final String NBT_GIFT_DAY = "GorelickGiftDay";
   private static final ResourceLocation GIFT_ITEM_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "gorelick_gift");
   private long lastGiftDay = -1L;
   private static final int TRUST_FLESH_APPLE = 650;
   private static final String NBT_FLESHAPPLE_DAY = "GorelickFleshAppleDay";
   private static final ResourceLocation FLESH_APPLE_ITEM_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "flesh_apple");
   private long lastFleshAppleDay = -1L;
   private int pendingTumorTicks = 0;
   private static final UUID OFFHAND_DAMAGE_UUID = UUID.fromString("3e4d0b8e-2c8f-4d47-9a1a-0a6a74af0e31");
   private static final int TRUST_TO_RIDE = 600;
   private static final int LEAP_COOLDOWN_TICKS = 20;
   private static final double LEAP_VELOCITY = 0.65;
   private int leapCooldownTicks = 0;
   private int mountedAttackCooldownTicks = 0;
   private static final Method RIDER_IS_JUMPING_METHOD;
   private static final Field RIDER_JUMPING_FIELD;
   private boolean eatingFood = false;
   private long nextSearchAnimTick = -1L;
   private boolean wasIdleForSearch = false;
   private final Set<UUID> gorelicksInGreetRange = new HashSet<>();
   private static final int TRUST_HOSTILE_BELOW = 0;
   private static final int TRUST_FORGIVE_HIT_AT = 750;
   private static final int PROVOKED_TICKS = 600;
   private static final int TRUST_INVENTORY_ACCESS = 1000;
   private static final String NBT_INV = "GorelickInv";
   private final SimpleContainer gorelickInventory = new SimpleContainer(27) {
      public boolean stillValid(Player player) {
         return GorelickEntity.this.isAlive() && player.distanceToSqr(GorelickEntity.this) <= 64.0;
      }

      public void setChanged() {
         super.setChanged();
         if (!GorelickEntity.this.level().isClientSide) {
            GorelickEntity.this.syncEquipmentFromInventory();
            GorelickEntity.this.onInventoryChanged();
         }
      }
   };
   @Nullable
   private UUID provokedPlayer;
   private long provokedUntilTick;
   @Nullable
   private UUID forgivenPlayer;
   private long forgivenUntilTick;
   private static final TagKey<EntityType<?>> GORELICK_KIND_TAG;
   private static final TagKey<EntityType<?>> DULL_TAG;
   String prevAnim = "empty";

   private static boolean isRiderJumpingSafe(LivingEntity rider) {
      try {
         if (RIDER_IS_JUMPING_METHOD != null && RIDER_IS_JUMPING_METHOD.invoke(rider) instanceof Boolean b) {
            return b;
         }
      } catch (Throwable var4) {
      }

      try {
         if (RIDER_JUMPING_FIELD != null) {
            return RIDER_JUMPING_FIELD.getBoolean(rider);
         }
      } catch (Throwable var3) {
      }

      return false;
   }

   public boolean isDesiredPickup(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (isFood(stack)) {
         return true;
      } else {
         return stack.getItem() instanceof ArmorItem ? true : this.meleeWeaponScore(stack) > Double.NEGATIVE_INFINITY;
      }
   }

   private static boolean isFood(ItemStack stack) {
      return stack != null && !stack.isEmpty() && stack.getItem().isEdible();
   }

   public boolean isEatingFood() {
      return this.eatingFood;
   }

   public void setEatingFood(boolean eating) {
      this.eatingFood = eating;
   }

   public void giveBackpackOrDrop(ItemStack stack) {
      if (!this.level().isClientSide) {
         if (stack != null && !stack.isEmpty()) {
            ItemStack rem = this.insertIntoBackpack(stack);
            if (!rem.isEmpty()) {
               this.spawnAtLocation(rem);
            }
         }
      }
   }

   public SimpleContainer gorelickInv() {
      return this.gorelickInventory;
   }

   private void syncEquipmentFromInventory() {
      this.setItemSlot(EquipmentSlot.MAINHAND, this.gorelickInventory.getItem(0));
      this.setItemSlot(EquipmentSlot.OFFHAND, this.gorelickInventory.getItem(1));
      this.setItemSlot(EquipmentSlot.HEAD, this.gorelickInventory.getItem(2));
      this.setItemSlot(EquipmentSlot.CHEST, this.gorelickInventory.getItem(3));
      this.setItemSlot(EquipmentSlot.LEGS, this.gorelickInventory.getItem(4));
      this.setItemSlot(EquipmentSlot.FEET, this.gorelickInventory.getItem(5));
   }

   private void setSettlementHome(BlockPos center, int radius) {
      if (center != null) {
         this.hasSettlementHome = true;
         this.settlementHome = center;
         this.settlementHomeRadius = Math.max(8, radius);
         this.restrictTo(this.settlementHome, this.settlementHomeRadius);
      }
   }

   private void tickSettlementBinding() {
      if (this.level() instanceof ServerLevel sl) {
         if (!this.isVehicle()) {
            if (this.getTarget() == null && !this.isAggressive()) {
               long now = sl.getGameTime();
               if (now >= this.nextSettlementScanTick) {
                  if (this.hasSettlementHome) {
                     if (!this.hasRestriction()
                        || !this.getRestrictCenter().equals(this.settlementHome)
                        || this.getRestrictRadius() != (float)this.settlementHomeRadius) {
                        this.restrictTo(this.settlementHome, this.settlementHomeRadius);
                     }

                     this.nextSettlementScanTick = now + 200L;
                  } else {
                     StructureStart start = sl.structureManager().getStructureWithPieceAt(this.blockPosition(), GORELICK_SETTLEMENT);
                     if (start != null && start.isValid()) {
                        BoundingBox bb = start.getBoundingBox();
                        BlockPos center = bb.getCenter();
                        int radius = Math.max(bb.getXSpan(), bb.getZSpan()) / 2 + 8;
                        this.setSettlementHome(center, radius);
                        this.nextSettlementScanTick = now + 200L;
                     } else {
                        this.nextSettlementScanTick = now + 40L;
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isGiftItem(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Item gift = (Item)ForgeRegistries.ITEMS.getValue(GIFT_ITEM_ID);
         return gift != null && stack.is(gift);
      } else {
         return false;
      }
   }

   private void tryAcceptGift(Player player, ItemStack held) {
      long day = this.level().getDayTime() / 24000L;
      if (day == this.lastGiftDay) {
         player.displayClientMessage(
            Component.literal("Excess generosity is frowned upon in Gorelick culture, try again tomorrow.").withStyle(ChatFormatting.RED), true
         );
      } else {
         this.lastGiftDay = day;
         if (!player.getAbilities().instabuild) {
            held.shrink(1);
         }

         GorelickTrust.addTrust(player, 50);
         if (player instanceof ServerPlayer sp) {
            DullingAdvancementEvents.award(sp, ResourceLocation.fromNamespaceAndPath("thedulling", "fleshkin"), "unlocked");
         }
      }
   }

   private boolean isProvokedAt(Player p) {
      return this.provokedPlayer != null && this.provokedPlayer.equals(p.getUUID()) && this.level().getGameTime() <= this.provokedUntilTick;
   }

   private void clearProvocation() {
      this.provokedPlayer = null;
      this.provokedUntilTick = 0L;
   }

   private void provoke(Player p) {
      this.provokedPlayer = p.getUUID();
      this.provokedUntilTick = this.level().getGameTime() + 600L;
   }

   private boolean wasForgivenRecently(Player p) {
      return this.forgivenPlayer != null && this.forgivenPlayer.equals(p.getUUID()) && this.level().getGameTime() <= this.forgivenUntilTick;
   }

   private void markForgiven(Player p) {
      this.forgivenPlayer = p.getUUID();
      this.forgivenUntilTick = this.level().getGameTime() + 40L;
   }

   private static boolean isInnatelyHostile(LivingEntity e) {
      if (e != null && e.isAlive()) {
         if (e.getType().is(DULL_TAG)) {
            return true;
         } else {
            return e instanceof Mob m ? VeilMindControl.isVeiled(m) : false;
         }
      } else {
         return false;
      }
   }

   public GorelickEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends GorelickEntity>)ThedullingModEntities.GORELICK.get(), world);
   }

   public GorelickEntity(EntityType<? extends GorelickEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(2.6F);
      this.setPersistenceRequired();
      this.setCanPickUpLoot(true);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "gorelickfinal");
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
      this.goalSelector.addGoal(1, new GorelickEatFoodGoal(this));
      this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.5, false) {
         protected double getAttackReachSqr(LivingEntity entity) {
            return (double)(this.mob.getBbWidth() * this.mob.getBbWidth() + entity.getBbWidth());
         }
      });
      this.goalSelector.addGoal(3, new GorelickDesiredItemPickupGoal(this, 1.15, 12.0));
      this.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
      this.goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
      this.targetSelector.addGoal(6, new GorelickEntity.TrustAwarePlayerTargetGoal(this));
      this.targetSelector
         .addGoal(
            7, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, e -> e != null && !(e instanceof Player) && isInnatelyHostile(e))
         );
      HurtByTargetGoal retaliate = new HurtByTargetGoal(this) {
         public boolean canUse() {
            LivingEntity attacker = this.mob.getLastHurtByMob();
            if (attacker == null || !attacker.isAlive()) {
               return false;
            } else if (attacker instanceof Player p) {
               return GorelickEntity.this.wasForgivenRecently(p) ? false : GorelickTrust.getTrust(p) < 750 && super.canUse();
            } else {
               return GorelickEntity.isInnatelyHostile(attacker) && super.canUse();
            }
         }

         public boolean canContinueToUse() {
            if (this.mob.getTarget() instanceof Player p && GorelickTrust.getTrust(p) >= 750) {
               return false;
            }

            return super.canContinueToUse();
         }

         public void stop() {
            super.stop();
            GorelickEntity.this.clearProvocation();
            GorelickEntity.this.setTarget(null);
            GorelickEntity.this.setAggressive(false);
            GorelickEntity.this.getNavigation().stop();
         }
      };
      retaliate.setAlertOthers(new Class[0]);
      this.targetSelector.addGoal(8, retaliate);
      this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
      this.goalSelector.addGoal(10, new FloatGoal(this));
      this.addProfessionGoals();
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   private void maybeEquipBestMeleeWeapon() {
      if (!this.level().isClientSide) {
         if (!this.isEatingFood()) {
            ItemStack current = this.gorelickInventory.getItem(0);
            double currentScore = this.meleeWeaponScore(current);
            int bestSlot = -1;
            double bestScore = currentScore;
            ItemStack off = this.gorelickInventory.getItem(1);
            double sc = this.meleeWeaponScore(off);
            if (sc > currentScore) {
               bestScore = sc;
               bestSlot = 1;
            }

            for (int i = 6; i <= 26; i++) {
               ItemStack s = this.gorelickInventory.getItem(i);
               double scx = this.meleeWeaponScore(s);
               if (scx > bestScore) {
                  bestScore = scx;
                  bestSlot = i;
               }
            }

            if (bestSlot >= 0) {
               off = this.gorelickInventory.getItem(bestSlot);
               this.gorelickInventory.setItem(bestSlot, current);
               this.gorelickInventory.setItem(0, off);
               this.gorelickInventory.setChanged();
            }
         }
      }
   }

   private static int invSlotForEquipment(EquipmentSlot slot) {
      return switch (slot) {
         case HEAD -> 2;
         case CHEST -> 3;
         case LEGS -> 4;
         case FEET -> 5;
         default -> -1;
      };
   }

   private double armorScore(ItemStack stack, EquipmentSlot slot) {
      if (stack != null && !stack.isEmpty()) {
         if (!(stack.getItem() instanceof ArmorItem ai)) {
            return Double.NEGATIVE_INFINITY;
         } else if (ai.getEquipmentSlot() != slot) {
            return Double.NEGATIVE_INFINITY;
         } else {
            Multimap<Attribute, AttributeModifier> mods = stack.getAttributeModifiers(slot);
            double armor = 0.0;
            double tough = 0.0;
            double kbRes = 0.0;

            for (AttributeModifier m : mods.get(Attributes.ARMOR)) {
               armor += m.getAmount();
            }

            for (AttributeModifier m : mods.get(Attributes.ARMOR_TOUGHNESS)) {
               tough += m.getAmount();
            }

            for (AttributeModifier m : mods.get(Attributes.KNOCKBACK_RESISTANCE)) {
               kbRes += m.getAmount();
            }

            int prot = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.ALL_DAMAGE_PROTECTION, stack);
            int blast = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLAST_PROTECTION, stack);
            int fire = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_PROTECTION, stack);
            int proj = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.PROJECTILE_PROTECTION, stack);
            int unb = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.UNBREAKING, stack);
            int mend = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.MENDING, stack);
            return armor * 1000.0
               + tough * 100.0
               + kbRes * 800.0
               + (double)prot * 40.0
               + (double)blast * 20.0
               + (double)fire * 20.0
               + (double)proj * 20.0
               + (double)unb * 5.0
               + (double)mend * 10.0;
         }
      } else {
         return Double.NEGATIVE_INFINITY;
      }
   }

   private boolean maybeEquipBestArmorFor(EquipmentSlot slot) {
      int equipInvSlot = invSlotForEquipment(slot);
      if (equipInvSlot < 0) {
         return false;
      } else {
         ItemStack current = this.gorelickInventory.getItem(equipInvSlot);
         double currentScore = this.armorScore(current, slot);
         int bestSlot = -1;
         double bestScore = currentScore;

         for (int i = 6; i <= 26; i++) {
            ItemStack s = this.gorelickInventory.getItem(i);
            double sc = this.armorScore(s, slot);
            if (sc > bestScore) {
               bestScore = sc;
               bestSlot = i;
            }
         }

         if (bestSlot >= 0) {
            ItemStack best = this.gorelickInventory.getItem(bestSlot);
            this.gorelickInventory.setItem(bestSlot, current);
            this.gorelickInventory.setItem(equipInvSlot, best);
            this.gorelickInventory.setChanged();
            return true;
         } else {
            return false;
         }
      }
   }

   private void maybeEquipBestArmorAll() {
      if (!this.level().isClientSide) {
         if (!this.isEatingFood()) {
            this.maybeEquipBestArmorFor(EquipmentSlot.HEAD);
            this.maybeEquipBestArmorFor(EquipmentSlot.CHEST);
            this.maybeEquipBestArmorFor(EquipmentSlot.LEGS);
            this.maybeEquipBestArmorFor(EquipmentSlot.FEET);
         }
      }
   }

   protected double meleeWeaponScore(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Multimap<Attribute, AttributeModifier> mods = stack.getAttributeModifiers(EquipmentSlot.MAINHAND);
         double dmg = 0.0;
         double spd = 0.0;

         for (AttributeModifier m : mods.get(Attributes.ATTACK_DAMAGE)) {
            dmg += m.getAmount();
         }

         for (AttributeModifier m : mods.get(Attributes.ATTACK_SPEED)) {
            spd += m.getAmount();
         }

         return dmg <= 0.0 ? Double.NEGATIVE_INFINITY : dmg * 1000.0 + spd;
      } else {
         return Double.NEGATIVE_INFINITY;
      }
   }

   private static void forceTrust(Player p, int value) {
      int cur = GorelickTrust.getTrust(p);
      GorelickTrust.addTrust(p, value - cur);
   }

   private double meleeWeaponDamageBonus(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Multimap<Attribute, AttributeModifier> mods = stack.getAttributeModifiers(EquipmentSlot.MAINHAND);
         double dmg = 0.0;

         for (AttributeModifier m : mods.get(Attributes.ATTACK_DAMAGE)) {
            dmg += m.getAmount();
         }

         return Math.max(0.0, dmg);
      } else {
         return 0.0;
      }
   }

   private void syncOffhandBonusDamageModifier() {
      if (!this.level().isClientSide) {
         if (!this.isEatingFood()) {
            AttributeInstance inst = this.getAttribute(Attributes.ATTACK_DAMAGE);
            if (inst != null) {
               inst.removeModifier(OFFHAND_DAMAGE_UUID);
               ItemStack off = this.getOffhandItem();
               double bonus = this.meleeWeaponDamageBonus(off);
               if (bonus > 0.0) {
                  inst.addTransientModifier(new AttributeModifier(OFFHAND_DAMAGE_UUID, "Gorelick offhand weapon bonus", bonus, Operation.ADDITION));
               }
            }
         }
      }
   }

   private void applyOffhandHitEffects(LivingEntity target) {
      ItemStack off = this.getOffhandItem();
      if (off != null && !off.isEmpty()) {
         if (this.meleeWeaponScore(off) != Double.NEGATIVE_INFINITY) {
            off.getItem().hurtEnemy(off, target, this);
            int fire = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.FIRE_ASPECT, off);
            if (fire > 0) {
               target.setSecondsOnFire(fire * 4);
            }

            int kb = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.KNOCKBACK, off);
            if (kb > 0) {
               float yawRad = this.getYRot() * (float) (Math.PI / 180.0);
               target.knockback((double)kb * 0.5, (double)Mth.sin(yawRad), (double)(-Mth.cos(yawRad)));
            }
         }
      }
   }

   public boolean doHurtTarget(Entity entity) {
      boolean hit = super.doHurtTarget(entity);
      if (hit && entity instanceof LivingEntity le) {
         this.applyOffhandHitEffects(le);
      }

      return hit;
   }

   private boolean maybeEquipBestOffhandWeapon() {
      if (this.level().isClientSide) {
         return false;
      } else if (this.isEatingFood()) {
         return false;
      } else {
         ItemStack main = this.gorelickInventory.getItem(0);
         if (this.meleeWeaponScore(main) == Double.NEGATIVE_INFINITY) {
            return false;
         } else {
            ItemStack currentOff = this.gorelickInventory.getItem(1);
            double currentScore = this.meleeWeaponScore(currentOff);
            int bestSlot = -1;
            double bestScore = currentScore;

            for (int i = 6; i <= 26; i++) {
               ItemStack s = this.gorelickInventory.getItem(i);
               double sc = this.meleeWeaponScore(s);
               if (sc > bestScore) {
                  bestScore = sc;
                  bestSlot = i;
               }
            }

            if (bestSlot >= 0) {
               ItemStack best = this.gorelickInventory.getItem(bestSlot);
               this.gorelickInventory.setItem(bestSlot, currentOff);
               this.gorelickInventory.setItem(1, best);
               this.gorelickInventory.setChanged();
               return true;
            } else {
               return false;
            }
         }
      }
   }

   protected final SimpleContainer getGorelickInventory() {
      return this.gorelickInventory;
   }

   protected void addProfessionGoals() {
   }

   protected void onInventoryChanged() {
   }

   public boolean wantsToPickUp(ItemStack stack) {
      return this.canInsertIntoBackpack(stack);
   }

   protected void pickUpItem(ItemEntity itemEntity) {
      if (!this.level().isClientSide) {
         if (itemEntity != null && itemEntity.isAlive()) {
            ItemStack stack = itemEntity.getItem();
            if (!stack.isEmpty()) {
               ItemStack remaining = this.insertIntoBackpack(stack);
               int taken = stack.getCount() - remaining.getCount();
               if (taken > 0) {
                  this.take(itemEntity, taken);
                  if (remaining.isEmpty()) {
                     itemEntity.discard();
                  } else {
                     itemEntity.setItem(remaining);
                  }

                  if (!this.isEatingFood()) {
                     this.maybeEquipBestMeleeWeapon();
                     this.maybeEquipBestOffhandWeapon();
                     this.maybeEquipBestArmorAll();
                     this.syncOffhandBonusDamageModifier();
                  }
               }
            }
         }
      }
   }

   public void forcePickupItem(ItemEntity itemEntity) {
      if (itemEntity != null && itemEntity.isAlive()) {
         this.pickUpItem(itemEntity);
      }
   }

   private boolean canInsertIntoBackpack(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (stack.isStackable()) {
            for (int i = 6; i <= 26; i++) {
               ItemStack existing = this.gorelickInventory.getItem(i);
               if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, stack) && existing.getCount() < existing.getMaxStackSize()) {
                  return true;
               }
            }
         }

         for (int ix = 6; ix <= 26; ix++) {
            if (this.gorelickInventory.getItem(ix).isEmpty()) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private ItemStack insertIntoBackpack(ItemStack incoming) {
      if (incoming != null && !incoming.isEmpty()) {
         ItemStack remaining = incoming.copy();
         if (remaining.isStackable()) {
            for (int i = 6; i <= 26 && !remaining.isEmpty(); i++) {
               ItemStack existing = this.gorelickInventory.getItem(i);
               if (!existing.isEmpty() && ItemStack.isSameItemSameTags(existing, remaining)) {
                  int space = existing.getMaxStackSize() - existing.getCount();
                  if (space > 0) {
                     int move = Math.min(space, remaining.getCount());
                     existing.grow(move);
                     remaining.shrink(move);
                  }
               }
            }
         }

         for (int ix = 6; ix <= 26 && !remaining.isEmpty(); ix++) {
            if (this.gorelickInventory.getItem(ix).isEmpty()) {
               int move = Math.min(remaining.getCount(), remaining.getMaxStackSize());
               ItemStack placed = remaining.split(move);
               this.gorelickInventory.setItem(ix, placed);
            }
         }

         this.gorelickInventory.setChanged();
         return remaining;
      } else {
         return ItemStack.EMPTY;
      }
   }

   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND) {
         ItemStack held = player.getItemInHand(hand);
         if (isFleshAppleItem(held)) {
            if (!this.level().isClientSide) {
               this.tryAcceptFleshApple(player, held);
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide);
         }

         if (isGiftItem(held)) {
            if (!this.level().isClientSide) {
               this.tryAcceptGift(player, held);
            }

            return InteractionResult.sidedSuccess(this.level().isClientSide);
         }
      }

      if (hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()) {
         if (!this.level().isClientSide) {
            int trust = GorelickTrust.getTrust(player);
            if (trust >= 1000) {
               if (player instanceof ServerPlayer sp) {
                  MenuProvider provider = new SimpleMenuProvider(
                     (id, playerInv, p) -> new GorelickMenu(id, playerInv, this.gorelickInventory), Component.literal("Gorelick")
                  );
                  NetworkHooks.openScreen(sp, provider, buf -> buf.writeVarInt(this.getId()));
               }
            } else {
               player.displayClientMessage(
                  Component.literal("The Gorelicks do not trust you enough to freely share their belongings.").withStyle(ChatFormatting.RED), true
               );
            }
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else if (hand == InteractionHand.MAIN_HAND && !player.isShiftKeyDown()) {
         if (!this.level().isClientSide) {
            int trust = GorelickTrust.getTrust(player);
            if (trust >= 600) {
               player.startRiding(this, true);
            } else {
               player.displayClientMessage(Component.literal("The Gorelick refuses to carry you.").withStyle(ChatFormatting.RED), true);
            }
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         return super.mobInteract(player, hand);
      }
   }

   private static boolean isFleshAppleItem(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Item apple = (Item)ForgeRegistries.ITEMS.getValue(FLESH_APPLE_ITEM_ID);
         return apple != null && stack.is(apple);
      } else {
         return false;
      }
   }

   private void tryAcceptFleshApple(Player player, ItemStack held) {
      int trust = GorelickTrust.getTrust(player);
      if (trust < 650) {
         player.displayClientMessage(Component.literal("The Gorelick refuses to eat from your hand.").withStyle(ChatFormatting.RED), true);
      } else {
         long day = this.level().getDayTime() / 24000L;
         if (day == this.lastFleshAppleDay) {
            player.displayClientMessage(Component.literal("It won't accept another flesh apple today.").withStyle(ChatFormatting.RED), true);
         } else {
            this.lastFleshAppleDay = day;
            if (!player.getAbilities().instabuild) {
               held.shrink(1);
            }

            if (this.level() instanceof ServerLevel sl) {
               sl.playSound(null, this.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.NEUTRAL, 1.0F, 1.5F);
               sl.sendParticles(
                  ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + (double)this.getBbHeight() * 0.75, this.getZ(), 10, 0.35, 0.35, 0.35, 0.02
               );
            }

            this.pendingTumorTicks = 40;
         }
      }
   }

   private void tickFleshAppleTumorPop() {
      if (!this.level().isClientSide) {
         if (this.pendingTumorTicks > 0) {
            this.pendingTumorTicks--;
            if (this.pendingTumorTicks <= 0) {
               if (this.level() instanceof ServerLevel sl) {
                  Entity tumor = ((EntityType)ThedullingModEntities.GORELICK_TUMOR.get()).create(sl);
                  if (tumor != null) {
                     double sx = this.getX();
                     double sy = this.getY() + (double)this.getBbHeight() * 0.65;
                     double sz = this.getZ();
                     tumor.moveTo(sx, sy, sz, this.getYRot(), 0.0F);
                     double angle = this.random.nextDouble() * (Math.PI * 2);
                     double horiz = 0.22 + this.random.nextDouble() * 0.18;
                     double vx = Math.cos(angle) * horiz;
                     double vz = Math.sin(angle) * horiz;
                     double vy = 0.18 + this.random.nextDouble() * 0.2;
                     tumor.setDeltaMovement(new Vec3(vx, vy, vz));
                     tumor.hasImpulse = true;
                     sl.addFreshEntity(tumor);
                  }
               }
            }
         }
      }
   }

   protected boolean canAddPassenger(Entity passenger) {
      return passenger instanceof Player && this.getPassengers().isEmpty();
   }

   @Nullable
   public LivingEntity getControllingPassenger() {
      return this.getFirstPassenger() instanceof LivingEntity le ? le : null;
   }

   protected boolean canBeControlledByRider() {
      return this.getControllingPassenger() instanceof Player;
   }

   public double getPassengersRidingOffset() {
      return 2.9;
   }

   public void travel(Vec3 travelVector) {
      if (this.isVehicle() && this.canBeControlledByRider()) {
         LivingEntity rider = this.getControllingPassenger();
         if (rider == null) {
            super.travel(travelVector);
         } else {
            this.setYRot(rider.getYRot());
            this.yRotO = this.getYRot();
            this.setXRot(rider.getXRot() * 0.5F);
            this.setRot(this.getYRot(), this.getXRot());
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();
            if (!this.level().isClientSide && this.onGround() && this.leapCooldownTicks <= 0 && isRiderJumpingSafe(rider)) {
               Vec3 dm = this.getDeltaMovement();
               this.setDeltaMovement(dm.x, 0.65, dm.z);
               this.hasImpulse = true;
               this.leapCooldownTicks = 20;
            }

            float strafe = rider.xxa * 0.75F;
            float forward = rider.zza;
            if (forward < 0.0F) {
               forward *= 0.25F;
            }

            this.setSpeed((float)this.getAttributeValue(Attributes.MOVEMENT_SPEED));
            super.travel(new Vec3((double)strafe, travelVector.y, (double)forward));
         }
      } else {
         super.travel(travelVector);
      }
   }

   private void tickMountedCombat(Player rider) {
      if (this.mountedAttackCooldownTicks <= 0) {
         double scanR = 4.5;
         AABB box = this.getBoundingBox().inflate(scanR, 2.0, scanR);
         List<Mob> attackers = this.level()
            .getEntitiesOfClass(Mob.class, box, mx -> mx != null && mx.isAlive() && mx != this && (mx.getTarget() == rider || mx.getTarget() == this));
         if (!attackers.isEmpty()) {
            Mob best = null;
            double bestD = Double.MAX_VALUE;

            for (Mob m : attackers) {
               double d = this.distanceToSqr(m);
               if (d < bestD) {
                  bestD = d;
                  best = m;
               }
            }

            if (best != null) {
               double reach = (double)(this.getBbWidth() * this.getBbWidth() + best.getBbWidth()) + 4.0;
               if (this.distanceToSqr(best) <= reach) {
                  this.swing(InteractionHand.MAIN_HAND);
                  this.doHurtTarget(best);
                  this.mountedAttackCooldownTicks = 10;
               }
            }
         }
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      boolean result = super.hurt(source, amount);
      if (!this.level().isClientSide && result && source.getEntity() instanceof Player p) {
         int before = GorelickTrust.getTrust(p);
         GorelickTrust.addTrust(p, -50);
         if (!p.isSpectator() && !p.getAbilities().instabuild) {
            if (before >= 750) {
               this.markForgiven(p);
               if (this.getTarget() == p) {
                  this.setTarget(null);
                  this.setAggressive(false);
                  this.getNavigation().stop();
               }
            } else {
               this.provoke(p);
               this.setTarget(p);
               this.setAggressive(true);
            }
         }
      }

      return result;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "gorelickgrumble"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", "entity.ravager.step")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "gorelickhurt"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "gorelickdeath"));
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      NonNullList<ItemStack> items = NonNullList.withSize(this.gorelickInventory.getContainerSize(), ItemStack.EMPTY);

      for (int i = 0; i < items.size(); i++) {
         items.set(i, this.gorelickInventory.getItem(i));
      }

      CompoundTag invTag = new CompoundTag();
      ContainerHelper.saveAllItems(invTag, items);
      compound.put("GorelickInv", invTag);
      compound.putLong("GorelickGiftDay", this.lastGiftDay);
      CompoundTag homeTag = new CompoundTag();
      homeTag.putBoolean("Set", this.hasSettlementHome);
      if (this.hasSettlementHome) {
         homeTag.putInt("X", this.settlementHome.getX());
         homeTag.putInt("Y", this.settlementHome.getY());
         homeTag.putInt("Z", this.settlementHome.getZ());
         homeTag.putInt("R", this.settlementHomeRadius);
      }

      compound.put("GorelickSettlementHome", homeTag);
      compound.putLong("GorelickFleshAppleDay", this.lastFleshAppleDay);
      compound.putInt("GorelickPendingTumor", this.pendingTumorTicks);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("GorelickInv", 10)) {
         CompoundTag invTag = compound.getCompound("GorelickInv");
         NonNullList<ItemStack> items = NonNullList.withSize(this.gorelickInventory.getContainerSize(), ItemStack.EMPTY);
         ContainerHelper.loadAllItems(invTag, items);

         for (int i = 0; i < items.size(); i++) {
            this.gorelickInventory.setItem(i, (ItemStack)items.get(i));
         }
      }

      this.syncEquipmentFromInventory();
      this.onInventoryChanged();
      this.syncOffhandBonusDamageModifier();
      this.lastGiftDay = compound.contains("GorelickGiftDay") ? compound.getLong("GorelickGiftDay") : -1L;
      if (compound.contains("GorelickSettlementHome", 10)) {
         CompoundTag homeTag = compound.getCompound("GorelickSettlementHome");
         if (homeTag.getBoolean("Set")) {
            BlockPos center = new BlockPos(homeTag.getInt("X"), homeTag.getInt("Y"), homeTag.getInt("Z"));
            int radius = homeTag.getInt("R");
            this.setSettlementHome(center, radius);
         }
      }

      this.lastFleshAppleDay = compound.contains("GorelickFleshAppleDay") ? compound.getLong("GorelickFleshAppleDay") : -1L;
      this.pendingTumorTicks = compound.contains("GorelickPendingTumor") ? compound.getInt("GorelickPendingTumor") : 0;
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public void aiStep() {
      super.aiStep();
      if (!this.level().isClientSide) {
         if (this.leapCooldownTicks > 0) {
            this.leapCooldownTicks--;
         }

         if (this.mountedAttackCooldownTicks > 0) {
            this.mountedAttackCooldownTicks--;
         }

         this.tickFleshAppleTumorPop();
         if (this.isVehicle() && this.getControllingPassenger() instanceof Player rider) {
            if (GorelickTrust.getTrust(rider) < 600) {
               rider.stopRiding();
               return;
            }

            this.getNavigation().stop();
            this.setTarget(null);
            this.setAggressive(false);
            this.tickMountedCombat(rider);
         }

         this.tickSettlementBinding();
         if (this.getTarget() instanceof Player p) {
            int trust = GorelickTrust.getTrust(p);
            if (this.isProvokedAt(p)) {
               if (trust < 750) {
                  return;
               }

               this.clearProvocation();
               this.setTarget(null);
               this.setAggressive(false);
               this.getNavigation().stop();
            }

            if (trust >= 0) {
               this.setTarget(null);
               this.setAggressive(false);
               this.getNavigation().stop();
            }
         }

         if (!this.isEatingFood() && this.tickCount % 20 == 0) {
            this.maybeEquipBestMeleeWeapon();
            this.maybeEquipBestOffhandWeapon();
            this.maybeEquipBestArmorAll();
            this.syncOffhandBonusDamageModifier();
         }

         this.tickAmbientLife();
      }
   }

   private boolean isIdleStill() {
      return this.getTarget() == null
         && !this.isAggressive()
         && this.getNavigation().isDone()
         && this.getDeltaMovement().horizontalDistanceSqr() < 6.0E-4
         && this.animationprocedure.equals("empty");
   }

   private void tickAmbientLife() {
      if (!this.level().isClientSide) {
         long now = this.level().getGameTime();
         boolean idleNow = this.isIdleStill();
         if (idleNow) {
            if (!this.wasIdleForSearch) {
               this.nextSearchAnimTick = now + 100L + (long)this.random.nextInt(61);
               this.wasIdleForSearch = true;
            } else if (this.nextSearchAnimTick > 0L && now >= this.nextSearchAnimTick) {
               SearchanimProcedure.execute(this);
               this.nextSearchAnimTick = now + 100L + (long)this.random.nextInt(61);
            }
         } else {
            this.wasIdleForSearch = false;
         }

         if (this.getTarget() == null && !this.isAggressive()) {
            Set<UUID> currentlyInRange = new HashSet<>();
            double r = 6.0;
            double r2 = r * r;

            for (GorelickEntity g : this.level()
               .getEntitiesOfClass(GorelickEntity.class, this.getBoundingBox().inflate(r, 2.0, r), gx -> gx != this && gx.isAlive())) {
               if (!(this.distanceToSqr(g) > r2)) {
                  UUID id = g.getUUID();
                  currentlyInRange.add(id);
                  boolean thisIsMoving = this.getDeltaMovement().horizontalDistanceSqr() > 0.001 || !this.getNavigation().isDone();
                  if (thisIsMoving && !this.gorelicksInGreetRange.contains(id) && this.random.nextFloat() < 0.2F) {
                     GreetanimProcedure.execute(this.level(), this.getX(), this.getY(), this.getZ(), this);
                  }
               }
            }

            this.gorelicksInGreetRange.retainAll(currentlyInRange);
            this.gorelicksInGreetRange.addAll(currentlyInRange);
         } else {
            this.gorelicksInGreetRange.clear();
         }
      }
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 70.0);
      builder = builder.add(Attributes.ARMOR, 7.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 4.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.2);
   }

   private PlayState movementPredicate(AnimationState event) {
      if (!this.animationprocedure.equals("empty")) {
         return PlayState.STOP;
      } else if ((event.isMoving() || !(event.getLimbSwingAmount() > -0.15F) || !(event.getLimbSwingAmount() < 0.15F)) && !this.isAggressive()) {
         return event.setAndContinue(RawAnimation.begin().thenLoop("walk"));
      } else {
         return this.isAggressive() && event.isMoving()
            ? event.setAndContinue(RawAnimation.begin().thenLoop("run"))
            : event.setAndContinue(RawAnimation.begin().thenLoop("idle"));
      }
   }

   private PlayState attackingPredicate(AnimationState event) {
      double d1 = this.getX() - this.xOld;
      double d0 = this.getZ() - this.zOld;
      float velocity = (float)Math.sqrt(d1 * d1 + d0 * d0);
      if (this.getAttackAnim(event.getPartialTick()) > 0.0F && !this.swinging) {
         this.swinging = true;
         this.lastSwing = this.level().getGameTime();
      }

      if (this.swinging && this.lastSwing + 5L <= this.level().getGameTime()) {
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

   protected void dropEquipment() {
   }

   protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHitByPlayer) {
      super.dropCustomDeathLoot(source, looting, recentlyHitByPlayer);
      if (!this.level().isClientSide) {
         Containers.dropContents(this.level(), this.blockPosition(), this.gorelickInventory);
      }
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
      data.add(new AnimationController[]{new AnimationController(this, "attacking", 4, this::attackingPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   static {
      Method m = null;
      Field f = null;

      try {
         m = LivingEntity.class.getMethod("isJumping");
      } catch (Throwable var4) {
      }

      try {
         f = LivingEntity.class.getDeclaredField("jumping");
         f.setAccessible(true);
      } catch (Throwable var3) {
      }

      RIDER_IS_JUMPING_METHOD = m;
      RIDER_JUMPING_FIELD = f;
      GORELICK_KIND_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "gorelick"));
      DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   }

   @EventBusSubscriber(
      modid = "thedulling",
      bus = Bus.FORGE
   )
   public static class GorelickAssistTrust {
      private static boolean anyGorelickTargeting(Level level, LivingEntity victim) {
         double r = 16.0;
         return !level.getEntitiesOfClass(
               GorelickEntity.class, victim.getBoundingBox().inflate(r, 6.0, r), g -> g != null && g.isAlive() && g.getTarget() == victim
            )
            .isEmpty();
      }

      @SubscribeEvent
      public static void onHurt(LivingHurtEvent event) {
         if (!event.isCanceled()) {
            if (!(event.getAmount() <= 0.0F)) {
               LivingEntity victim = event.getEntity();
               if (victim != null) {
                  Level level = victim.level();
                  if (!level.isClientSide) {
                     if (event.getSource().getEntity() instanceof Player player) {
                        if (anyGorelickTargeting(level, victim)) {
                           GorelickTrust.addTrust(player, 10);
                        }
                     }
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void onDeath(LivingDeathEvent event) {
         LivingEntity dead = event.getEntity();
         if (dead != null) {
            Level level = dead.level();
            if (!level.isClientSide) {
               if (event.getSource().getEntity() instanceof Player player) {
                  if (anyGorelickTargeting(level, dead)) {
                     GorelickTrust.addTrust(player, 15);
                  }
               }
            }
         }
      }
   }

   @EventBusSubscriber(
      modid = "thedulling",
      bus = Bus.FORGE
   )
   public static class GorelickWitnessKillPenalty {
      @SubscribeEvent
      public static void onLivingDeath(LivingDeathEvent event) {
         LivingEntity dead = event.getEntity();
         if (dead != null) {
            if (!dead.level().isClientSide) {
               if (dead.getType().is(GorelickEntity.GORELICK_KIND_TAG)) {
                  if (event.getSource().getEntity() instanceof Player player) {
                     List<GorelickEntity> witnesses = dead.level()
                        .getEntitiesOfClass(GorelickEntity.class, dead.getBoundingBox().inflate(16.0, 4.0, 16.0), g -> g != null && g.isAlive());
                     if (!witnesses.isEmpty()) {
                        GorelickEntity.forceTrust(player, -250);
                     }
                  }
               }
            }
         }
      }
   }

   private static class TrustAwarePlayerTargetGoal extends NearestAttackableTargetGoal<Player> {
      private final GorelickEntity mob;

      public TrustAwarePlayerTargetGoal(GorelickEntity mob) {
         super(mob, Player.class, 10, true, false, e -> {
            if (e instanceof Player p && p.isAlive() && !p.isSpectator() && GorelickTrust.getTrust(p) < 0) {
               return true;
            }

            return false;
         });
         this.mob = mob;
      }

      public boolean canContinueToUse() {
         if (this.mob.getTarget() instanceof Player p) {
            if (this.mob.isProvokedAt(p)) {
               return true;
            }

            if (GorelickTrust.getTrust(p) >= 0) {
               this.mob.setTarget(null);
               this.mob.setAggressive(false);
               this.mob.getNavigation().stop();
               return false;
            }
         }

         return super.canContinueToUse();
      }
   }
}
