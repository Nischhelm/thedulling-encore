package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.mcreator.thedulling.block.ShredderBlock;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class ShredderBlockEntity extends BlockEntity {
   public static final ResourceKey<DamageType> SHREDDER_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "shredderdamage")
   );
   public static final String TAG_SHREDDER_ACTIVE = "TheDullingShredderActive";
   public static final String TAG_SHREDDER_LOOT_MULTIPLIER = "TheDullingShredderLootMultiplier";
   private static final int BLOCK_SHRED_DURATION_TICKS = 80;
   private static final int ENTITY_DAMAGE_INTERVAL_TICKS = 2;
   private static final float ENTITY_DAMAGE_PER_HIT = 2.0F;
   private static final float ENTITY_SPIN_DEGREES_PER_TICK = 36.0F;
   private static final int ENTITY_PULL_IN_TICKS = 6;
   private static final double ENTITY_LOCK_Y_OFFSET = 0.1;
   private static final int MAX_COLLECTIVE_SHREDDER_SIZE = 8;
   private static final String TAG_SHREDDER_CONTROLLER = "TheDullingShredderController";
   private static final ResourceLocation SHREDDING_SOUND = ResourceLocation.fromNamespaceAndPath("thedulling", "shredding");
   private static final ResourceLocation BLOOD_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "blood");
   private static final ResourceLocation BONE_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "bone_particle");
   private static final ResourceLocation RUBBLE_PARTICLE_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "rubble");
   private static final TagKey<EntityType<?>> BOSS_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "boss"));
   private static final TagKey<EntityType<?>> BONY_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "bony"));
   private static final TagKey<EntityType<?>> STONY_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "stony"));
   private static final Map<ResourceLocation, ResourceLocation> SPECIAL_BLOCK_LOOT = new HashMap<>();
   private static final Map<ResourceLocation, ResourceLocation> SPECIAL_ENTITY_LOOT = new HashMap<>();
   private BlockPos blockTargetPos;
   private BlockState blockTargetState;
   private float blockTicks;
   private int[] blockRollTicks = new int[0];
   private int nextBlockRollIndex;
   private boolean blockUsesProgressiveNormalLoot;
   private boolean blockDropsAtEnd;
   private UUID entityTargetUuid;
   private float entityDamageDone;
   private boolean entityWasNoGravity;
   private boolean entityWasNoAi;
   private boolean storedEntityFlags;
   private float entitySpinYaw;
   private int entityPullTicks;
   private boolean entityHasBeenFullyLocked;
   private BlockPos entityGroupOrigin;
   private int entityGroupSize = 1;
   private boolean entityGroupController;
   private int soundCooldown;

   public ShredderBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.SHREDDER.get(), pos, state);
   }

   private boolean canConsiderEntityForShredding(LivingEntity entity) {
      if (!entity.isAlive()) {
         return false;
      } else if (entity.getType().is(BOSS_ENTITY_TAG)) {
         return false;
      } else if (entity.isSpectator()) {
         return false;
      } else {
         if (entity instanceof Player player && player.getAbilities().invulnerable) {
            return false;
         }

         return !entity.getPersistentData().getBoolean("TheDullingShredderActive");
      }
   }

   private boolean canContinueShreddingEntity(LivingEntity entity) {
      if (!entity.isAlive()) {
         return false;
      } else if (entity.getType().is(BOSS_ENTITY_TAG)) {
         return false;
      } else if (entity.isSpectator()) {
         return false;
      } else {
         if (entity instanceof Player player && player.getAbilities().invulnerable) {
            return false;
         }

         return true;
      }
   }

   public static void registerSpecialBlockLoot(Block block, ResourceLocation lootTable) {
      SPECIAL_BLOCK_LOOT.put(BuiltInRegistries.BLOCK.getKey(block), lootTable);
   }

   public static void registerSpecialBlockLoot(ResourceLocation blockId, ResourceLocation lootTable) {
      SPECIAL_BLOCK_LOOT.put(blockId, lootTable);
   }

   public static void registerSpecialEntityLoot(EntityType<?> type, ResourceLocation lootTable) {
      SPECIAL_ENTITY_LOOT.put(BuiltInRegistries.ENTITY_TYPE.getKey(type), lootTable);
   }

   @Nullable
   public static ResourceLocation getSpecialEntityLoot(EntityType<?> type) {
      return SPECIAL_ENTITY_LOOT.get(BuiltInRegistries.ENTITY_TYPE.getKey(type));
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, ShredderBlockEntity be) {
      if (level instanceof ServerLevel serverLevel) {
         if (state.getBlock() instanceof ShredderBlock shredderBlock) {
            if (be.entityTargetUuid != null) {
               if (be.entityGroupController) {
                  be.tickEntityShredding(serverLevel, pos, shredderBlock);
               } else {
                  be.tickPassiveEntityGroupMember(serverLevel);
               }
            } else if (be.blockTargetPos != null) {
               be.tickBlockShredding(serverLevel, pos, shredderBlock);
            } else {
               ShredderBlockEntity.EntityShredTarget entityTarget = be.findEntityToShred(serverLevel, pos, shredderBlock);
               if (entityTarget != null) {
                  entityTarget.group().controller().startEntityShredding(entityTarget.entity(), entityTarget.group());
               } else {
                  be.tryStartBlockShredding(serverLevel, pos, shredderBlock);
               }
            }
         }
      }
   }

   private void tryStartBlockShredding(ServerLevel level, BlockPos shredderPos, ShredderBlock shredderBlock) {
      BlockPos targetPos = shredderPos.above();
      BlockState targetState = level.getBlockState(targetPos);
      if (!targetState.isAir()) {
         float hardness = targetState.getDestroySpeed(level, targetPos);
         if (!(hardness < 0.0F)) {
            if (!(hardness > shredderBlock.maxBlockHardness)) {
               List<ItemStack> testDrops = this.getBlockDrops(level, targetPos, targetState);
               boolean selfDrop = this.isSimpleSelfDrop(targetState, testDrops);
               ResourceLocation specialLoot = SPECIAL_BLOCK_LOOT.get(BuiltInRegistries.BLOCK.getKey(targetState.getBlock()));
               this.blockTargetPos = targetPos;
               this.blockTargetState = targetState;
               this.blockTicks = 0.0F;
               this.nextBlockRollIndex = 0;
               int rolls = 3 + level.random.nextInt(4);
               this.blockRollTicks = new int[rolls];

               for (int i = 0; i < rolls; i++) {
                  this.blockRollTicks[i] = (i + 1) * 80 / (rolls + 1);
               }

               boolean hasSpecialLoot = specialLoot != null;
               this.blockUsesProgressiveNormalLoot = !hasSpecialLoot && !selfDrop && !testDrops.isEmpty();
               this.blockDropsAtEnd = !hasSpecialLoot && selfDrop;
               this.setChanged();
            }
         }
      }
   }

   private void tickBlockShredding(ServerLevel level, BlockPos shredderPos, ShredderBlock shredderBlock) {
      if (this.blockTargetPos != null && this.blockTargetState != null) {
         if (!level.getBlockState(this.blockTargetPos).equals(this.blockTargetState)) {
            this.clearBlockShred();
         } else {
            this.tickSound(level, shredderPos);
            this.spawnBlockFountainParticles(level, shredderPos, this.blockTargetState, 8);

            for (this.blockTicks = this.blockTicks + Math.max(0.05F, shredderBlock.blockShredSpeed);
               this.nextBlockRollIndex < this.blockRollTicks.length && this.blockTicks >= (float)this.blockRollTicks[this.nextBlockRollIndex];
               this.nextBlockRollIndex++
            ) {
               this.rollBlockShredLoot(level, shredderPos);
            }

            if (this.blockTicks >= 80.0F) {
               boolean doDrops = this.blockDropsAtEnd && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS);
               level.levelEvent(2001, this.blockTargetPos, Block.getId(this.blockTargetState));
               level.destroyBlock(this.blockTargetPos, doDrops);
               awardSmallXp(level, new Vec3((double)shredderPos.getX() + 0.5, (double)shredderPos.getY() + 1.1, (double)shredderPos.getZ() + 0.5), 1, 2);
               this.clearBlockShred();
            }
         }
      } else {
         this.clearBlockShred();
      }
   }

   private void rollBlockShredLoot(ServerLevel level, BlockPos shredderPos) {
      if (this.blockTargetPos != null && this.blockTargetState != null) {
         if (level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
            Vec3 origin = new Vec3((double)shredderPos.getX() + 0.5, (double)shredderPos.getY() + 1.15, (double)shredderPos.getZ() + 0.5);
            if (this.blockUsesProgressiveNormalLoot) {
               for (ItemStack stack : this.getBlockDrops(level, this.blockTargetPos, this.blockTargetState)) {
                  tossItem(level, origin, stack);
               }
            }

            ResourceLocation specialLoot = SPECIAL_BLOCK_LOOT.get(BuiltInRegistries.BLOCK.getKey(this.blockTargetState.getBlock()));
            if (specialLoot != null) {
               for (ItemStack stack : this.rollSpecialBlockLoot(level, specialLoot, this.blockTargetPos, this.blockTargetState)) {
                  tossItem(level, origin, stack);
               }
            }
         }
      }
   }

   private List<ItemStack> getBlockDrops(ServerLevel level, BlockPos targetPos, BlockState state) {
      ItemStack virtualTool = new ItemStack(Items.DIAMOND_PICKAXE);
      Builder builder = new Builder(level)
         .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(targetPos))
         .withParameter(LootContextParams.BLOCK_STATE, state)
         .withParameter(LootContextParams.TOOL, virtualTool);
      BlockEntity targetBlockEntity = level.getBlockEntity(targetPos);
      if (targetBlockEntity != null) {
         builder.withOptionalParameter(LootContextParams.BLOCK_ENTITY, targetBlockEntity);
      }

      return state.getDrops(builder);
   }

   private List<ItemStack> rollSpecialBlockLoot(ServerLevel level, ResourceLocation tableId, BlockPos targetPos, BlockState state) {
      ItemStack virtualTool = new ItemStack(Items.DIAMOND_PICKAXE);
      Builder builder = new Builder(level)
         .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(targetPos))
         .withParameter(LootContextParams.BLOCK_STATE, state)
         .withParameter(LootContextParams.TOOL, virtualTool);
      BlockEntity targetBlockEntity = level.getBlockEntity(targetPos);
      if (targetBlockEntity != null) {
         builder.withOptionalParameter(LootContextParams.BLOCK_ENTITY, targetBlockEntity);
      }

      LootParams params = builder.create(LootContextParamSets.BLOCK);
      LootTable table = level.getServer().getLootData().getLootTable(tableId);
      return table.getRandomItems(params);
   }

   private boolean isSimpleSelfDrop(BlockState state, List<ItemStack> drops) {
      if (drops.size() != 1) {
         return false;
      } else {
         ItemStack drop = drops.get(0);
         ItemStack self = new ItemStack(state.getBlock());
         return drop.getCount() == 1 && ItemStack.isSameItemSameTags(drop, self);
      }
   }

   @Nullable
   private ShredderBlockEntity.EntityShredTarget findEntityToShred(ServerLevel level, BlockPos pos, ShredderBlock shredderBlock) {
      AABB box = new AABB(
         (double)pos.getX(), (double)pos.getY() + 0.85, (double)pos.getZ(), (double)pos.getX() + 1.0, (double)pos.getY() + 2.75, (double)pos.getZ() + 1.0
      );
      List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, box, this::canConsiderEntityForShredding);
      if (entities.isEmpty()) {
         return null;
      } else {
         entities.sort(
            Comparator.comparingDouble(entityx -> entityx.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 1.0, (double)pos.getZ() + 0.5))
         );

         for (LivingEntity entity : entities) {
            ShredderBlockEntity.ShredderGroup group = this.findBestGroupForEntity(level, pos, entity);
            if (group != null) {
               return new ShredderBlockEntity.EntityShredTarget(entity, group);
            }
         }

         return null;
      }
   }

   private boolean canGroupShredEntity(LivingEntity entity, ShredderBlockEntity.ShredderGroup group) {
      if (!this.canConsiderEntityForShredding(entity)) {
         return false;
      } else {
         return (double)entity.getBbWidth() > group.maxWidthLimit() ? false : !((double)entity.getMaxHealth() > group.maxHealthLimit());
      }
   }

   private boolean canGroupContinueShreddingEntity(LivingEntity entity, ShredderBlockEntity.ShredderGroup group) {
      if (!this.canContinueShreddingEntity(entity)) {
         return false;
      } else {
         return (double)entity.getBbWidth() > group.maxWidthLimit() ? false : !((double)entity.getMaxHealth() > group.maxHealthLimit());
      }
   }

   @Nullable
   private ShredderBlockEntity.ShredderGroup buildSingleShredderGroup(ServerLevel level, BlockPos pos, LivingEntity entity) {
      BlockState state = level.getBlockState(pos);
      if (state.getBlock() instanceof ShredderBlock shredderBlock) {
         if (this.entityTargetUuid == null && this.blockTargetPos == null) {
            List<ShredderBlockEntity> members = new ArrayList<>();
            members.add(this);
            ShredderBlockEntity.ShredderGroup group = new ShredderBlockEntity.ShredderGroup(
               pos, 1, members, (double)shredderBlock.maxEntityWidth, (double)shredderBlock.maxEntityMaxHealth
            );
            if (!this.canGroupShredEntity(entity, group)) {
               return null;
            } else {
               return !this.entityIntersectsGroupFootprint(entity, group) ? null : group;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Nullable
   private ShredderBlockEntity.ShredderGroup findBestGroupForEntity(ServerLevel level, BlockPos scannerPos, LivingEntity entity) {
      int neededSize = Math.max(1, Mth.ceil((double)entity.getBbWidth()));
      if (neededSize > 8) {
         return null;
      } else {
         if (neededSize <= 1) {
            ShredderBlockEntity.ShredderGroup single = this.buildSingleShredderGroup(level, scannerPos, entity);
            if (single != null) {
               return single;
            }
         }

         ShredderBlockEntity.ShredderGroup best = null;
         double bestDist = Double.MAX_VALUE;

         for (int dx = 0; dx < neededSize; dx++) {
            for (int dz = 0; dz < neededSize; dz++) {
               BlockPos origin = scannerPos.offset(-dx, 0, -dz);
               ShredderBlockEntity.ShredderGroup group = this.tryBuildShredderGroup(level, origin, neededSize);
               if (group != null && this.canGroupShredEntity(entity, group) && this.entityIntersectsGroupFootprint(entity, group)) {
                  double dist = group.center().distanceToSqr(entity.position());
                  if (dist < bestDist) {
                     bestDist = dist;
                     best = group;
                  }
               }
            }
         }

         return best == null && entity.getBbWidth() <= 1.0F ? this.buildSingleShredderGroup(level, scannerPos, entity) : best;
      }
   }

   @Nullable
   private ShredderBlockEntity.ShredderGroup tryBuildShredderGroup(ServerLevel level, BlockPos origin, int size) {
      if (size >= 1 && size <= 8) {
         List<ShredderBlockEntity> members = new ArrayList<>();
         double maxWidthBase = Double.MAX_VALUE;
         double maxHealthBase = Double.MAX_VALUE;

         for (int dx = 0; dx < size; dx++) {
            for (int dz = 0; dz < size; dz++) {
               BlockPos checkPos = origin.offset(dx, 0, dz);
               BlockState checkState = level.getBlockState(checkPos);
               if (!(checkState.getBlock() instanceof ShredderBlock shredderBlock)) {
                  return null;
               }

               if (!(level.getBlockEntity(checkPos) instanceof ShredderBlockEntity member)) {
                  return null;
               }

               if (member.entityTargetUuid != null || member.blockTargetPos != null) {
                  return null;
               }

               maxWidthBase = Math.min(maxWidthBase, (double)shredderBlock.maxEntityWidth);
               maxHealthBase = Math.min(maxHealthBase, (double)shredderBlock.maxEntityMaxHealth);
               members.add(member);
            }
         }

         if (members.isEmpty()) {
            return null;
         } else {
            double maxWidthLimit = maxWidthBase * (double)size;
            double maxHealthLimit = maxHealthBase * (double)size;
            return new ShredderBlockEntity.ShredderGroup(origin, size, members, maxWidthLimit, maxHealthLimit);
         }
      } else {
         return null;
      }
   }

   private boolean entityIntersectsGroupFootprint(LivingEntity entity, ShredderBlockEntity.ShredderGroup group) {
      AABB groupBox = new AABB(
         (double)group.origin().getX(),
         (double)group.origin().getY() + 0.85,
         (double)group.origin().getZ(),
         (double)(group.origin().getX() + group.size()),
         (double)group.origin().getY() + 2.75,
         (double)(group.origin().getZ() + group.size())
      );
      return entity.getBoundingBox().intersects(groupBox);
   }

   private void startEntityShredding(LivingEntity entity, ShredderBlockEntity.ShredderGroup group) {
      entity.getPersistentData().putBoolean("TheDullingShredderActive", true);
      entity.getPersistentData().putBoolean("TheDullingShredderController", true);
      entity.getPersistentData().putInt("TheDullingShredderLootMultiplier", 2);

      for (ShredderBlockEntity member : group.members()) {
         member.entityTargetUuid = entity.getUUID();
         member.entityDamageDone = 0.0F;
         member.entitySpinYaw = entity.getYRot();
         member.entityPullTicks = 0;
         member.entityHasBeenFullyLocked = false;
         member.entityGroupOrigin = group.origin();
         member.entityGroupSize = group.size();
         member.entityGroupController = member.getBlockPos().equals(group.origin());
         member.soundCooldown = 0;
         member.storedEntityFlags = false;
         member.entityWasNoGravity = false;
         member.entityWasNoAi = false;
         member.setChanged();
      }

      ShredderBlockEntity controller;
      boolean var10001;
      label15: {
         controller = group.controller();
         controller.entityWasNoGravity = entity.isNoGravity();
         if (entity instanceof Mob mob && mob.isNoAi()) {
            var10001 = true;
            break label15;
         }

         var10001 = false;
      }

      controller.entityWasNoAi = var10001;
      controller.storedEntityFlags = true;
      controller.setChanged();
   }

   private void tickPassiveEntityGroupMember(ServerLevel level) {
      if (this.entityTargetUuid == null) {
         this.clearEntityShred();
      } else {
         if (level.getEntity(this.entityTargetUuid) instanceof LivingEntity living && living.isAlive()) {
            if (!living.getPersistentData().getBoolean("TheDullingShredderActive")) {
               this.clearEntityShred();
            }

            return;
         }

         this.clearEntityShred();
      }
   }

   private void tickEntityShredding(ServerLevel level, BlockPos shredderPos, ShredderBlock shredderBlock) {
      if (level.getEntity(this.entityTargetUuid) instanceof LivingEntity living) {
         if (!living.isAlive()) {
            this.releaseEntity(living);
            this.clearEntityGroup(level);
         } else if (!this.canGroupContinueShreddingEntity(living, this.getCurrentGroup(level))) {
            this.releaseEntity(living);
            this.clearEntityGroup(level);
         } else if (this.entityHasBeenFullyLocked && !this.isEntityStillInsideLockedShredder(living, shredderPos)) {
            this.releaseEntity(living);
            this.clearEntityGroup(level);
         } else {
            boolean fullyLocked = this.pullOrLockEntityIntoShredder(living, shredderPos);
            this.tickSound(level, shredderPos);
            this.spawnEntityShredParticlesAt(level, living, this.getCurrentEntityLockCenter(shredderPos), 6);
            if (fullyLocked) {
               this.entityHasBeenFullyLocked = true;
               if (level.getGameTime() % 2L == 0L) {
                  living.getPersistentData().putBoolean("TheDullingShredderActive", true);
                  living.getPersistentData().putInt("TheDullingShredderLootMultiplier", 2);
                  boolean hurt = living.hurt(shredderDamageSource(level), 2.0F);
                  if (hurt) {
                     this.addDamageToGroupMembers(level, 2.0F);
                  }

                  if (!living.isAlive()) {
                     awardSmallXp(level, living.position().add(0.0, 0.4, 0.0), 2, 4);
                     this.releaseEntity(living);
                     this.clearEntityGroup(level);
                     return;
                  }

                  if (this.entityHasBeenFullyLocked && !this.isEntityStillInsideLockedShredder(living, shredderPos)) {
                     this.releaseEntity(living);
                     this.clearEntityGroup(level);
                     return;
                  }

                  List<BlockPos> overloaded = this.getOverloadedGroupMemberPositions(level);
                  if (!overloaded.isEmpty()) {
                     this.overloadGroupMembers(level, overloaded, living);
                  }
               }
            }
         }
      } else {
         this.clearEntityGroup(level);
      }
   }

   private ShredderBlockEntity.ShredderGroup getCurrentGroup(ServerLevel level) {
      BlockPos origin = this.entityGroupOrigin != null ? this.entityGroupOrigin : this.worldPosition;
      int size = Math.max(1, this.entityGroupSize);
      List<ShredderBlockEntity> members = this.getCurrentGroupMembers(level);
      double maxWidthBase = Double.MAX_VALUE;
      double maxHealthBase = Double.MAX_VALUE;

      for (ShredderBlockEntity member : members) {
         BlockState state = level.getBlockState(member.getBlockPos());
         if (state.getBlock() instanceof ShredderBlock shredderBlock) {
            maxWidthBase = Math.min(maxWidthBase, (double)shredderBlock.maxEntityWidth);
            maxHealthBase = Math.min(maxHealthBase, (double)shredderBlock.maxEntityMaxHealth);
         }
      }

      if (maxWidthBase == Double.MAX_VALUE) {
         maxWidthBase = 1.0;
      }

      if (maxHealthBase == Double.MAX_VALUE) {
         maxHealthBase = 100.0;
      }

      return new ShredderBlockEntity.ShredderGroup(origin, size, members, maxWidthBase * (double)size, maxHealthBase * (double)size);
   }

   private boolean isEntityStillInsideLockedShredder(LivingEntity entity, BlockPos shredderPos) {
      Vec3 center = this.getCurrentEntityLockCenter(shredderPos);
      double dx = entity.getX() - center.x;
      double dy = entity.getY() - center.y;
      double dz = entity.getZ() - center.z;
      double horizontalSqr = dx * dx + dz * dz;
      double allowedHorizontal = Math.max(0.85, (double)this.entityGroupSize * 0.5 + 0.35);
      return horizontalSqr > allowedHorizontal * allowedHorizontal ? false : dy >= -0.75 && dy <= 1.35;
   }

   private static DamageSource shredderDamageSource(ServerLevel level) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SHREDDER_DAMAGE));
   }

   private boolean pullOrLockEntityIntoShredder(LivingEntity entity, BlockPos shredderPos) {
      Vec3 center = this.getCurrentEntityLockCenter(shredderPos);
      double targetX = center.x;
      double targetY = center.y;
      double targetZ = center.z;
      this.spinEntity(entity);
      double dx = targetX - entity.getX();
      double dy = targetY - entity.getY();
      double dz = targetZ - entity.getZ();
      double distSqr = dx * dx + dy * dy + dz * dz;
      if (this.entityPullTicks < 6 && distSqr > 0.0025) {
         this.entityPullTicks++;
         entity.setNoGravity(this.entityWasNoGravity);
         if (entity instanceof Mob mob) {
            mob.setNoAi(this.entityWasNoAi);
         }

         double pullStrength = 0.42;
         double newX = Mth.lerp(pullStrength, entity.getX(), targetX);
         double newY = Mth.lerp(pullStrength, entity.getY(), targetY);
         double newZ = Mth.lerp(pullStrength, entity.getZ(), targetZ);
         entity.setDeltaMovement(dx * 0.18, Math.min(-0.08, dy * 0.18), dz * 0.18);
         entity.setPos(newX, newY, newZ);
         entity.fallDistance = 0.0F;
         entity.hasImpulse = true;
         return false;
      } else {
         this.entityPullTicks = 6;
         entity.setNoGravity(true);
         entity.setDeltaMovement(Vec3.ZERO);
         entity.fallDistance = 0.0F;
         if (entity instanceof Mob mob) {
            mob.setNoAi(true);
         }

         entity.setPos(targetX, targetY, targetZ);
         entity.hasImpulse = true;
         return true;
      }
   }

   private Vec3 getCurrentEntityLockCenter(BlockPos fallbackPos) {
      BlockPos origin = this.entityGroupOrigin != null ? this.entityGroupOrigin : fallbackPos;
      int size = Math.max(1, this.entityGroupSize);
      return new Vec3((double)origin.getX() + (double)size * 0.5, (double)origin.getY() + 0.1, (double)origin.getZ() + (double)size * 0.5);
   }

   private List<ShredderBlockEntity> getCurrentGroupMembers(ServerLevel level) {
      List<ShredderBlockEntity> members = new ArrayList<>();
      BlockPos origin = this.entityGroupOrigin != null ? this.entityGroupOrigin : this.worldPosition;
      int size = Math.max(1, this.entityGroupSize);

      for (int dx = 0; dx < size; dx++) {
         for (int dz = 0; dz < size; dz++) {
            BlockEntity blockEntity = level.getBlockEntity(origin.offset(dx, 0, dz));
            if (blockEntity instanceof ShredderBlockEntity) {
               ShredderBlockEntity member = (ShredderBlockEntity)blockEntity;
               if (Objects.equals(member.entityTargetUuid, this.entityTargetUuid)) {
                  members.add(member);
               }
            }
         }
      }

      if (members.isEmpty()) {
         members.add(this);
      }

      return members;
   }

   private void addDamageToGroupMembers(ServerLevel level, float amount) {
      for (ShredderBlockEntity member : this.getCurrentGroupMembers(level)) {
         member.entityDamageDone += amount;
         member.setChanged();
      }
   }

   private List<BlockPos> getOverloadedGroupMemberPositions(ServerLevel level) {
      List<BlockPos> overloaded = new ArrayList<>();

      for (ShredderBlockEntity member : this.getCurrentGroupMembers(level)) {
         BlockState state = level.getBlockState(member.getBlockPos());
         Block var7 = state.getBlock();
         if (var7 instanceof ShredderBlock) {
            ShredderBlock shredderBlock = (ShredderBlock)var7;
            if (member.entityDamageDone >= shredderBlock.entityDamageLimit) {
               overloaded.add(member.getBlockPos());
            }
         }
      }

      return overloaded;
   }

   private void overloadGroupMembers(ServerLevel level, List<BlockPos> overloadedPositions, @Nullable LivingEntity entity) {
      if (entity instanceof ServerPlayer player) {
         awardOverloadAdvancement(player);
      }

      this.releaseEntity(entity);
      this.clearEntityGroup(level);

      for (BlockPos pos : overloadedPositions) {
         level.removeBlock(pos, false);
         level.explode(null, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 3.0F, ExplosionInteraction.BLOCK);
      }
   }

   private void clearEntityGroup(ServerLevel level) {
      for (ShredderBlockEntity member : this.getCurrentGroupMembers(level)) {
         member.clearEntityShred();
      }
   }

   private void spinEntity(LivingEntity entity) {
      float oldYaw = entity.getYRot();
      entity.yRotO = oldYaw;
      entity.yBodyRotO = entity.yBodyRot;
      entity.yHeadRotO = entity.yHeadRot;
      this.entitySpinYaw = Mth.wrapDegrees(this.entitySpinYaw + 36.0F);
      entity.setYRot(this.entitySpinYaw);
      entity.yBodyRot = this.entitySpinYaw;
      entity.yHeadRot = this.entitySpinYaw;
   }

   private void overload(ServerLevel level, BlockPos shredderPos, @Nullable LivingEntity entity) {
      if (entity instanceof ServerPlayer player) {
         awardOverloadAdvancement(player);
      }

      this.releaseEntity(entity);
      this.clearEntityShred();
      this.clearBlockShred();
      level.removeBlock(shredderPos, false);
      level.explode(
         null, (double)shredderPos.getX() + 0.5, (double)shredderPos.getY() + 0.5, (double)shredderPos.getZ() + 0.5, 3.0F, ExplosionInteraction.BLOCK
      );
   }

   private void releaseEntity(@Nullable LivingEntity entity) {
      if (entity != null) {
         if (this.storedEntityFlags) {
            entity.setNoGravity(this.entityWasNoGravity);
            if (entity instanceof Mob mob) {
               mob.setNoAi(this.entityWasNoAi);
            }
         }

         entity.getPersistentData().remove("TheDullingShredderActive");
         entity.getPersistentData().remove("TheDullingShredderController");
         entity.getPersistentData().remove("TheDullingShredderLootMultiplier");
      }
   }

   private void tickSound(ServerLevel level, BlockPos pos) {
      if (this.soundCooldown > 0) {
         this.soundCooldown--;
      } else {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(SHREDDING_SOUND);
         if (sound != null) {
            float pitch = 0.75F + level.random.nextFloat() * 0.5F;
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, pitch);
         }

         this.soundCooldown = 20;
      }
   }

   private void spawnBlockFountainParticles(ServerLevel level, BlockPos pos, BlockState state, int count) {
      BlockParticleOption option = new BlockParticleOption(ParticleTypes.BLOCK, state);
      RandomSource random = level.random;
      double x = (double)pos.getX() + 0.5;
      double y = (double)pos.getY() + 1.05;
      double z = (double)pos.getZ() + 0.5;

      for (int i = 0; i < count; i++) {
         Vec3 velocity = randomFountainVelocity(random);
         level.sendParticles(option, x, y, z, 0, velocity.x, velocity.y, velocity.z, 1.0);
      }
   }

   private void spawnBloodParticles(ServerLevel level, BlockPos pos, int count) {
      ParticleType<?> particleType = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(BLOOD_PARTICLE_ID);
      if (particleType instanceof SimpleParticleType blood) {
         RandomSource random = level.random;
         double x = (double)pos.getX() + 0.5;
         double y = (double)pos.getY() + 1.05;
         double z = (double)pos.getZ() + 0.5;

         for (int i = 0; i < count; i++) {
            Vec3 velocity = randomFountainVelocity(random);
            level.sendParticles(blood, x, y, z, 0, velocity.x, velocity.y, velocity.z, 1.0);
         }
      }
   }

   private void spawnEntityShredParticlesAt(ServerLevel level, LivingEntity entity, Vec3 pos, int count) {
      SimpleParticleType particle = this.getEntityShredParticle(entity);
      if (particle != null) {
         RandomSource random = level.random;

         for (int i = 0; i < count; i++) {
            Vec3 velocity = randomFountainVelocity(random);
            level.sendParticles(particle, pos.x, pos.y + 0.95, pos.z, 0, velocity.x, velocity.y, velocity.z, 1.0);
         }
      }
   }

   @Nullable
   private SimpleParticleType getEntityShredParticle(LivingEntity entity) {
      ResourceLocation particleId = BLOOD_PARTICLE_ID;
      if (entity.getType().is(BONY_ENTITY_TAG)) {
         particleId = BONE_PARTICLE_ID;
      } else if (entity.getType().is(STONY_ENTITY_TAG)) {
         particleId = RUBBLE_PARTICLE_ID;
      }

      ParticleType<?> particleType = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(particleId);
      return particleType instanceof SimpleParticleType ? (SimpleParticleType)particleType : null;
   }

   private static Vec3 randomFountainVelocity(RandomSource random) {
      double angle = random.nextDouble() * Math.PI * 2.0;
      double horizontal = 0.07 + random.nextDouble() * 0.16;
      double vx = Math.cos(angle) * horizontal;
      double vz = Math.sin(angle) * horizontal;
      double vy = 0.18 + random.nextDouble() * 0.22;
      return new Vec3(vx, vy, vz);
   }

   public static void tossItem(ServerLevel level, Vec3 origin, ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         ItemEntity item = new ItemEntity(level, origin.x, origin.y, origin.z, stack.copy());
         item.setDefaultPickUpDelay();
         randomizeItemMotion(item, level.random);
         level.addFreshEntity(item);
      }
   }

   public static void randomizeItemMotion(ItemEntity item, RandomSource random) {
      Vec3 velocity = randomFountainVelocity(random).scale(1.35);
      item.setDeltaMovement(velocity);
   }

   private static void awardSmallXp(ServerLevel level, Vec3 pos, int min, int max) {
      if (max < min) {
         max = min;
      }

      int amount = min + level.random.nextInt(max - min + 1);
      if (amount > 0) {
         ExperienceOrb.award(level, pos, amount);
      }
   }

   private static void awardOverloadAdvancement(ServerPlayer player) {
      Advancement advancement = player.server.getAdvancements().getAdvancement(ResourceLocation.fromNamespaceAndPath("thedulling", "shredder_overload"));
      if (advancement != null) {
         player.getAdvancements().award(advancement, "overload");
      }
   }

   private void clearBlockShred() {
      this.blockTargetPos = null;
      this.blockTargetState = null;
      this.blockTicks = 0.0F;
      this.blockRollTicks = new int[0];
      this.nextBlockRollIndex = 0;
      this.blockUsesProgressiveNormalLoot = false;
      this.blockDropsAtEnd = false;
      this.setChanged();
   }

   private void clearEntityShred() {
      this.entityTargetUuid = null;
      this.entityDamageDone = 0.0F;
      this.storedEntityFlags = false;
      this.entitySpinYaw = 0.0F;
      this.entityPullTicks = 0;
      this.entityHasBeenFullyLocked = false;
      this.entityGroupOrigin = null;
      this.entityGroupSize = 1;
      this.entityGroupController = false;
      this.setChanged();
   }

   public void setRemoved() {
      if (this.level instanceof ServerLevel serverLevel
         && this.entityTargetUuid != null
         && serverLevel.getEntity(this.entityTargetUuid) instanceof LivingEntity living) {
         this.releaseEntity(living);
      }

      super.setRemoved();
   }

   static {
      registerSpecialBlockLoot(ResourceLocation.fromNamespaceAndPath("thedulling", "olivine_ore"), ResourceLocation.fromNamespaceAndPath("thedulling", "gameplay/shredder_olivine"));
      registerSpecialBlockLoot(ResourceLocation.fromNamespaceAndPath("thedulling", "carmine_ore"), ResourceLocation.fromNamespaceAndPath("thedulling", "gameplay/carmine_shredder"));
      registerSpecialBlockLoot(ResourceLocation.fromNamespaceAndPath("thedulling", "fossiliferite"), ResourceLocation.fromNamespaceAndPath("thedulling", "gameplay/fossiliferite_shredder"));
   }

   private static record EntityShredTarget(LivingEntity entity, ShredderBlockEntity.ShredderGroup group) {
   }

   private static record ShredderGroup(BlockPos origin, int size, List<ShredderBlockEntity> members, double maxWidthLimit, double maxHealthLimit) {
      ShredderBlockEntity controller() {
         return this.members.get(0);
      }

      Vec3 center() {
         return new Vec3(
            (double)this.origin.getX() + (double)this.size * 0.5, (double)this.origin.getY() + 0.1, (double)this.origin.getZ() + (double)this.size * 0.5
         );
      }
   }
}
