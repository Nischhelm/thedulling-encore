package net.mcreator.thedulling.entity;

import java.util.Comparator;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.mcreator.thedulling.DullAllyGuard;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.LightningVfxManager;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.procedures.StainOnInitialEntitySpawnProcedure;
import net.mcreator.thedulling.world.DullingPointsData;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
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

public class StainEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(StainEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(StainEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(StainEntity.class, EntityDataSerializers.STRING);
   private static final UUID ENRAGED_ARMOR_UUID = UUID.fromString("51b9b7f3-9c7f-4f4f-9e93-c97934a33c3b");
   private static final double ENRAGED_ARMOR_BONUS = 10.0;
   private static final int PASSIVE_POINT_GENERATION_INTERVAL_TICKS = 100;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private boolean curedDeathStarted = false;
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final String STAIN_BOLT_OWNER_NBT = "thedulling_stain_bolt_owner";
   private static final TagKey<EntityType<?>> DULL_TAG_MC = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final int STRIKE_SCAN_RADIUS = 16;
   private static final int NORMAL_STRIKE_COOLDOWN_TICKS = 300;
   private static final int ENRAGED_STRIKE_COOLDOWN_TICKS = 100;
   private static final int STRIKE_TELEGRAPH_TICKS = 30;
   private static final int STRIKE_VFX_PERIOD = 3;
   private static final double STRIKE_TELEGRAPH_BUBBLE_RADIUS = 1.5;
   private static final int STRIKE_TELEGRAPH_ARCS = 6;
   private static final int STRIKE_TARGET_REFRESH = 10;
   private int strikeCooldown = 0;
   private boolean telegraphActive = false;
   private long telegraphEndTick = 0L;
   private long telegraphNextParticleTick = 0L;
   private double telePosX;
   private double telePosY;
   private double telePosZ;
   private static final ConcurrentHashMap<ResourceKey<Level>, UUID> DIM_LEADER = new ConcurrentHashMap<>();
   private UUID warpmindUuid = null;
   private long warpmindFirstSpawnAtTick = -1L;
   private long warpmindReviveAtTick = -1L;
   private long lastWarpmindWorldScanTick = 0L;
   private boolean lastWarpmindWorldScanResult = false;
   private static final int WARPMIND_SCAN_PERIOD = 100;
   private int lastNutrientCount = 0;
   private static final int INFECTION_SAMPLE_PERIOD = 80;
   private int infectionSampleCooldown = 0;
   private int stainSpawnCooldown = 0;
   private static final int STAIN_SPAWN_INTERVAL = 300;
   private static final int NORMAL_STAIN_MIN_DIST = 8;
   private static final int NORMAL_STAIN_MAX_DIST = 12;
   private static final int ENRAGED_STAIN_MIN_DIST = 3;
   private static final int ENRAGED_STAIN_MAX_DIST = 6;
   private static final ConcurrentHashMap<ResourceKey<Level>, StainEntity.Bucket> DIM_SPAWN_TOKENS = new ConcurrentHashMap<>();
   private static final int TOKENS_PER_TICK = 2;
   private static final StainEntity.SpawnEntry[] SPAWN_POOL = new StainEntity.SpawnEntry[]{
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.CONFORMIST.get(), 5),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.HEXRINGER.get(), 4),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.REVEREND.get(), 5),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.GOSPELER.get(), 4),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.DULLCOPTER.get(), 3),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.BUILDER.get(), 2),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.HARUSPEX.get(), 5),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.DULLGUNNER.get(), 6),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.DULL_HEALER.get(), 7),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.BONE_HOARDER.get(), 1),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.NOVACULA.get(), 4),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.BLACKGUARD.get(), 7),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.GOLIATH.get(), 7),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.BISHOP.get(), 3),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.PREACHER.get(), 2),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.CURSEBRINGER.get(), 2),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.CRUSHER.get(), 3),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.DULLWARK.get(), 1),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.SUMMONER.get(), 1),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.PROSECUTOR.get(), 2),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.PRAETORIAN.get(), 1),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.JUDGEMENT.get(), 3),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.SAVANT.get(), 1),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.DESTROYER.get(), 1),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.GREAT_DEVOURER.get(), 1),
      new StainEntity.SpawnEntry((EntityType<?>)ThedullingModEntities.CHOIR.get(), 2)
   };

   public StainEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends Monster>)ThedullingModEntities.STAIN.get(), world);
   }

   public StainEntity(EntityType<? extends Monster> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.5F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "stainerator");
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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullmoan"));
   }

   public void playStepSound(BlockPos pos, BlockState blockIn) {
      this.playSound((SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullstomp")), 0.15F, 1.0F);
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "church"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.CACTUS)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else if (source.is(DamageTypes.FALLING_ANVIL)) {
         return false;
      } else if (source.is(DamageTypes.DRAGON_BREATH)) {
         return false;
      } else if (source.is(DamageTypes.WITHER)) {
         return false;
      } else if (source.is(DamageTypes.WITHER_SKULL)) {
         return false;
      } else if ("inWall".equals(source.getMsgId())) {
         return false;
      } else {
         boolean did = super.hurt(source, amount);
         if (did && !this.level().isClientSide) {
            boolean melee = source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK);
            if (melee && source.getEntity() instanceof LivingEntity le) {
               this.tryApplyCondemnation(le);
            }
         }

         return did;
      }
   }

   public void die(DamageSource source) {
      if (this.curedDeathStarted) {
         super.die(source);
      } else if (this.hasYvxzCure()) {
         if (!this.level().isClientSide) {
            EnragementManager.start(this);
         }

         this.curedDeathStarted = true;
         super.die(source);
      } else {
         if (!this.level().isClientSide) {
            this.setHealth(this.getMaxHealth());
            if (this.level() instanceof ServerLevel s) {
               Component msg = Component.literal("FOOLISH HERETICS. YOUR WORLDLY WEAPONS CANNOT BREAK THIS BLESSED SHELL. HE HAS DECREED IT SO.")
                  .withStyle(ChatFormatting.RED);

               for (ServerPlayer p : s.players()) {
                  p.displayClientMessage(msg, false);
               }
            }
         }
      }
   }

   private boolean hasYvxzCure() {
      try {
         return this.hasEffect((MobEffect)ThedullingModMobEffects.YVXZCURE.get());
      } catch (Throwable var2) {
         return false;
      }
   }

   private boolean isDimLeader(ServerLevel s) {
      UUID me = this.getUUID();
      UUID cur = DIM_LEADER.computeIfAbsent(s.dimension(), k -> me);
      if (me.compareTo(cur) < 0) {
         DIM_LEADER.put(s.dimension(), me);
         return true;
      } else {
         return me.equals(DIM_LEADER.get(s.dimension()));
      }
   }

   private static boolean acquireDimSpawnToken(ServerLevel s) {
      StainEntity.Bucket b = DIM_SPAWN_TOKENS.computeIfAbsent(s.dimension(), k -> new StainEntity.Bucket());
      long now = s.getGameTime();
      if (b.tick != now) {
         b.tick = now;
         b.t = 2;
      }

      if (b.t > 0) {
         b.t--;
         return true;
      } else {
         return false;
      }
   }

   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putString("Texture", this.getTexture());
      tag.putInt("LastNutrients", this.lastNutrientCount);
      tag.putLong("WarpFirstAt", this.warpmindFirstSpawnAtTick);
      if (this.warpmindUuid != null) {
         tag.putUUID("Warpmind", this.warpmindUuid);
      }

      tag.putLong("WarpReviveAt", this.warpmindReviveAtTick);
      tag.putBoolean("CuredDeathStarted", this.curedDeathStarted);
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      if (tag.contains("Texture")) {
         this.setTexture(tag.getString("Texture"));
      }

      this.lastNutrientCount = tag.getInt("LastNutrients");
      this.warpmindFirstSpawnAtTick = tag.getLong("WarpFirstAt");
      if (tag.hasUUID("Warpmind")) {
         this.warpmindUuid = tag.getUUID("Warpmind");
      }

      this.warpmindReviveAtTick = tag.getLong("WarpReviveAt");
      this.curedDeathStarted = tag.getBoolean("CuredDeathStarted");
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         this.updateCureEnragementAndArmor();
         this.generatePassiveDullingPoints();
         if (this.telegraphActive && this.level() instanceof ServerLevel s) {
            long now = s.getGameTime();
            if (now >= this.telegraphNextParticleTick && now < this.telegraphEndTick) {
               this.spawnStrikeTelegraphLightning(s);
               this.telegraphNextParticleTick = now + 3L;
            }

            if (now >= this.telegraphEndTick) {
               LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(s);
               if (bolt != null) {
                  bolt.moveTo(this.telePosX, this.telePosY, this.telePosZ);
                  bolt.getPersistentData().putUUID("thedulling_stain_bolt_owner", this.getUUID());
                  s.addFreshEntity(bolt);
               }

               this.telegraphActive = false;
            }
         }

         if (this.level() instanceof ServerLevel s) {
            long nowx = s.getGameTime();
            if (this.warpmindFirstSpawnAtTick < 0L) {
               this.warpmindFirstSpawnAtTick = nowx + 300L;
            }
         }

         label128:
         if (--this.infectionSampleCooldown <= 0) {
            this.infectionSampleCooldown = 80;
            if (this.level() instanceof ServerLevel sx && sx.dimension().equals(Level.OVERWORLD)) {
               DullingWorldData data = DullingWorldData.get(sx);
               this.lastNutrientCount = data.getTotalDullingChunks();
               break label128;
            }

            this.lastNutrientCount = 0;
         }

         if (this.level() instanceof ServerLevel sx && this.isDimLeader(sx)) {
            long nowx = sx.getGameTime();
            boolean warpmindAlive = false;
            if (this.warpmindUuid != null) {
               boolean var10000;
               label117: {
                  if (sx.getEntity(this.warpmindUuid) instanceof LivingEntity le && le.isAlive()) {
                     var10000 = true;
                     break label117;
                  }

                  var10000 = false;
               }

               warpmindAlive = var10000;
               if (!warpmindAlive) {
                  this.warpmindUuid = null;
               }
            }

            if (!warpmindAlive && this.warpmindFirstSpawnAtTick >= 0L && nowx >= this.warpmindFirstSpawnAtTick && !this.anyWarpmindAliveThrottled(sx, nowx)) {
               this.spawnWarpmindAbove(sx);
               this.warpmindFirstSpawnAtTick = Long.MAX_VALUE;
            }

            if (!warpmindAlive) {
               if (this.warpmindReviveAtTick < 0L) {
                  this.warpmindReviveAtTick = nowx + 3000L;
               }

               if (nowx >= this.warpmindReviveAtTick && !this.anyWarpmindAliveThrottled(sx, nowx)) {
                  this.spawnWarpmindAbove(sx);
                  this.warpmindReviveAtTick = -1L;
               }
            } else {
               this.warpmindReviveAtTick = -1L;
            }
         }

         if (this.level() instanceof ServerLevel sx) {
            long nowxx = sx.getGameTime();
            int currentStrikeCooldown = this.currentStrikeCooldownTicks();
            if (EnragementManager.isEnraged(this) && this.strikeCooldown > currentStrikeCooldown) {
               this.strikeCooldown = currentStrikeCooldown;
            }

            if (!this.telegraphActive && this.strikeCooldown > 0) {
               this.strikeCooldown--;
            }

            if (!this.telegraphActive && this.strikeCooldown <= 0 && nowxx % 10L == 0L) {
               LivingEntity hostile = this.findNearestHostileCheap(sx, 16);
               if (hostile != null) {
                  this.startTelegraphAt(sx, hostile.getX(), hostile.getY() + (double)hostile.getBbHeight() * 0.5, hostile.getZ());
                  this.strikeCooldown = this.currentStrikeCooldownTicks();
               }
            }
         }

         if (this.stainSpawnCooldown > 0) {
            this.stainSpawnCooldown--;
         } else {
            EntityType<?> toSpawn = this.chooseWeightedFromPool(this.getRandom());
            if (toSpawn != null && this.level() instanceof ServerLevel sx && acquireDimSpawnToken(sx)) {
               BlockPos spawnPos = this.findRingSpawnPos(this.blockPosition(), this.currentSpawnMinDist(), this.currentSpawnMaxDist(), 20);
               if (spawnPos != null) {
                  Entity e = toSpawn.create(this.level());
                  if (e != null) {
                     e.moveTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5, this.getYRot(), 0.0F);
                     if (this.level().addFreshEntity(e) && EnragementManager.isEnraged(this) && e instanceof LivingEntity living) {
                        EnragementManager.start(living);
                     }
                  }
               }
            }

            this.stainSpawnCooldown = 300;
         }
      }
   }

   private void generatePassiveDullingPoints() {
      if (this.level() instanceof ServerLevel serverLevel) {
         if (this.isAlive()) {
            if (DullingWorldData.usesChunkSystem(serverLevel)) {
               if (this.tickCount % 100 == 0) {
                  DullingPointsData.get(serverLevel).addPoints(serverLevel, 1);
                  DullingWorldData.get(serverLevel).getInfectionTier(serverLevel);
               }
            }
         }
      }
   }

   private void updateCureEnragementAndArmor() {
      if (this.hasYvxzCure() && !EnragementManager.isEnraged(this)) {
         EnragementManager.start(this);
      }

      if (EnragementManager.isEnraged(this)) {
         this.ensureEnragedArmor();
      } else {
         this.removeEnragedArmor();
      }
   }

   private void ensureEnragedArmor() {
      AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
      if (armor != null && armor.getModifier(ENRAGED_ARMOR_UUID) == null) {
         armor.addPermanentModifier(new AttributeModifier(ENRAGED_ARMOR_UUID, "Stain enraged armor", 10.0, Operation.ADDITION));
      }
   }

   private void removeEnragedArmor() {
      AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
      if (armor != null && armor.getModifier(ENRAGED_ARMOR_UUID) != null) {
         armor.removeModifier(ENRAGED_ARMOR_UUID);
      }
   }

   private int currentStrikeCooldownTicks() {
      return EnragementManager.isEnraged(this) ? 100 : 300;
   }

   private int currentSpawnMinDist() {
      return EnragementManager.isEnraged(this) ? 3 : 8;
   }

   private int currentSpawnMaxDist() {
      return EnragementManager.isEnraged(this) ? 6 : 12;
   }

   private LivingEntity findNearestHostile(ServerLevel s, int r) {
      return s.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate((double)r), e -> e.isAlive() && !DullAllyGuard.isDull(e))
         .stream()
         .min(Comparator.comparingDouble(this::distanceToSqr))
         .orElse(null);
   }

   private boolean isHostileToDulling(LivingEntity e) {
      if (e != null && e.isAlive()) {
         if (e instanceof Player p && (p.isSpectator() || p.isCreative())) {
            return false;
         }

         return !this.isDullingAligned(e);
      } else {
         return false;
      }
   }

   private boolean isDullingAligned(Entity e) {
      if (e == null) {
         return false;
      } else if (e.getType().is(DULL_TAG)) {
         return true;
      } else if (e.getTags().contains("dull")) {
         return true;
      } else {
         try {
            if (DullAllyGuard.isDull(e)) {
               return true;
            }
         } catch (Throwable var5) {
         }

         try {
            if (e instanceof LivingEntity le) {
               AttributeInstance inst = le.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
               if (inst != null && inst.getValue() > 0.0) {
                  return true;
               }
            }
         } catch (Throwable var4) {
         }

         return false;
      }
   }

   private void startTelegraphAt(ServerLevel s, double x, double y, double z) {
      this.telePosX = x;
      this.telePosY = y;
      this.telePosZ = z;
      long now = s.getGameTime();
      this.telegraphActive = true;
      this.telegraphEndTick = now + 30L;
      this.telegraphNextParticleTick = now;
      SoundEvent snd = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "electricity"));
      if (snd != null) {
         float pitch = 0.9F + this.getRandom().nextFloat() * 0.2F;
         s.playSound(null, x, y, z, snd, this.getSoundSource(), 1.0F, pitch);
      }

      this.spawnStrikeTelegraphLightning(s);
   }

   private void spawnStrikeTelegraphLightning(ServerLevel s) {
      Vec3 center = new Vec3(this.telePosX, this.telePosY, this.telePosZ);
      RandomSource random = this.getRandom();

      for (int i = 0; i < 6; i++) {
         Vec3 start = this.randomPointInStrikeBubble(center, 1.5, random);
         Vec3 end = this.randomPointInStrikeBubble(center, 1.5, random);
         LightningVfxManager.start(
            s,
            start,
            end,
            LightningVfxManager.Settings.defaults()
               .durationTicks(5 + random.nextInt(4))
               .segments(3 + random.nextInt(4))
               .jaggedness(0.18 + random.nextDouble() * 0.18)
               .thickness(0.025 + random.nextDouble() * 0.015)
               .layers(2)
               .flickerEveryTicks(1)
               .color(255, 255, 255)
               .alpha(235)
               .fadeOut(true)
               .renderDistance(96.0)
         );
      }
   }

   private Vec3 randomPointInStrikeBubble(Vec3 center, double radius, RandomSource random) {
      double x;
      double y;
      double z;
      do {
         x = random.nextDouble() * 2.0 - 1.0;
         y = random.nextDouble() * 2.0 - 1.0;
         z = random.nextDouble() * 2.0 - 1.0;
      } while (x * x + y * y + z * z > 1.0);

      return center.add(x * radius, y * radius, z * radius);
   }

   private BlockPos findRingSpawnPos(BlockPos origin, int minR, int maxR, int attempts) {
      RandomSource rand = this.getRandom();
      MutableBlockPos m = new MutableBlockPos();

      for (int i = 0; i < attempts; i++) {
         double angle = rand.nextDouble() * Math.PI * 2.0;
         int r = minR + rand.nextInt(Math.max(1, maxR - minR + 1));
         int x = origin.getX() + (int)Math.round(Math.cos(angle) * (double)r);
         int z = origin.getZ() + (int)Math.round(Math.sin(angle) * (double)r);
         BlockPos surface = this.level().getHeightmapPos(Types.MOTION_BLOCKING_NO_LEAVES, m.set(x, 0, z));
         BlockPos feet = new BlockPos(surface.getX(), surface.getY(), surface.getZ());
         BlockPos head = feet.above();
         BlockPos below = feet.below();
         if (this.level().getBlockState(feet).isAir() && this.level().getBlockState(head).isAir() && this.level().getBlockState(below).isSolid()) {
            return feet;
         }
      }

      return null;
   }

   private LivingEntity findNearestHostileCheap(ServerLevel level, int r) {
      double x = this.getX();
      double y = this.getY();
      double z = this.getZ();
      AABB box = new AABB(x - (double)r, y - (double)r, z - (double)r, x + (double)r, y + (double)r, z + (double)r);
      double bestD2 = Double.MAX_VALUE;
      LivingEntity best = null;

      for (LivingEntity cand : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != this && this.isHostileToDulling(e))) {
         double d2 = this.distanceToSqr(cand);
         if (d2 < bestD2) {
            bestD2 = d2;
            best = cand;
         }
      }

      return best;
   }

   private EntityType<?> chooseWeightedFromPool(RandomSource rand) {
      int total = 0;

      for (StainEntity.SpawnEntry e : SPAWN_POOL) {
         total += Math.max(0, e.weight);
      }

      if (total <= 0) {
         return null;
      } else {
         int roll = rand.nextInt(total);
         int acc = 0;

         for (StainEntity.SpawnEntry e : SPAWN_POOL) {
            acc += e.weight;
            if (roll < acc) {
               return e.type;
            }
         }

         return null;
      }
   }

   private boolean anyWarpmindAliveThrottled(ServerLevel s, long now) {
      if (this.warpmindUuid != null && s.getEntity(this.warpmindUuid) instanceof LivingEntity le && le.isAlive()) {
         return true;
      } else if (now - this.lastWarpmindWorldScanTick < 100L) {
         return this.lastWarpmindWorldScanResult;
      } else {
         this.lastWarpmindWorldScanTick = now;
         AABB box = new AABB(
            this.getX() - 10000.0,
            (double)s.getMinBuildHeight(),
            this.getZ() - 10000.0,
            this.getX() + 10000.0,
            (double)s.getMaxBuildHeight(),
            this.getZ() + 10000.0
         );
         boolean found = !s.getEntitiesOfClass(WarpmindEntity.class, box).isEmpty();
         this.lastWarpmindWorldScanResult = found;
         return found;
      }
   }

   private void spawnWarpmindAbove(ServerLevel s) {
      EntityType<?> type = (EntityType<?>)ThedullingModEntities.WARPMIND.get();
      if (type != null) {
         if (!this.anyWarpmindAliveThrottled(s, s.getGameTime())) {
            double x = this.getX();
            double y = this.getY() + 10.0;
            double z = this.getZ();
            Entity e = type.create(s);
            if (e != null) {
               e.moveTo(x + 0.5, y, z + 0.5, this.getYRot(), 0.0F);
               if (s.addFreshEntity(e)) {
                  this.warpmindUuid = e.getUUID();
                  if (EnragementManager.isEnraged(this) && e instanceof LivingEntity living) {
                     EnragementManager.start(living);
                  }
               }
            }
         }
      }
   }

   public EntityDimensions getDimensions(Pose p) {
      return super.getDimensions(p).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      return Mob.createMobAttributes()
         .add(Attributes.MOVEMENT_SPEED, 0.0)
         .add(Attributes.MAX_HEALTH, 125.0)
         .add(Attributes.ARMOR, 8.0)
         .add(Attributes.ATTACK_DAMAGE, 0.0)
         .add(Attributes.FOLLOW_RANGE, 16.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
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
      if (this.curedDeathStarted) {
         super.tickDeath();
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

   public SpawnGroupData finalizeSpawn(
      ServerLevelAccessor world, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData livingdata, @Nullable CompoundTag tag
   ) {
      SpawnGroupData retval = super.finalizeSpawn(world, difficulty, reason, livingdata, tag);
      StainOnInitialEntitySpawnProcedure.execute(world, this.getX(), this.getY(), this.getZ());
      return retval;
   }

   private void tryApplyCondemnation(LivingEntity target) {
      if (target != null && !target.level().isClientSide) {
         if (!this.isDull(target)) {
            try {
               target.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.CONDEMNATION.get(), 600, 0, false, false, true));
            } catch (Throwable var3) {
            }
         }
      }
   }

   private boolean isDull(Entity e) {
      if (e == null) {
         return false;
      } else if (e.getTags().contains("dull")) {
         return true;
      } else if (e.getType().is(DULL_TAG)) {
         return true;
      } else if (e.getType().is(DULL_TAG_MC)) {
         return true;
      } else {
         try {
            if (e instanceof LivingEntity le) {
               AttributeInstance inst = le.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
               if (inst != null && inst.getValue() > 0.0) {
                  return true;
               }
            }
         } catch (Throwable var4) {
         }

         return false;
      }
   }

   private static class Bucket {
      long tick = -1L;
      int t = 2;
   }

   private static class SpawnEntry {
      final EntityType<?> type;
      final int weight;

      SpawnEntry(EntityType<?> type, int weight) {
         this.type = type;
         this.weight = weight;
      }
   }
}
