package net.mcreator.thedulling.entity;

import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.item.DullchestKeyItem;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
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

public class DullchestEntity extends PathfinderMob implements GeoEntity, MenuProvider, Container {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DullchestEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DullchestEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DullchestEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Optional<UUID>> LINKED_DEPOSIT_PYLON = SynchedEntityData.defineId(
      DullchestEntity.class, EntityDataSerializers.OPTIONAL_UUID
   );
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   @Nullable
   private ResourceLocation lootTable = null;
   private long lootTableSeed = 0L;
   private static final int INV_SIZE = 54;
   private NonNullList<ItemStack> items = NonNullList.withSize(54, ItemStack.EMPTY);
   private static final Component CHEST_TITLE = Component.literal("Dullchest");
   private boolean locked = false;
   private int openCount = 0;
   String prevAnim = "empty";

   public DullchestEntity(SpawnEntity packet, Level world) {
      this((EntityType<DullchestEntity>)ThedullingModEntities.DULLCHEST.get(), world);
   }

   public DullchestEntity(EntityType<DullchestEntity> type, Level world) {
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
      this.entityData.define(TEXTURE, "dullchest1");
      this.entityData.define(LINKED_DEPOSIT_PYLON, Optional.empty());
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public Optional<UUID> getLinkedDepositPylonUUID() {
      return (Optional<UUID>)this.entityData.get(LINKED_DEPOSIT_PYLON);
   }

   public void setLinkedDepositPylonUUID(@Nullable UUID uuid) {
      this.entityData.set(LINKED_DEPOSIT_PYLON, Optional.ofNullable(uuid));
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.EXPLOSION)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void startOpen(Player player) {
      if (!this.level().isClientSide) {
         if (this.openCount++ == 0) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 1.0F, 1.0F);
         }
      }
   }

   public void stopOpen(Player player) {
      if (!this.level().isClientSide) {
         if (this.openCount > 0 && --this.openCount == 0) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 1.0F, 1.0F);
         }
      }
   }

   private boolean playerHasAnyKey(Player player) {
      Inventory inv = player.getInventory();

      for (int i = 0; i < inv.getContainerSize(); i++) {
         ItemStack s = inv.getItem(i);
         if (!s.isEmpty() && s.getItem() instanceof DullchestKeyItem) {
            return true;
         }
      }

      return false;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      ContainerHelper.saveAllItems(compound, this.items);
      compound.putBoolean("DullLocked", this.locked);
      if (this.lootTable != null) {
         compound.putString("LootTable", this.lootTable.toString());
         compound.putLong("LootTableSeed", this.lootTableSeed);
      }

      this.getLinkedDepositPylonUUID().ifPresent(uuid -> compound.putUUID("LinkedDepositPylon", uuid));
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      this.items = NonNullList.withSize(54, ItemStack.EMPTY);
      ContainerHelper.loadAllItems(compound, this.items);
      this.locked = compound.getBoolean("DullLocked");
      if (compound.hasUUID("LinkedDepositPylon")) {
         this.setLinkedDepositPylonUUID(compound.getUUID("LinkedDepositPylon"));
      } else {
         this.setLinkedDepositPylonUUID(null);
      }

      if (compound.contains("LootTable")) {
         this.lootTable = ResourceLocation.fromNamespaceAndPath(compound.getString("LootTable"));
         this.lootTableSeed = compound.getLong("LootTableSeed");
      }
   }

   private void unpackLoot(@Nullable Player player) {
      if (this.lootTable != null) {
         if (this.level() instanceof ServerLevel sl) {
            LootTable var8 = sl.getServer().getLootData().getLootTable(this.lootTable);
            Builder b = new Builder(sl).withParameter(LootContextParams.ORIGIN, this.position()).withOptionalParameter(LootContextParams.THIS_ENTITY, this);
            if (player != null) {
               b.withLuck(player.getLuck());
            }

            LootParams params = b.create(LootContextParamSets.CHEST);
            long seed = this.lootTableSeed != 0L ? this.lootTableSeed : RandomSource.create().nextLong();
            this.lootTable = null;
            this.lootTableSeed = 0L;
            var8.fill(this, params, seed);
         }
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      ItemStack held = player.getItemInHand(hand);
      if (this.level().isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (player.isShiftKeyDown() && held.getItem() instanceof DullchestKeyItem) {
         this.locked = !this.locked;
         player.displayClientMessage(Component.literal(this.locked ? "Locked." : "Unlocked."), true);
         return InteractionResult.CONSUME;
      } else if (this.locked && !this.playerHasAnyKey(player)) {
         player.displayClientMessage(Component.literal("Locked."), true);
         return InteractionResult.CONSUME;
      } else {
         this.unpackLoot(player);
         player.openMenu(this);
         return InteractionResult.CONSUME;
      }
   }

   public Component getDisplayName() {
      return CHEST_TITLE;
   }

   public AbstractContainerMenu createMenu(int id, Inventory playerInv, Player player) {
      return ChestMenu.sixRows(id, playerInv, this);
   }

   public int getContainerSize() {
      return 54;
   }

   public boolean isEmpty() {
      for (int i = 0; i < 54; i++) {
         if (!((ItemStack)this.items.get(i)).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   public ItemStack getItem(int index) {
      return index >= 0 && index < 54 ? (ItemStack)this.items.get(index) : ItemStack.EMPTY;
   }

   public ItemStack removeItem(int index, int count) {
      ItemStack result = ContainerHelper.removeItem(this.items, index, count);
      if (!result.isEmpty()) {
         this.setChanged();
      }

      return result;
   }

   public ItemStack removeItemNoUpdate(int index) {
      return ContainerHelper.takeItem(this.items, index);
   }

   public void setItem(int index, ItemStack stack) {
      if (index >= 0 && index < 54) {
         this.items.set(index, stack);
         if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
         }

         this.setChanged();
      }
   }

   public void setChanged() {
   }

   public boolean stillValid(Player player) {
      return !this.isRemoved() && player.distanceToSqr(this) <= 64.0;
   }

   public void clearContent() {
      this.items.clear();
      this.items = NonNullList.withSize(54, ItemStack.EMPTY);
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public void aiStep() {
      super.aiStep();
      this.updateSwingTime();
   }

   public static void init() {
   }

   public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
      net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 40.0);
      builder = builder.add(Attributes.ARMOR, 10.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 0.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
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

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         if (!this.level().isClientSide) {
            Containers.dropContents(this.level(), this, this);
         }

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
}
