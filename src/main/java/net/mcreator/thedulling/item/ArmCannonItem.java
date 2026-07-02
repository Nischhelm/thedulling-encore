package net.mcreator.thedulling.item;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.mcreator.thedulling.entity.PlasmaSphereEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.item.renderer.ArmCannonItemRenderer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class ArmCannonItem extends Item implements GeoItem {
   private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
   private static final RawAnimation SPIN_ANIM = RawAnimation.begin().thenLoop("spin");
   private static final String TAG_SPINNING = "ArmCannonSpinning";
   private static final String TAG_SHOT_COOLDOWN = "ArmCannonShotCooldown";
   private static final String TAG_OVERHEAT_TICKS = "ArmCannonOverheatTicks";
   private static final String TAG_CONSECUTIVE_SHOTS = "ArmCannonConsecutiveShots";
   private static final String TAG_LAST_OVERHEAT_DURATION = "ArmCannonLastOverheatDuration";
   private static final String TAG_HEAT_GLOW = "ArmCannonHeatGlow";
   private static final ResourceLocation COOLING_ENCHANT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "cooling");
   private static final ResourceLocation BLAZING_ENCHANT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "blazing");
   private static final ResourceLocation MARKSMAN_ENCHANT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "marksman");
   private static final ResourceLocation OVERCLOCK_ENCHANT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "overclock");
   private static final ResourceLocation CURSED_BARREL_ENCHANT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "cursed_barrel");
   private static final String TAG_TOTAL_SHOTS_FIRED = "ArmCannonTotalShotsFired";
   private static final ResourceLocation BLASTING_ENCHANT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "blasting");
   private static final String TAG_HEAT_DECAY_PROGRESS = "ArmCannonHeatDecayProgress";
   private static final ResourceLocation EVERLASTING_ENCHANT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "everlasting");
   private static final ResourceLocation CONVALESCENCE_ENCHANT_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "convalescence");
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "idle";

   public ArmCannonItem() {
      super(new Properties().durability(1400).fireResistant().rarity(Rarity.UNCOMMON));
   }

   public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
      return false;
   }

   public void initializeClient(Consumer<IClientItemExtensions> consumer) {
      super.initializeClient(consumer);
      consumer.accept(new IClientItemExtensions() {
         private final BlockEntityWithoutLevelRenderer renderer = new ArmCannonItemRenderer();

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            return this.renderer;
         }
      });
   }

   private PlayState animationPredicate(AnimationState<ArmCannonItem> event) {
      ItemStack stack = (ItemStack)event.getData(DataTickets.ITEMSTACK);
      boolean spinningFromStack = stack != null && stack.hasTag() && stack.getTag().getBoolean("ArmCannonSpinning");
      boolean spinningFromProcedure = "spin".equals(this.animationprocedure);
      event.getController().setAnimation(!spinningFromStack && !spinningFromProcedure ? IDLE_ANIM : SPIN_ANIM);
      return PlayState.CONTINUE;
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "mainController", 0, this::animationPredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public int getEnchantmentValue() {
      return 5;
   }

   public boolean isEnchantable(ItemStack stack) {
      return true;
   }

   public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
      return this.isAllowedEnchantment(stack, enchantment);
   }

   public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
      Map<Enchantment, Integer> enchants = EnchantmentHelper.getEnchantments(book);
      if (enchants.isEmpty()) {
         return false;
      } else {
         for (Enchantment enchantment : enchants.keySet()) {
            if (!this.isAllowedEnchantment(stack, enchantment)) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean isAllowedEnchantment(ItemStack stack, Enchantment enchantment) {
      return enchantment == Enchantments.UNBREAKING || enchantment == Enchantments.MENDING || this.isArmCannonCustomEnchantment(stack, enchantment);
   }

   public int getUseDuration(ItemStack itemstack) {
      return 72000;
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.NONE;
   }

   public float getDestroySpeed(ItemStack itemstack, BlockState blockstate) {
      return 0.0F;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      player.startUsingItem(hand);
      stack.getOrCreateTag().putBoolean("ArmCannonSpinning", true);
      this.animationprocedure = "spin";
      return InteractionResultHolder.consume(stack);
   }

   public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
      super.onUseTick(level, living, stack, remainingUseDuration);
      CompoundTag tag = stack.getOrCreateTag();
      tag.putBoolean("ArmCannonSpinning", true);
      this.animationprocedure = "spin";
      if (level.isClientSide) {
         this.updateHeatGlowVisual(stack, living);
      } else if (this.getOverheatTicks(stack) > 0) {
         this.updateHeatGlowVisual(stack, living);
      } else if (this.getShotCooldown(stack) > 0) {
         this.updateHeatGlowVisual(stack, living);
      } else if (!this.canFire(stack)) {
         this.setShotCooldown(stack, this.getShotIntervalTicks(stack, living));
         this.updateHeatGlowVisual(stack, living);
         this.playEmptyClick(level, living);
      } else {
         this.firePlasmaSphere(level, living, stack);
         this.tryDamageForShot(stack, living);
         int totalShotsFired = this.incrementTotalShotsFired(stack);
         if (this.shouldFireBlastingShot(stack, living, totalShotsFired)) {
            this.fireBlastingFireball(level, living, stack);
         }

         int consecutive = this.getConsecutiveShots(stack) + 1;
         this.setConsecutiveShots(stack, consecutive);
         this.updateHeatGlowVisual(stack, living);
         if (consecutive >= this.getOverheatShotThreshold(stack, living)) {
            this.triggerOverheat(level, living, stack);
         } else {
            this.setShotCooldown(stack, this.getShotIntervalTicks(stack, living));
         }
      }
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
      super.releaseUsing(stack, level, living, timeLeft);
      this.stopFiring(stack);
   }

   public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
      super.inventoryTick(stack, level, entity, slot, selected);
      CompoundTag tag = stack.getOrCreateTag();
      LivingEntity living = entity instanceof LivingEntity le ? le : null;
      boolean spinning = false;
      if (living != null) {
         spinning = living.isUsingItem() && living.getUseItem() == stack;
         tag.putBoolean("ArmCannonSpinning", spinning);
         this.animationprocedure = spinning ? "spin" : "idle";
      }

      if (!level.isClientSide) {
         if (this.getShotCooldown(stack) > 0) {
            this.setShotCooldown(stack, this.getShotCooldown(stack) - 1);
         }

         if (this.getOverheatTicks(stack) > 0) {
            this.setOverheatTicks(stack, this.getOverheatTicks(stack) - 1);
            this.setHeatDecayProgress(stack, 0);
            if (living != null && this.isHeldBy(living, stack)) {
               this.spawnOverheatSmoke((ServerLevel)level, living, stack);
            }
         } else if (!spinning && living != null && this.getConsecutiveShots(stack) > 0) {
            int progress = this.getHeatDecayProgress(stack) + 1;
            int interval = this.getHeatDecayIntervalTicks(stack, living);
            if (progress >= interval) {
               this.setConsecutiveShots(stack, Math.max(0, this.getConsecutiveShots(stack) - this.getHeatDecayAmountPerStep(stack, living)));
               progress = 0;
            }

            this.setHeatDecayProgress(stack, progress);
            if (this.getConsecutiveShots(stack) <= 0) {
               this.setHeatDecayProgress(stack, 0);
            }
         } else if (this.getConsecutiveShots(stack) <= 0) {
            this.setHeatDecayProgress(stack, 0);
         }
      }

      if (living != null) {
         this.updateHeatGlowVisual(stack, living);
      } else if (this.getOverheatTicks(stack) <= 0) {
         this.setHeatGlow(stack, 0.0F);
      }
   }

   private void stopFiring(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      tag.putBoolean("ArmCannonSpinning", false);
      this.animationprocedure = "idle";
   }

   private boolean isHeldBy(LivingEntity living, ItemStack stack) {
      return living.getMainHandItem() == stack || living.getOffhandItem() == stack;
   }

   private boolean canFire(ItemStack stack) {
      return this.getRemainingDurability(stack) > this.getMinimumRemainingDurabilityToFire(stack);
   }

   private int getRemainingDurability(ItemStack stack) {
      return stack.getMaxDamage() - stack.getDamageValue();
   }

   protected int getShotIntervalTicks(ItemStack stack, LivingEntity user) {
      return 2;
   }

   protected int getOverheatShotThreshold(ItemStack stack, LivingEntity user) {
      return 80;
   }

   protected int getBaseOverheatDurationTicks(ItemStack stack, LivingEntity user) {
      return 120;
   }

   protected int getPlayerIgniteSecondsOnOverheat(ItemStack stack, LivingEntity user) {
      return 4;
   }

   protected int getMinimumRemainingDurabilityToFire(ItemStack stack) {
      return 10;
   }

   protected float getProjectileForwardOffset(ItemStack stack, LivingEntity user) {
      return 0.9F;
   }

   protected float getProjectileSideOffset(ItemStack stack, LivingEntity user) {
      return 0.42F;
   }

   protected float getProjectileVerticalOffset(ItemStack stack, LivingEntity user) {
      return -0.3F;
   }

   protected float getOverheatSmokeBackOffset(ItemStack stack, LivingEntity user) {
      return 0.1F;
   }

   protected float getOverheatSmokeSpread(ItemStack stack, LivingEntity user) {
      return 0.04F;
   }

   protected double getOverheatSmokeSpeed(ItemStack stack, LivingEntity user) {
      return 0.005;
   }

   protected float getEmptyClickPitch(ItemStack stack, LivingEntity user) {
      return 1.5F;
   }

   protected float getLaserVolume(ItemStack stack, LivingEntity user) {
      return 0.9F;
   }

   protected float getLaserPitch(ItemStack stack, LivingEntity user) {
      return 1.0F;
   }

   protected float getExtinguishVolume(ItemStack stack, LivingEntity user) {
      return 1.0F;
   }

   protected float getExtinguishPitch(ItemStack stack, LivingEntity user) {
      return 1.0F;
   }

   protected int getUnbreakingLevel(ItemStack stack) {
      return EnchantmentHelper.getItemEnchantmentLevel(Enchantments.UNBREAKING, stack);
   }

   private int getRegisteredEnchantmentLevel(ItemStack stack, ResourceLocation enchantmentId) {
      Enchantment enchantment = (Enchantment)ForgeRegistries.ENCHANTMENTS.getValue(enchantmentId);
      return enchantment != null ? EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack) : 0;
   }

   protected boolean isArmCannonCustomEnchantment(ItemStack stack, Enchantment enchantment) {
      ResourceLocation id = ForgeRegistries.ENCHANTMENTS.getKey(enchantment);
      if (id != null && "thedulling".equals(id.getNamespace())) {
         String path = id.getPath();
         return "cooling".equals(path)
            || "blazing".equals(path)
            || "marksman".equals(path)
            || "overclock".equals(path)
            || "cursed_barrel".equals(path)
            || "everlasting".equals(path)
            || "convalescence".equals(path)
            || "blasting".equals(path);
      } else {
         return false;
      }
   }

   protected int getCoolingLevel(ItemStack stack) {
      return this.getRegisteredEnchantmentLevel(stack, COOLING_ENCHANT_ID);
   }

   protected int getBlastingLevel(ItemStack stack) {
      return this.getRegisteredEnchantmentLevel(stack, BLASTING_ENCHANT_ID);
   }

   protected int getBlazingLevel(ItemStack stack) {
      return this.getRegisteredEnchantmentLevel(stack, BLAZING_ENCHANT_ID);
   }

   protected int getMarksmanLevel(ItemStack stack) {
      return this.getRegisteredEnchantmentLevel(stack, MARKSMAN_ENCHANT_ID);
   }

   protected int getOverclockLevel(ItemStack stack) {
      return this.getRegisteredEnchantmentLevel(stack, OVERCLOCK_ENCHANT_ID);
   }

   protected int getCursedBarrelLevel(ItemStack stack) {
      return this.getRegisteredEnchantmentLevel(stack, CURSED_BARREL_ENCHANT_ID);
   }

   protected int getCoolingReductionTicks(ItemStack stack, LivingEntity user) {
      return this.getCoolingLevel(stack) * 12;
   }

   protected int getBlazingAddedOverheatTicks(ItemStack stack, LivingEntity user) {
      return this.getBlazingLevel(stack) * 8;
   }

   protected int getAdditionalOverheatDurationTicks(ItemStack stack, LivingEntity user) {
      return 0;
   }

   protected float getBaseProjectileVelocityMultiplier(ItemStack stack, LivingEntity user) {
      return 1.0F;
   }

   protected float getProjectileVelocityMultiplier(ItemStack stack, LivingEntity user) {
      return Math.max(0.05F, this.getBaseProjectileVelocityMultiplier(stack, user) + this.getAdditionalProjectileVelocityMultiplier(stack, user));
   }

   protected float getBaseProjectileInaccuracy(ItemStack stack, LivingEntity user) {
      return 0.1F;
   }

   protected float getAdditionalProjectileVelocityMultiplier(ItemStack stack, LivingEntity user) {
      return 0.04F * (float)this.getMarksmanLevel(stack);
   }

   protected float getMarksmanInaccuracyReduction(ItemStack stack, LivingEntity user) {
      return 0.05F * (float)this.getMarksmanLevel(stack);
   }

   protected float getOverclockInaccuracyPenalty(ItemStack stack, LivingEntity user) {
      return 0.05F * (float)this.getOverclockLevel(stack);
   }

   protected float getOverclockBonusMaxDamage(ItemStack stack, LivingEntity user) {
      return 1.0F * (float)this.getOverclockLevel(stack);
   }

   protected float getAdditionalProjectileInaccuracy(ItemStack stack, LivingEntity user) {
      return this.getOverclockInaccuracyPenalty(stack, user) - this.getMarksmanInaccuracyReduction(stack, user);
   }

   protected float getProjectileInaccuracy(ItemStack stack, LivingEntity user) {
      return Math.max(0.0F, this.getBaseProjectileInaccuracy(stack, user) + this.getAdditionalProjectileInaccuracy(stack, user));
   }

   private int getTotalShotsFired(ItemStack stack) {
      return stack.getOrCreateTag().getInt("ArmCannonTotalShotsFired");
   }

   private void setTotalShotsFired(ItemStack stack, int shots) {
      stack.getOrCreateTag().putInt("ArmCannonTotalShotsFired", Math.max(0, shots));
   }

   private int incrementTotalShotsFired(ItemStack stack) {
      int shots = this.getTotalShotsFired(stack) + 1;
      this.setTotalShotsFired(stack, shots);
      return shots;
   }

   protected int getBlastingShotInterval(ItemStack stack, LivingEntity user) {
      return 10;
   }

   protected int getBlastingExplosionPower(ItemStack stack, LivingEntity user) {
      return 1;
   }

   private boolean shouldFireBlastingShot(ItemStack stack, LivingEntity user, int totalShotsFired) {
      return this.getBlastingLevel(stack) > 0 && totalShotsFired % Math.max(1, this.getBlastingShotInterval(stack, user)) == 0;
   }

   protected void configurePlasmaSphere(PlasmaSphereEntity sphere, ItemStack stack, LivingEntity user) {
      boolean blazing = this.getBlazingLevel(stack) > 0;
      boolean cursed = this.getCursedBarrelLevel(stack) > 0;
      sphere.setArmCannonConfig(blazing, cursed, this.getOverclockBonusMaxDamage(stack, user), this.getProjectileVelocityMultiplier(stack, user));
   }

   protected boolean shouldConsumeDurabilityThisShot(ItemStack stack, LivingEntity user) {
      if (user instanceof Player player && player.getAbilities().instabuild) {
         return false;
      }

      int unbreaking = this.getUnbreakingLevel(stack);
      return unbreaking <= 0 ? true : user.getRandom().nextInt(unbreaking + 1) == 0;
   }

   private void tryDamageForShot(ItemStack stack, LivingEntity user) {
      if (this.shouldConsumeDurabilityThisShot(stack, user)) {
         if (this.canFire(stack)) {
            stack.setDamageValue(Math.min(stack.getDamageValue() + 1, stack.getMaxDamage() - this.getMinimumRemainingDurabilityToFire(stack)));
         }
      }
   }

   private void triggerOverheat(Level level, LivingEntity user, ItemStack stack) {
      int duration = this.getModifiedOverheatDurationTicks(stack, user);
      this.setConsecutiveShots(stack, 0);
      this.setShotCooldown(stack, 0);
      this.setHeatDecayProgress(stack, 0);
      this.setLastOverheatDuration(stack, duration);
      this.setOverheatTicks(stack, duration);
      this.setHeatGlow(stack, 1.0F);
      level.playSound(
         null,
         user.blockPosition(),
         SoundEvents.FIRE_EXTINGUISH,
         SoundSource.PLAYERS,
         this.getExtinguishVolume(stack, user),
         this.getExtinguishPitch(stack, user)
      );
      user.setSecondsOnFire(this.getPlayerIgniteSecondsOnOverheat(stack, user));
   }

   protected int getModifiedOverheatDurationTicks(ItemStack stack, LivingEntity user) {
      int ticks = this.getBaseOverheatDurationTicks(stack, user);
      ticks -= this.getCoolingReductionTicks(stack, user);
      ticks += this.getBlazingAddedOverheatTicks(stack, user);
      ticks += this.getAdditionalOverheatDurationTicks(stack, user);
      return Math.max(1, ticks);
   }

   private void playEmptyClick(Level level, LivingEntity user) {
      level.playSound(null, user.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.8F, this.getEmptyClickPitch(user.getUseItem(), user));
   }

   private void firePlasmaSphere(Level level, LivingEntity user, ItemStack stack) {
      Vec3 forward = user.getViewVector(1.0F).normalize();
      Vec3 right = new Vec3(0.0, 1.0, 0.0).cross(forward);
      if (right.lengthSqr() < 1.0E-6) {
         right = new Vec3(1.0, 0.0, 0.0);
      } else {
         right = right.normalize();
      }

      boolean offhand = user.getUsedItemHand() == InteractionHand.OFF_HAND;
      double sideSign = offhand ? 1.0 : -1.0;
      Vec3 eyePos = user.getEyePosition(1.0F);
      Vec3 muzzle = eyePos.add(forward.scale((double)this.getProjectileForwardOffset(stack, user)))
         .add(right.scale((double)this.getProjectileSideOffset(stack, user) * sideSign))
         .add(0.0, (double)this.getProjectileVerticalOffset(stack, user), 0.0);
      Vec3 shotDirection = this.applyProjectileInaccuracy(forward, this.getProjectileInaccuracy(stack, user), user)
         .scale((double)this.getProjectileVelocityMultiplier(stack, user));
      PlasmaSphereEntity sphere = new PlasmaSphereEntity((EntityType<? extends PlasmaSphereEntity>)ThedullingModEntities.PLASMA_SPHERE.get(), level);
      sphere.setOwner(user);
      sphere.setPos(muzzle.x, muzzle.y, muzzle.z);
      sphere.shoot(shotDirection);
      this.configurePlasmaSphere(sphere, stack, user);
      level.addFreshEntity(sphere);
      SoundEvent laser = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "laserpew"));
      if (laser != null) {
         level.playSound(null, muzzle.x, muzzle.y, muzzle.z, laser, SoundSource.PLAYERS, this.getLaserVolume(stack, user), this.getLaserPitch(stack, user));
      }
   }

   private void fireBlastingFireball(Level level, LivingEntity user, ItemStack stack) {
      Vec3 forward = user.getViewVector(1.0F).normalize();
      Vec3 right = new Vec3(0.0, 1.0, 0.0).cross(forward);
      if (right.lengthSqr() < 1.0E-6) {
         right = new Vec3(1.0, 0.0, 0.0);
      } else {
         right = right.normalize();
      }

      boolean offhand = user.getUsedItemHand() == InteractionHand.OFF_HAND;
      double sideSign = offhand ? 1.0 : -1.0;
      Vec3 eyePos = user.getEyePosition(1.0F);
      Vec3 muzzle = eyePos.add(forward.scale((double)this.getProjectileForwardOffset(stack, user)))
         .add(right.scale((double)this.getProjectileSideOffset(stack, user) * sideSign))
         .add(0.0, (double)this.getProjectileVerticalOffset(stack, user), 0.0);
      Vec3 shotDirection = this.applyProjectileInaccuracy(forward, this.getProjectileInaccuracy(stack, user), user);
      LargeFireball fireball = new LargeFireball(level, user, shotDirection.x, shotDirection.y, shotDirection.z, this.getBlastingExplosionPower(stack, user));
      fireball.setPos(muzzle.x, muzzle.y, muzzle.z);
      level.addFreshEntity(fireball);
   }

   private Vec3 applyProjectileInaccuracy(Vec3 direction, float inaccuracy, LivingEntity user) {
      if (inaccuracy <= 0.0F) {
         return direction.normalize();
      } else {
         Vec3 perturbed = direction.add(
            user.getRandom().nextGaussian() * (double)inaccuracy,
            user.getRandom().nextGaussian() * (double)inaccuracy,
            user.getRandom().nextGaussian() * (double)inaccuracy
         );
         return perturbed.lengthSqr() < 1.0E-6 ? direction.normalize() : perturbed.normalize();
      }
   }

   private void spawnOverheatSmoke(ServerLevel level, LivingEntity user, ItemStack stack) {
      Vec3 forward = user.getViewVector(1.0F).normalize();
      Vec3 right = new Vec3(0.0, 1.0, 0.0).cross(forward);
      if (right.lengthSqr() < 1.0E-6) {
         right = new Vec3(1.0, 0.0, 0.0);
      } else {
         right = right.normalize();
      }

      boolean offhand = user.getOffhandItem() == stack && user.getMainHandItem() != stack;
      double sideSign = offhand ? 1.0 : -1.0;
      Vec3 eyePos = user.getEyePosition(1.0F);
      Vec3 muzzle = eyePos.add(forward.scale((double)this.getProjectileForwardOffset(stack, user)))
         .add(right.scale((double)this.getProjectileSideOffset(stack, user) * sideSign))
         .add(0.0, (double)this.getProjectileVerticalOffset(stack, user), 0.0);
      Vec3 smokePos = muzzle.subtract(forward.scale((double)this.getOverheatSmokeBackOffset(stack, user)));
      level.sendParticles(
         ParticleTypes.SMOKE,
         smokePos.x,
         smokePos.y,
         smokePos.z,
         1,
         (double)this.getOverheatSmokeSpread(stack, user),
         (double)this.getOverheatSmokeSpread(stack, user),
         (double)this.getOverheatSmokeSpread(stack, user),
         this.getOverheatSmokeSpeed(stack, user)
      );
   }

   private int getShotCooldown(ItemStack stack) {
      return stack.getOrCreateTag().getInt("ArmCannonShotCooldown");
   }

   private void setShotCooldown(ItemStack stack, int ticks) {
      stack.getOrCreateTag().putInt("ArmCannonShotCooldown", Math.max(0, ticks));
   }

   private int getOverheatTicks(ItemStack stack) {
      return stack.getOrCreateTag().getInt("ArmCannonOverheatTicks");
   }

   private void setOverheatTicks(ItemStack stack, int ticks) {
      stack.getOrCreateTag().putInt("ArmCannonOverheatTicks", Math.max(0, ticks));
   }

   private int getConsecutiveShots(ItemStack stack) {
      return stack.getOrCreateTag().getInt("ArmCannonConsecutiveShots");
   }

   private void setConsecutiveShots(ItemStack stack, int shots) {
      stack.getOrCreateTag().putInt("ArmCannonConsecutiveShots", Math.max(0, shots));
   }

   protected int getHeatDecayIntervalTicks(ItemStack stack, LivingEntity user) {
      return 3;
   }

   protected int getHeatDecayAmountPerStep(ItemStack stack, LivingEntity user) {
      return 1;
   }

   private int getHeatDecayProgress(ItemStack stack) {
      return stack.getOrCreateTag().getInt("ArmCannonHeatDecayProgress");
   }

   private void setHeatDecayProgress(ItemStack stack, int ticks) {
      stack.getOrCreateTag().putInt("ArmCannonHeatDecayProgress", Math.max(0, ticks));
   }

   public static float getHeatGlowIntensity(ItemStack stack) {
      return clamp01(stack.getOrCreateTag().getFloat("ArmCannonHeatGlow"));
   }

   protected float getPreOverheatGlowStartFraction(ItemStack stack, LivingEntity user) {
      return 0.65F;
   }

   private void updateHeatGlowVisual(ItemStack stack, LivingEntity user) {
      if (user == null) {
         if (this.getOverheatTicks(stack) <= 0) {
            this.setHeatGlow(stack, 0.0F);
         }
      } else {
         int overheatTicks = this.getOverheatTicks(stack);
         if (overheatTicks > 0) {
            int maxDuration = Math.max(1, this.getLastOverheatDuration(stack));
            this.setHeatGlow(stack, clamp01((float)overheatTicks / (float)maxDuration));
         } else {
            int threshold = Math.max(1, this.getOverheatShotThreshold(stack, user));
            int consecutive = this.getConsecutiveShots(stack);
            int glowStart = Math.max(0, Math.min(threshold - 1, Math.round((float)threshold * this.getPreOverheatGlowStartFraction(stack, user))));
            if (consecutive <= glowStart) {
               this.setHeatGlow(stack, 0.0F);
            } else {
               float alpha = (float)(consecutive - glowStart) / (float)Math.max(1, threshold - glowStart);
               this.setHeatGlow(stack, clamp01(alpha));
            }
         }
      }
   }

   private int getLastOverheatDuration(ItemStack stack) {
      return stack.getOrCreateTag().getInt("ArmCannonLastOverheatDuration");
   }

   private void setLastOverheatDuration(ItemStack stack, int ticks) {
      stack.getOrCreateTag().putInt("ArmCannonLastOverheatDuration", Math.max(1, ticks));
   }

   private void setHeatGlow(ItemStack stack, float value) {
      stack.getOrCreateTag().putFloat("ArmCannonHeatGlow", clamp01(value));
   }

   private static float clamp01(float value) {
      if (value < 0.0F) {
         return 0.0F;
      } else {
         return value > 1.0F ? 1.0F : value;
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.literal("Hold RMB to fire a continuous stream of plasma."));
      list.add(Component.literal("Overheats after sustained fire."));
      list.add(Component.literal("Locks at 10 remaining durability instead of breaking."));
   }
}
