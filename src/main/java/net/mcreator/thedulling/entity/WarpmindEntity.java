package net.mcreator.thedulling.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.util.DullingEntityTypeTags;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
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

public class WarpmindEntity extends Monster implements GeoEntity {
   public static final EntityDataAccessor<Boolean> SHOOT = SynchedEntityData.defineId(WarpmindEntity.class, EntityDataSerializers.BOOLEAN);
   public static final EntityDataAccessor<String> ANIMATION = SynchedEntityData.defineId(WarpmindEntity.class, EntityDataSerializers.STRING);
   public static final EntityDataAccessor<String> TEXTURE = SynchedEntityData.defineId(WarpmindEntity.class, EntityDataSerializers.STRING);
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   public String animationprocedure = "empty";
   private String prevAnim = "empty";
   private static final int SCAN_RADIUS = 128;
   private static final int SCAN_INTERVAL_TICKS = 500;
   private static final int CELL_SIZE = 16;
   private static final float UNDERSTRENGTH_RATIO = 0.8F;
   private static final int MAX_TELEPORTS_PER_SCAN = 8;
   private static final long UNIT_COOLDOWN_TICKS = 600L;
   private static final String WARP_CD_KEY = "dulling_warp_cd";
   private static final double AURA_RADIUS = 24.0;
   private static final Set<String> EXCLUDED_TYPES = Set.of(
      "stain",
      "divine_void",
      "devastator",
      "the_adapticon",
      "demigod",
      "dullchest",
      "dispenser_golem",
      "sawblade",
      "dullkeeper",
      "dullcube",
      "terracube",
      "gelbomb",
      "warpmind",
      "builder",
      "snatcher",
      "collector",
      "dulltower",
      "harvester",
      "dull_healer",
      "dullwyrm_head",
      "dullwyrm_body",
      "protector",
      "colossus",
      "terraformer",
      "warble",
      "veil"
   );
   private static UUID ACTIVE_WARPMIND = null;
   private long lastScanTick = 0L;

   public WarpmindEntity(SpawnEntity packet, Level world) {
      this((EntityType<WarpmindEntity>)ThedullingModEntities.WARPMIND.get(), world);
   }

   public WarpmindEntity(EntityType<WarpmindEntity> type, Level world) {
      super(type, world);
      this.xpReward = 0;
      this.setNoAi(false);
      this.setMaxUpStep(0.6F);
      this.setPersistenceRequired();
   }

   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(SHOOT, false);
      this.entityData.define(ANIMATION, "undefined");
      this.entityData.define(TEXTURE, "warpmindfinal");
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
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "savant"));
   }

   public SoundEvent getHurtSound(DamageSource ds) {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullhit"));
   }

   public SoundEvent getDeathSound() {
      return (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "dullcrumble"));
   }

   public boolean hurt(DamageSource source, float amount) {
      if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud) {
         return false;
      } else if (source.is(DamageTypes.FALL)) {
         return false;
      } else if (source.is(DamageTypes.DROWN)) {
         return false;
      } else if (source.is(DamageTypes.IN_FIRE)) {
         return false;
      } else if (source.is(DamageTypes.LIGHTNING_BOLT)) {
         return false;
      } else {
         return "inWall".equals(source.getMsgId()) ? false : super.hurt(source, amount);
      }
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putString("Texture", this.getTexture());
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      if (compound.contains("Texture")) {
         this.setTexture(compound.getString("Texture"));
      }
   }

   public void baseTick() {
      super.baseTick();
      this.refreshDimensions();
      if (!this.level().isClientSide) {
         if (this.level() instanceof ServerLevel server) {
            this.cleanseHarmfulEffects(server);
            if (ACTIVE_WARPMIND == null || server.getEntity(ACTIVE_WARPMIND) == null) {
               ACTIVE_WARPMIND = this.getUUID();
            }

            if (this.getUUID().equals(ACTIVE_WARPMIND)) {
               long now = this.level().getGameTime();
               if (now - this.lastScanTick >= 500L) {
                  this.lastScanTick = now;
                  this.runWarpScanAndDispatch(server, now);
               }
            }
         }
      }
   }

   private void cleanseHarmfulEffects(ServerLevel server) {
      AABB box = this.getBoundingBox().inflate(24.0);

      for (LivingEntity le : server.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && this.isDull(e))) {
         for (MobEffectInstance inst : new ArrayList<>(le.getActiveEffects())) {
            try {
               if (!inst.getEffect().isBeneficial()) {
                  le.removeEffect(inst.getEffect());
               }
            } catch (Throwable var10) {
            }
         }
      }
   }

   private void runWarpScanAndDispatch(ServerLevel server, long now) {
      AABB aabb = this.getBoundingBox().inflate(128.0);

      record Cell(int cx, int cz) {
      }


      class CellData {
         float enemyThreat = 0.0F;
         float allyThreat = 0.0F;
      }


      record Deficit(Cell cell, float need, double priority) {
      }

      List<LivingEntity> all = server.getEntitiesOfClass(LivingEntity.class, aabb, LivingEntity::isAlive);
      Map<Cell, CellData> cells = new HashMap<>();
      Map<Cell, List<Mob>> idleAlliesByCell = new HashMap<>();
      List<Mob> globalIdleAllies = new ArrayList<>();

      for (LivingEntity e : all) {
         int cx = (int)Math.floor(e.getX()) >> 4;
         int cz = (int)Math.floor(e.getZ()) >> 4;
         Cell key = new Cell(cx, cz);
         CellData data = cells.computeIfAbsent(key, k -> new CellData());
         boolean dull = this.isDull(e);
         float t = this.threatOf(e);
         if (dull) {
            data.allyThreat += t;
            if (e instanceof Mob) {
               Mob mob = (Mob)e;
               if (this.isTeleportEligible(mob, now)) {
                  idleAlliesByCell.computeIfAbsent(key, k -> new ArrayList<>()).add(mob);
                  globalIdleAllies.add(mob);
               }
            }
         } else {
            data.enemyThreat += t;
         }
      }

      if (!cells.isEmpty() && !globalIdleAllies.isEmpty()) {
         List<Deficit> deficits = new ArrayList<>();

         for (Entry<Cell, CellData> entry : cells.entrySet()) {
            Cell cell = entry.getKey();
            CellData data = entry.getValue();
            if (!(data.enemyThreat <= 0.0F)) {
               float needed = 0.8F * data.enemyThreat - data.allyThreat;
               if (needed > 0.5F) {
                  double centerX = (double)(cell.cx * 16) + 8.0;
                  double centerZ = (double)(cell.cz * 16) + 8.0;
                  double dist = this.distanceToSqr(centerX, this.getY(), centerZ);
                  double prio = (double)needed * 10000.0 / (1.0 + dist);
                  deficits.add(new Deficit(cell, needed, prio));
               }
            }
         }

         if (!deficits.isEmpty()) {
            deficits.sort((a, b) -> Double.compare(b.priority, a.priority));
            int teleports = 0;

            for (Deficit def : deficits) {
               if (teleports >= 8) {
                  break;
               }

               double destX = (double)(def.cell.cx * 16) + 8.5;
               double destZ = (double)(def.cell.cz * 16) + 8.5;
               double destY = this.findSurfaceY(server, destX, this.getY(), destZ);
               float remaining = def.need;
               List<Mob> pool = new ArrayList<>(idleAlliesByCell.getOrDefault(def.cell, List.of()));
               if (pool.isEmpty()) {
                  pool = globalIdleAllies.stream()
                     .sorted(Comparator.comparingDouble(m -> m.distanceToSqr(destX, m.getY(), destZ)))
                     .collect(Collectors.toCollection(ArrayList::new));
               }

               for (int i = 0; i < pool.size() && teleports < 8 && remaining > 0.0F; i++) {
                  Mob unit = pool.get(i);
                  if (unit.isAlive() && this.isTeleportEligible(unit, now)) {
                     float unitT = this.threatOf(unit);
                     if (unitT <= 0.0F) {
                        unitT = 1.0F;
                     }

                     double ox = destX + (server.random.nextDouble() - 0.5) * 6.0;
                     double oz = destZ + (server.random.nextDouble() - 0.5) * 6.0;
                     double oy = this.findSurfaceY(server, ox, destY, oz);
                     if (unit.getTarget() == null) {
                        if (unit.startRiding(null)) {
                           unit.stopRiding();
                        }

                        unit.getNavigation().stop();
                        server.sendParticles(ParticleTypes.PORTAL, unit.getX(), unit.getY() + 0.5, unit.getZ(), 12, 0.5, 0.5, 0.5, 0.2);
                        unit.teleportTo(ox, oy, oz);
                        server.sendParticles(ParticleTypes.PORTAL, ox, oy + 0.5, oz, 12, 0.5, 0.5, 0.5, 0.2);
                        unit.getPersistentData().putLong("dulling_warp_cd", now + 600L);
                        teleports++;
                        remaining -= unitT;
                        globalIdleAllies.remove(unit);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isDull(Entity e) {
      if (e == null) {
         return false;
      } else if (e.getTags().contains("dull")) {
         return true;
      } else {
         if (e instanceof LivingEntity le) {
            try {
               AttributeInstance inst = le.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
               if (inst != null && inst.getValue() > 0.0) {
                  return true;
               }
            } catch (Throwable var4) {
            }
         }

         return false;
      }
   }

   private boolean isExcludedDullingType(Entity e) {
      return DullingEntityTypeTags.isSpecial(e);
   }

   private boolean isTeleportEligible(Mob mob, long now) {
      if (!this.isDull(mob)) {
         return false;
      } else if (this.isExcludedDullingType(mob)) {
         return false;
      } else if (mob.isPassenger() || mob.isVehicle()) {
         return false;
      } else if (mob.getTarget() != null) {
         return false;
      } else if (mob.getNavigation() != null && mob.getNavigation().isInProgress()) {
         return false;
      } else {
         long cd = mob.getPersistentData().getLong("dulling_warp_cd");
         return cd <= now;
      }
   }

   private float threatOf(LivingEntity e) {
      float hp = e.getMaxHealth();
      double dmg = 0.0;
      AttributeInstance inst = e.getAttributes() != null ? e.getAttributes().getInstance(Attributes.ATTACK_DAMAGE) : null;
      if (inst != null) {
         dmg = inst.getValue();
      }

      return (float)((double)hp + 10.0 * Math.max(0.0, dmg));
   }

   private double findSurfaceY(ServerLevel server, double x, double baseY, double z) {
      int ix = (int)Math.floor(x);
      int iz = (int)Math.floor(z);
      int hm = server.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, ix, iz);
      if (hm <= server.getMinBuildHeight()) {
         hm = (int)Math.max((double)(server.getMinBuildHeight() + 1), baseY);
      }

      return (double)hm + 0.1;
   }

   protected void tickDeath() {
      this.deathTime++;
      if (this.deathTime == 20) {
         this.remove(RemovalReason.KILLED);
         this.dropExperience();
      }
   }

   public EntityDimensions getDimensions(Pose pose) {
      return super.getDimensions(pose).scale(1.0F);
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

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }

   public static void init() {
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.0);
      builder = builder.add(Attributes.MAX_HEALTH, 100.0);
      builder = builder.add(Attributes.ARMOR, 4.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 0.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      return builder.add(Attributes.KNOCKBACK_RESISTANCE, 100.0);
   }
}
