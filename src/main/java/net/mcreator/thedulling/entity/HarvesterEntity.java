package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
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

public class HarvesterEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(HarvesterEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(HarvesterEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(HarvesterEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private static final int HARVEST_RADIUS = 32;
   private static final int DEPOSIT_RADIUS = 16;
   private static final int SCAN_STEP = 2;
   private static final int BLOCKS_PER_TICK = 30;
   private static final int SCAN_INTERVAL = 10;
   private static final double TAX_FRACTION = 0.15;
   private int scanCursorX = -32;
   private int scanCursorZ = -32;
   private int tickCooldown = 0;
   private boolean storageBlocked = false;
   private String prevAnim = "empty";

   public HarvesterEntity(SpawnEntity packet, Level world) {
      this((EntityType<HarvesterEntity>)ThedullingModEntities.HARVESTER.get(), world);
   }

   public HarvesterEntity(EntityType<HarvesterEntity> type, Level world) {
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
      this.entityData.define(TEXTURE, "harvesterfinal");
   }

   public void setTexture(String texture) {
      this.entityData.set(TEXTURE, texture);
   }

   public String getTexture() {
      return (String)this.entityData.get(TEXTURE);
   }

   public boolean canCollideWith(Entity entity) {
      return true;
   }

   public boolean canBeCollidedWith() {
      return true;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   protected void registerGoals() {
      super.registerGoals();
      this.goalSelector.addGoal(1, new RandomLookAroundGoal(this));
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "savant"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.WITHER)) {
         return false;
      } else {
         return source.is(DamageTypes.WITHER_SKULL) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
      tag.putInt("ScanX", this.scanCursorX);
      tag.putInt("ScanZ", this.scanCursorZ);
      tag.putBoolean("StorageBlocked", this.storageBlocked);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }

      this.scanCursorX = tag.getInt("ScanX");
      this.scanCursorZ = tag.getInt("ScanZ");
      this.storageBlocked = tag.getBoolean("StorageBlocked");
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel server) {
            if (this.tickCooldown-- <= 0) {
               this.tickCooldown = 10;
               if (this.storageBlocked) {
                  if (!this.hasAnyAcceptingStorage(server)) {
                     return;
                  }

                  this.storageBlocked = false;
               }

               int processed = 0;
               BlockPos center = this.blockPosition();

               while (processed < 30) {
                  BlockPos p = new BlockPos(center.getX() + this.scanCursorX, center.getY(), center.getZ() + this.scanCursorZ);
                  boolean did = false;

                  for (int dy = -2; dy <= 2 && !did; dy++) {
                     BlockPos here = p.offset(0, dy, 0);
                     did = this.tryHarvestAt(server, here);
                  }

                  if (did) {
                     processed++;
                  }

                  this.advanceCursor();
                  if (Math.abs(this.scanCursorX) > 32 || Math.abs(this.scanCursorZ) > 32) {
                     this.scanCursorX = -32;
                     this.scanCursorZ = -32;
                     break;
                  }
               }
            }
         }
      }
   }

   private void advanceCursor() {
      this.scanCursorX += 2;
      if (this.scanCursorX > 32) {
         this.scanCursorX = -32;
         this.scanCursorZ += 2;
      }
   }

   private boolean tryHarvestAt(ServerLevel s, BlockPos pos) {
      BlockState st = s.getBlockState(pos);
      Block b = st.getBlock();
      if (b instanceof CropBlock crop) {
         int age = crop.getAge(st);
         if (age >= crop.getMaxAge()) {
            List<ItemStack> drops = this.getDropsFor(s, pos, st);
            s.setBlock(pos, crop.getStateForAge(0), 3);
            return this.handleDropsTaxAndDeposit(s, drops);
         } else {
            return false;
         }
      } else if (b instanceof NetherWartBlock) {
         int age = (Integer)st.getValue(NetherWartBlock.AGE);
         if (age >= 3) {
            List<ItemStack> drops = this.getDropsFor(s, pos, st);
            s.setBlock(pos, (BlockState)st.setValue(NetherWartBlock.AGE, 0), 3);
            return this.handleDropsTaxAndDeposit(s, drops);
         } else {
            return false;
         }
      } else if (b instanceof SugarCaneBlock) {
         int cut = this.cutColumnAboveBase(s, pos, SugarCaneBlock.class);
         if (cut > 0) {
            List<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Blocks.SUGAR_CANE.asItem(), cut));
            return this.handleDropsTaxAndDeposit(s, drops);
         } else {
            return false;
         }
      } else if (b instanceof CactusBlock) {
         int cut = this.cutColumnAboveBase(s, pos, CactusBlock.class);
         if (cut > 0) {
            List<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Blocks.CACTUS.asItem(), cut));
            return this.handleDropsTaxAndDeposit(s, drops);
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private List<ItemStack> getDropsFor(ServerLevel s, BlockPos pos, BlockState st) {
      BlockEntity be = s.getBlockEntity(pos);
      Builder builder = new Builder(s)
         .withParameter(LootContextParams.BLOCK_STATE, st)
         .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
         .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
         .withOptionalParameter(LootContextParams.BLOCK_ENTITY, be)
         .withOptionalParameter(LootContextParams.THIS_ENTITY, this)
         .withLuck(0.0F);
      return st.getDrops(builder);
   }

   private int cutColumnAboveBase(ServerLevel s, BlockPos pos, Class<?> type) {
      BlockState base = s.getBlockState(pos);
      Block b = base.getBlock();
      if (!type.isInstance(b)) {
         return 0;
      } else {
         BlockPos at = pos;

         while (type.isInstance(s.getBlockState(at.below()).getBlock())) {
            at = at.below();
         }

         int cut = 0;
         BlockPos scan = at.above();

         while (type.isInstance(s.getBlockState(scan).getBlock())) {
            s.removeBlock(scan, false);
            cut++;
            scan = scan.above();
            if (cut > 64) {
               break;
            }
         }

         return cut;
      }
   }

   private boolean handleDropsTaxAndDeposit(ServerLevel s, List<ItemStack> rawDrops) {
      if (rawDrops != null && !rawDrops.isEmpty()) {
         List<ItemStack> working = compressStacks(rawDrops);
         int totalItems = working.stream().mapToInt(ItemStack::getCount).sum();
         if (totalItems <= 0) {
            return false;
         } else {
            int taxCount = (int)Math.floor((double)totalItems * 0.15);
            if (taxCount > 0) {
               this.consumeTaxWithSound(s, taxCount);
               this.removeCountFromStacks(working, taxCount);
            }

            boolean anyDeposited = this.depositIntoNearbyStorage(s, working);
            if (!anyDeposited) {
               this.storageBlocked = true;
               return false;
            } else {
               return true;
            }
         }
      } else {
         return false;
      }
   }

   private void consumeTaxWithSound(ServerLevel s, int taxCount) {
      s.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.8F, 0.9F + s.random.nextFloat() * 0.2F);
   }

   private void removeCountFromStacks(List<ItemStack> stacks, int toRemove) {
      for (int i = 0; i < stacks.size() && toRemove > 0; i++) {
         ItemStack st = stacks.get(i);
         int take = Math.min(st.getCount(), toRemove);
         st.shrink(take);
         toRemove -= take;
      }

      stacks.removeIf(ItemStack::isEmpty);
   }

   private boolean hasAnyAcceptingStorage(ServerLevel s) {
      List<BlockEntity> targets = findNearbyStorage(s, this.blockPosition(), 16);
      if (targets.isEmpty()) {
         return false;
      } else {
         ItemStack probe = new ItemStack(Blocks.DIRT.asItem(), 1);

         for (BlockEntity be : targets) {
            ItemStack rem = this.tryInsertStorage(be, probe.copy());
            if (rem.isEmpty()) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean depositIntoNearbyStorage(ServerLevel s, List<ItemStack> stacks) {
      List<BlockEntity> targets = findNearbyStorage(s, this.blockPosition(), 16);
      if (targets.isEmpty()) {
         return false;
      } else {
         boolean any = false;

         for (ItemStack st : stacks) {
            if (!st.isEmpty()) {
               for (BlockEntity be : targets) {
                  ItemStack before = st.copy();
                  ItemStack rem = this.tryInsertStorage(be, st);
                  if (rem.getCount() != before.getCount()) {
                     any = true;
                  }

                  st = rem;
                  if (rem.isEmpty()) {
                     break;
                  }
               }

               if (!st.isEmpty()) {
                  return any;
               }
            }
         }

         return any;
      }
   }

   private static List<BlockEntity> findNearbyStorage(ServerLevel s, BlockPos center, int r) {
      List<BlockEntity> out = new ArrayList<>();
      int minY = Math.max(s.getMinBuildHeight(), center.getY() - r);
      int maxY = Math.min(s.getMaxBuildHeight() - 1, center.getY() + r);

      for (int x = center.getX() - r; x <= center.getX() + r; x++) {
         for (int y = minY; y <= maxY; y++) {
            for (int z = center.getZ() - r; z <= center.getZ() + r; z++) {
               BlockPos p = new BlockPos(x, y, z);
               BlockEntity be = s.getBlockEntity(p);
               if (be != null) {
                  if (be instanceof Container) {
                     out.add(be);
                  } else {
                     LazyOptional<IItemHandler> opt = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null);
                     if (opt.isPresent()) {
                        out.add(be);
                     }
                  }
               }
            }
         }
      }

      return out;
   }

   private ItemStack tryInsertStorage(BlockEntity be, ItemStack stack) {
      if (stack.isEmpty()) {
         return ItemStack.EMPTY;
      } else if (be instanceof Container c) {
         return this.tryInsert(c, stack);
      } else {
         LazyOptional<IItemHandler> opt = be.getCapability(ForgeCapabilities.ITEM_HANDLER, null);
         return opt.map(h -> ItemHandlerHelper.insertItemStacked(h, stack, false)).orElse(stack);
      }
   }

   private ItemStack tryInsert(Container container, ItemStack stack) {
      if (stack.isEmpty()) {
         return ItemStack.EMPTY;
      } else {
         for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack slot = container.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameTags(slot, stack) && slot.getCount() < slot.getMaxStackSize()) {
               int space = slot.getMaxStackSize() - slot.getCount();
               int move = Math.min(space, stack.getCount());
               if (move > 0) {
                  slot.grow(move);
                  stack.shrink(move);
                  container.setChanged();
                  if (stack.isEmpty()) {
                     return ItemStack.EMPTY;
                  }
               }
            }
         }

         for (int ix = 0; ix < container.getContainerSize(); ix++) {
            ItemStack slot = container.getItem(ix);
            if (slot.isEmpty()) {
               int move = Math.min(stack.getCount(), stack.getMaxStackSize());
               ItemStack put = stack.copy();
               put.setCount(move);
               container.setItem(ix, put);
               stack.shrink(move);
               container.setChanged();
               if (stack.isEmpty()) {
                  return ItemStack.EMPTY;
               }
            }
         }

         return stack;
      }
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(3.0F);
   }

   public static void init() {
   }

   public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
      net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder b = Mob.createMobAttributes();
      b = b.add(Attributes.MOVEMENT_SPEED, 0.0);
      b = b.add(Attributes.MAX_HEALTH, 100.0);
      b = b.add(Attributes.ARMOR, 0.0);
      b = b.add(Attributes.ATTACK_DAMAGE, 0.0);
      b = b.add(Attributes.FOLLOW_RANGE, 16.0);
      return b.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
   }

   private PlayState movementPredicate(AnimationState<?> event) {
      return this.animationprocedure.equals("empty") ? event.setAndContinue(RawAnimation.begin().thenLoop("idle")) : PlayState.STOP;
   }

   private PlayState procedurePredicate(AnimationState<?> event) {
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
      data.add(new AnimationController[]{new AnimationController(this, "movement", 4, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 4, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   private static List<ItemStack> compressStacks(List<ItemStack> in) {
      List<ItemStack> out = new ArrayList<>();

      label38:
      for (ItemStack s : in) {
         if (!s.isEmpty()) {
            for (ItemStack o : out) {
               if (ItemStack.isSameItemSameTags(o, s) && o.getCount() < o.getMaxStackSize()) {
                  int space = o.getMaxStackSize() - o.getCount();
                  int move = Math.min(space, s.getCount());
                  if (move > 0) {
                     o.grow(move);
                     s.shrink(move);
                     if (s.isEmpty()) {
                        continue label38;
                     }
                  }
               }
            }

            if (!s.isEmpty()) {
               out.add(s.copy());
            }
         }
      }

      return out;
   }
}
