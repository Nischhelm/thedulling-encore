package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.ScreenShakeStopS2CPacket;
import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;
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

public class DivineVoidEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(DivineVoidEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(DivineVoidEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(DivineVoidEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<Float> DV_SCALE = SynchedEntityData.defineId(DivineVoidEntity.class, EntityDataSerializers.FLOAT);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private boolean swinging;
   private boolean lastloop;
   private long lastSwing;
   public String animationprocedure = "empty";
   private static final double ASCEND_HEIGHT = 3.0;
   private static final double ASCEND_SPEED_PER_TICK = 0.03;
   private static final int CUTSCENE_TICKS = 200;
   private static final int AWAKENING_DELAY_TICKS = 40;
   private static final int PULL_RADIUS = 12;
   private static final int PULL_ATTEMPTS_PER_PULL = 120;
   private static final int PULLS_EVERY_N_TICKS = 2;
   private static final int MAX_ACTIVE_DISPLAYS = 40;
   private static final double DISPLAY_SPEED_PER_TICK = 0.35;
   private static final double DISPLAY_IMPACT_DISTANCE = 0.55;
   private static final float SHAKE_INTENSITY = 1.5F;
   private float dvScaleO = 1.0F;
   private boolean dvInit = false;
   private int dvState = 0;
   private double targetY = 0.0;
   private int cutsceneTick = 0;
   private int scanIndex = 0;
   private BlockPos scanOrigin = BlockPos.ZERO;
   private static List<BlockPos> OFFSETS_SORTED = null;
   private static final String TAG_OWNER = "dvOwner";
   private static final String TAG_LIFE = "dvLife";
   String prevAnim = "empty";

   public DivineVoidEntity(SpawnEntity packet, Level world) {
      this((EntityType<DivineVoidEntity>)ThedullingModEntities.DIVINE_VOID.get(), world);
   }

   public DivineVoidEntity(EntityType<DivineVoidEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(true);
      this.setNoGravity(true);
      this.setMaxUpStep(0.0F);
      this.setPersistenceRequired();
      if (this.getNavigation() != null) {
         this.getNavigation().stop();
      }
   }

   private void initVoidBlockDisplay(BlockDisplay bd, BlockState state) {
      CompoundTag tag = bd.saveWithoutId(new CompoundTag());
      tag.put("block_state", NbtUtils.writeBlockState(state));
      tag.putInt("interpolation_duration", 2);
      tag.putInt("teleport_duration", 2);
      bd.load(tag);
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "void");
      this.entityData.define(DV_SCALE, 1.0F);
   }

   public boolean displayFireAnimation() {
      return false;
   }

   public float getVoidScale() {
      return (Float)this.entityData.get(DV_SCALE);
   }

   public float getVoidScaleO() {
      return this.dvScaleO;
   }

   private void setVoidScale(float s) {
      s = Mth.clamp(s, 1.0F, 3.0F);
      float cur = (Float)this.entityData.get(DV_SCALE);
      if (!(Math.abs(cur - s) < 1.0E-4F)) {
         this.entityData.set(DV_SCALE, s);
         this.refreshDimensions();
      }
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
   }

   public MobType getMobType() {
      return MobType.UNDEFINED;
   }

   public boolean removeWhenFarAway(double distanceToClosestPlayer) {
      return false;
   }

   public SoundEvent getAmbientSound() {
      return null;
   }

   public boolean isPushable() {
      return false;
   }

   protected void pushEntities() {
   }

   public void push(Entity other) {
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isInvulnerableTo(DamageSource source) {
      return true;
   }

   public boolean hurt(DamageSource source, float amount) {
      return false;
   }

   public void die(DamageSource source) {
      this.setHealth(this.getMaxHealth());
      this.deathTime = 0;
   }

   protected void tickDeath() {
      this.deathTime = 0;
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
      compound.putBoolean("DVInit", this.dvInit);
      compound.putInt("DVState", this.dvState);
      compound.putDouble("DVTargetY", this.targetY);
      compound.putInt("DVCutTick", this.cutsceneTick);
      compound.putInt("DVScanIndex", this.scanIndex);
      compound.putInt("DVOriginX", this.scanOrigin.getX());
      compound.putInt("DVOriginY", this.scanOrigin.getY());
      compound.putInt("DVOriginZ", this.scanOrigin.getZ());
      compound.putFloat("DVScale", this.getVoidScale());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }

      if (compound.contains("DVInit")) {
         this.dvInit = compound.getBoolean("DVInit");
      }

      if (compound.contains("DVState")) {
         this.dvState = compound.getInt("DVState");
      }

      if (compound.contains("DVTargetY")) {
         this.targetY = compound.getDouble("DVTargetY");
      }

      if (compound.contains("DVCutTick")) {
         this.cutsceneTick = compound.getInt("DVCutTick");
      }

      if (compound.contains("DVScanIndex")) {
         this.scanIndex = compound.getInt("DVScanIndex");
      }

      if (compound.contains("DVOriginX") && compound.contains("DVOriginY") && compound.contains("DVOriginZ")) {
         this.scanOrigin = new BlockPos(compound.getInt("DVOriginX"), compound.getInt("DVOriginY"), compound.getInt("DVOriginZ"));
      }

      if (compound.contains("DVScale")) {
         this.entityData.set(DV_SCALE, compound.getFloat("DVScale"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
   }

   public EntityDimensions getDimensions(Pose p_33597_) {
      return super.getDimensions(p_33597_).scale(1.0F);
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 999.0);
      builder = builder.add(Attributes.ARMOR, 0.0);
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

   public String getSyncedAnimation() {
      return (String)this.entityData.get(ANIMATION);
   }

   public void setAnimation(String animation) {
      this.entityData.set(ANIMATION, animation);
   }

   public void registerControllers(ControllerRegistrar data) {
      data.add(new AnimationController[]{new AnimationController(this, "movement", 0, this::movementPredicate)});
      data.add(new AnimationController[]{new AnimationController(this, "procedure", 0, this::procedurePredicate)});
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public void tick() {
      super.tick();
      this.dvScaleO = this.getVoidScale();
      this.setNoGravity(true);
      this.setDeltaMovement(Vec3.ZERO);
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel sl) {
            this.ensureInit(sl);
            if (this.dvState == 0) {
               this.doAscend(sl);
            } else if (this.dvState == 1) {
               this.doCutscene(sl);
            }
         }
      }
   }

   private void ensureInit(ServerLevel sl) {
      if (!this.dvInit) {
         this.addTag("thedulling_enchanted");
         if (OFFSETS_SORTED == null) {
            OFFSETS_SORTED = buildOffsets(12);
         }

         this.targetY = this.getY() + 3.0;
         this.dvState = 0;
         this.cutsceneTick = 0;
         this.scanIndex = 0;
         this.scanOrigin = this.blockPosition();
         this.dvInit = true;
      }
   }

   private void doAscend(ServerLevel sl) {
      double y = this.getY();
      if (y < this.targetY - 1.0E-4) {
         double ny = Math.min(this.targetY, y + 0.03);
         this.setPos(this.getX(), ny, this.getZ());
      } else {
         this.setPos(this.getX(), this.targetY, this.getZ());
         this.startCutscene(sl);
      }
   }

   private void startCutscene(ServerLevel sl) {
      this.dvState = 1;
      this.cutsceneTick = 0;
      this.scanOrigin = this.blockPosition();
      this.scanIndex = 0;
      this.playModSound(sl, "thedulling:rumble", 1.0F, 1.0F);

      for (ServerPlayer sp : sl.players()) {
         sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0, false, false));
         ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> sp), new ScreenShakeS2CPacket(200, 1.5F));
      }
   }

   private void doCutscene(ServerLevel sl) {
      this.cutsceneTick++;
      float p = (float)this.cutsceneTick / 200.0F;
      p = Mth.clamp(p, 0.0F, 1.0F);
      this.setVoidScale(1.0F + 2.0F * p);
      if (this.cutsceneTick == 40) {
         this.playModSound(sl, "thedulling:awakening", 1.0F, 1.0F);
      }

      if ((this.cutsceneTick & 1) == 0) {
         this.emitEyeParticles(sl);
      }

      this.updateDisplays(sl);
      if (this.cutsceneTick % 2 == 0) {
         int active = this.countActiveDisplays(sl);
         if (active < 40) {
            this.tryPullOneBlock(sl);
         }
      }

      this.doRampingLightning(sl);
      if (this.cutsceneTick >= 200) {
         this.finishCutscene(sl);
      }
   }

   private void finishCutscene(ServerLevel sl) {
      for (ServerPlayer sp : sl.players()) {
         ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> sp), new ScreenShakeStopS2CPacket());
      }

      this.killAllOwnedDisplays(sl);
      sl.explode(null, this.getX(), this.getY(), this.getZ(), 10.0F, ExplosionInteraction.MOB);
      Entity demigod = ((EntityType)ThedullingModEntities.DEMIGOD.get()).create(sl);
      if (demigod != null) {
         demigod.moveTo(this.getX(), this.getY(), this.getZ(), sl.getRandom().nextFloat() * 360.0F, 0.0F);
         sl.addFreshEntity(demigod);
      }

      this.dvState = 2;
      this.discard();
   }

   public void remove(RemovalReason reason) {
      if (!this.level().isClientSide && this.level() instanceof ServerLevel sl && this.dvState == 1) {
         for (ServerPlayer sp : sl.players()) {
            ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> sp), new ScreenShakeStopS2CPacket());
         }

         this.killAllOwnedDisplays(sl);
      }

      super.remove(reason);
   }

   private void playModSound(ServerLevel sl, String id, float volume, float pitch) {
      SoundEvent se = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.parse(id));
      if (se != null) {
         sl.playSound(null, this.getX(), this.getY(), this.getZ(), se, SoundSource.MASTER, volume, pitch);
      }
   }

   private void emitEyeParticles(ServerLevel sl) {
      ParticleType<?> pt = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "eye"));
      if (pt instanceof SimpleParticleType spt) {
         for (ServerPlayer sp : sl.players()) {
            double x = sp.getX();
            double y = sp.getY() + 1.0;
            double z = sp.getZ();
            sl.sendParticles(spt, x, y, z, 12, 4.0, 1.5, 4.0, 0.01);
         }
      }
   }

   private void doRampingLightning(ServerLevel sl) {
      float p = (float)this.cutsceneTick / 200.0F;
      int interval = Mth.clamp((int)(40.0F - p * 36.0F), 4, 40);
      if (this.cutsceneTick == 1 || this.cutsceneTick % interval == 0) {
         LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(sl);
         if (bolt != null) {
            bolt.moveTo(this.getX(), this.getY() + 0.5, this.getZ());
            bolt.setVisualOnly(true);
            sl.addFreshEntity(bolt);
         }
      }
   }

   private int countActiveDisplays(ServerLevel sl) {
      AABB box = this.getBoundingBox().inflate(28.0);
      return sl.getEntitiesOfClass(BlockDisplay.class, box, bd -> this.isOwnedDisplay(bd)).size();
   }

   private void tryPullOneBlock(ServerLevel sl) {
      if (OFFSETS_SORTED != null && !OFFSETS_SORTED.isEmpty()) {
         int tries = 0;

         while (this.scanIndex < OFFSETS_SORTED.size() && tries < 120) {
            BlockPos off = OFFSETS_SORTED.get(this.scanIndex++);
            tries++;
            BlockPos pos = this.scanOrigin.offset(off.getX(), off.getY(), off.getZ());
            if (sl.hasChunkAt(pos)) {
               BlockState state = sl.getBlockState(pos);
               if (this.isPullableBlock(sl, pos, state)) {
                  BlockDisplay bd = EntityType.BLOCK_DISPLAY.create(sl);
                  if (bd instanceof BlockDisplay) {
                     this.initVoidBlockDisplay(bd, state);
                     bd.moveTo((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 0.0F, 0.0F);
                     bd.setNoGravity(true);
                     bd.setInvulnerable(true);
                     bd.setSilent(true);
                     bd.getPersistentData().putUUID("dvOwner", this.getUUID());
                     bd.getPersistentData().putInt("dvLife", 0);
                     sl.addFreshEntity(bd);
                     sl.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                  }

                  return;
               }
            }
         }
      }
   }

   private boolean isPullableBlock(ServerLevel sl, BlockPos pos, BlockState state) {
      if (state.isAir()) {
         return false;
      } else if (!state.getFluidState().isEmpty()) {
         return false;
      } else if (state.getCollisionShape(sl, pos).isEmpty()) {
         return false;
      } else if (state.getDestroySpeed(sl, pos) < 0.0F) {
         return false;
      } else {
         if (state.hasBlockEntity()) {
            BlockEntity be = sl.getBlockEntity(pos);
            if (be != null) {
               if (be instanceof Container) {
                  return false;
               }

               if (be.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent()) {
                  return false;
               }
            }
         }

         return true;
      }
   }

   private boolean isOwnedDisplay(BlockDisplay bd) {
      CompoundTag t = bd.getPersistentData();
      return t != null && t.hasUUID("dvOwner") && this.getUUID().equals(t.getUUID("dvOwner"));
   }

   private void updateDisplays(ServerLevel sl) {
      AABB box = this.getBoundingBox().inflate(32.0);
      List<BlockDisplay> list = sl.getEntitiesOfClass(BlockDisplay.class, box, bdx -> this.isOwnedDisplay(bdx));
      if (!list.isEmpty()) {
         Vec3 target = new Vec3(this.getX(), this.getY() + 0.6, this.getZ());

         for (BlockDisplay bd : list) {
            CompoundTag t = bd.getPersistentData();
            int life = t.getInt("dvLife") + 1;
            t.putInt("dvLife", life);
            if (life > 240) {
               bd.discard();
            } else {
               Vec3 p = bd.position();
               Vec3 to = target.subtract(p);
               double d = to.length();
               if (d <= 0.55) {
                  bd.discard();
               } else {
                  Vec3 step = to.normalize().scale(0.35);
                  bd.moveTo(p.x + step.x, p.y + step.y, p.z + step.z, bd.getYRot(), bd.getXRot());
               }
            }
         }
      }
   }

   private void killAllOwnedDisplays(ServerLevel sl) {
      AABB box = this.getBoundingBox().inflate(76.0);

      for (BlockDisplay bd : sl.getEntitiesOfClass(BlockDisplay.class, box, bd0 -> this.isOwnedDisplay(bd0))) {
         bd.discard();
      }
   }

   private static List<BlockPos> buildOffsets(int r) {
      ArrayList<BlockPos> list = new ArrayList<>();

      for (int x = -r; x <= r; x++) {
         for (int y = -r; y <= r; y++) {
            for (int z = -r; z <= r; z++) {
               if (x != 0 || y != 0 || z != 0) {
                  list.add(new BlockPos(x, y, z));
               }
            }
         }
      }

      list.sort(Comparator.comparingInt(p -> p.getX() * p.getX() + p.getY() * p.getY() + p.getZ() * p.getZ()));
      return list;
   }
}
