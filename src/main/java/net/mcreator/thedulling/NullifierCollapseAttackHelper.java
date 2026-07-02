package net.mcreator.thedulling;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.entity.NullifierCollapseVfxEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class NullifierCollapseAttackHelper {
   private static final double EFFECT_RADIUS = 3.0;
   private static final int EXPAND_TICKS = 30;
   private static final int IMPLODE_TICKS = 3;
   private static final int EXPLOSION_TRIGGER_TICK = 33;
   private static final int TOTAL_TICKS = 50;
   private static final ResourceKey<DamageType> NULL_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "null_damage"));
   private static final List<NullifierCollapseAttackHelper.Instance> ACTIVE = new LinkedList<>();

   private NullifierCollapseAttackHelper() {
   }

   public static void start(ServerLevel level, LivingEntity owner, Vec3 center) {
      start(level, owner, center, null);
   }

   public static void start(ServerLevel level, LivingEntity owner, Vec3 center, NullifierCollapseAttackHelper.ExplosionCallback callback) {
      if (level != null && center != null) {
         playCharge(level, owner, center);
         spawnVfx(level, owner, center);
         ACTIVE.add(new NullifierCollapseAttackHelper.Instance(level, owner, center, callback));
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE.isEmpty()) {
         Iterator<NullifierCollapseAttackHelper.Instance> iterator = ACTIVE.iterator();

         while (iterator.hasNext()) {
            NullifierCollapseAttackHelper.Instance instance = iterator.next();
            if (!instance.tick()) {
               iterator.remove();
            }
         }
      }
   }

   private static void playCharge(ServerLevel level, LivingEntity owner, Vec3 center) {
      SoundEvent charge = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowcharge"));
      if (charge != null) {
         float pitch = owner == null ? 1.0F : 0.92F + owner.getRandom().nextFloat() * 0.16F;
         level.playSound(null, center.x, center.y, center.z, charge, SoundSource.HOSTILE, 1.5F, pitch);
      }
   }

   private static void spawnVfx(ServerLevel level, LivingEntity owner, Vec3 center) {
      NullifierCollapseVfxEntity fx = new NullifierCollapseVfxEntity(
         (EntityType<NullifierCollapseVfxEntity>)ThedullingModEntities.NULLIFIER_COLLAPSE_VFX.get(), level
      );
      float yaw = owner == null ? 0.0F : owner.getYRot();
      float pitch = owner == null ? 0.0F : owner.getXRot();
      fx.moveTo(center.x, center.y, center.z, yaw, pitch);
      level.addFreshEntity(fx);
   }

   private static void detonate(ServerLevel level, LivingEntity owner, Vec3 center) {
      SoundEvent explosion = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "shadowexplosion"));
      if (explosion != null) {
         float pitch = owner == null ? 1.0F : 0.9F + owner.getRandom().nextFloat() * 0.2F;
         level.playSound(null, center.x, center.y, center.z, explosion, SoundSource.HOSTILE, 1.5F, pitch);
      }

      AABB area = new AABB(center.x - 3.0, center.y - 3.0, center.z - 3.0, center.x + 3.0, center.y + 3.0, center.z + 3.0);

      for (LivingEntity victim : level.getEntitiesOfClass(
         LivingEntity.class, area, entity -> isValidVictim(level, owner, entity) && entity.distanceToSqr(center) <= 9.0
      )) {
         if (victim.isAlive()) {
            boolean shouldErase = !(victim instanceof Player) && victim.getMaxHealth() <= 40.0F;
            if (shouldErase) {
               level.sendParticles(
                  ParticleTypes.SQUID_INK,
                  victim.getX(),
                  victim.getY() + (double)victim.getBbHeight() * 0.5,
                  victim.getZ(),
                  45,
                  Math.max(0.35, (double)victim.getBbWidth() * 0.45),
                  Math.max(0.35, (double)victim.getBbHeight() * 0.35),
                  Math.max(0.35, (double)victim.getBbWidth() * 0.45),
                  0.08
               );
               victim.discard();
            } else {
               victim.hurt(makeNullDamage(level, owner), 20.0F);
               MobEffect curse = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "tenebrous_curse"));
               if (curse != null) {
                  victim.addEffect(new MobEffectInstance(curse, 200, 0));
               }
            }
         }
      }
   }

   private static boolean isValidVictim(ServerLevel level, LivingEntity owner, LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (owner != null && entity == owner) {
         return false;
      } else if (!entity.isAlive()) {
         return false;
      } else if (entity instanceof ArmorStand) {
         return false;
      } else if (owner != null && entity.getType() == owner.getType()) {
         return false;
      } else if (NoTargetNamespaceData.isEntityBlocked(level, entity)) {
         return false;
      } else {
         if (entity instanceof Mob m && VeilMindControl.isVeiled(m)) {
            return false;
         }

         return entity.getAttributes() != null
               && ThedullingModAttributes.DULL != null
               && ThedullingModAttributes.DULL.get() != null
               && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() <= 0.0
            : true;
      }
   }

   private static DamageSource makeNullDamage(ServerLevel level, Entity owner) {
      return owner != null
         ? new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(NULL_DAMAGE), owner)
         : new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(NULL_DAMAGE));
   }

   @FunctionalInterface
   public interface ExplosionCallback {
      void onExplosion(ServerLevel var1, LivingEntity var2, Vec3 var3);
   }

   private static final class Instance {
      private final ServerLevel level;
      private final UUID ownerId;
      private final Vec3 center;
      private final NullifierCollapseAttackHelper.ExplosionCallback callback;
      private int tick = 0;
      private boolean didExplosion = false;

      private Instance(ServerLevel level, LivingEntity owner, Vec3 center, NullifierCollapseAttackHelper.ExplosionCallback callback) {
         this.level = level;
         this.ownerId = owner == null ? null : owner.getUUID();
         this.center = center;
         this.callback = callback;
      }

      private boolean tick() {
         this.tick++;
         if (!this.didExplosion && this.tick >= 33) {
            this.didExplosion = true;
            LivingEntity owner = this.getOwner();
            NullifierCollapseAttackHelper.detonate(this.level, owner, this.center);
            if (this.callback != null) {
               this.callback.onExplosion(this.level, owner, this.center);
            }
         }

         return this.tick < 50;
      }

      private LivingEntity getOwner() {
         if (this.ownerId == null) {
            return null;
         } else {
            return this.level.getEntity(this.ownerId) instanceof LivingEntity living ? living : null;
         }
      }
   }
}
