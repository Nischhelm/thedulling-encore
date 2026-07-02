package net.mcreator.thedulling;

import java.util.HashSet;
import java.util.Set;
import net.mcreator.thedulling.entity.KerEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.network.KerAttackVfxS2CPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public final class KerAttackUtil {
   private static final ResourceKey<DamageType> PLASMA_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "plasma_damage"));
   private static final TagKey<EntityType<?>> STONY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "angelimmune"));

   private KerAttackUtil() {
   }

   public static void sendVfx(KerAttackVfxS2CPacket packet) {
      if (DullingNetwork.CHANNEL != null) {
         DullingNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), packet);
      }
   }

   public static DamageSource plasmaDamage(ServerLevel level, Entity attacker) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PLASMA_DAMAGE), attacker);
   }

   public static boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (entity instanceof KerEntity) {
         return true;
      } else {
         if (entity instanceof Mob mob && VeilMindControl.isVeiled(mob)) {
            return true;
         }

         return entity.getAttributes() != null
               && ThedullingModAttributes.DULL != null
               && ThedullingModAttributes.DULL.get() != null
               && entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0
            : false;
      }
   }

   public static void lanceImpact(ServerLevel level, Entity owner, Vec3 pos, float explosionPower, boolean lightning) {
      level.explode(owner, pos.x, pos.y, pos.z, explosionPower, ExplosionInteraction.MOB);
      SoundEvent impact = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "impact"));
      if (impact != null) {
         level.playSound(null, pos.x, pos.y, pos.z, impact, owner.getSoundSource(), 1.35F, 0.9F + level.random.nextFloat() * 0.2F);
      }

      level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, explosionPower >= 2.0F ? 10 : 5, 0.35, 0.35, 0.35, 0.03);
      if (lightning) {
         LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
         if (bolt != null) {
            bolt.moveTo(pos.x, pos.y, pos.z);
            level.addFreshEntity(bolt);
         }
      }

      damageNearby(level, owner, pos, explosionPower >= 2.0F ? 2.25 : 1.55, 10.0F);
   }

   public static void damageNearby(ServerLevel level, Entity owner, Vec3 pos, double radius, float damage) {
      AABB box = new AABB(pos.x - radius, pos.y - radius, pos.z - radius, pos.x + radius, pos.y + radius, pos.z + radius);
      DamageSource source = plasmaDamage(level, owner);

      for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != null && e.isAlive())) {
         if (entity != owner && !entity.getType().is(STONY_TAG) && !isDullAlly(entity)) {
            entity.hurt(source, damage);
         }
      }
   }

   public static void applyBeamDamage(ServerLevel level, Entity owner, Vec3 start, Vec3 end, double radius, float damage, boolean fire, boolean explodeTip) {
      DamageSource source = plasmaDamage(level, owner);
      Vec3 delta = end.subtract(start);
      double length = delta.length();
      if (!(length <= 0.01)) {
         Vec3 dir = delta.normalize();
         Set<Integer> hitEntities = new HashSet<>();

         for (double d = 0.0; d <= length; d += 0.75) {
            Vec3 p = start.add(dir.scale(d));
            AABB box = new AABB(p.x - radius, p.y - radius, p.z - radius, p.x + radius, p.y + radius, p.z + radius);

            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != null && e.isAlive())) {
               if (entity != owner && !hitEntities.contains(entity.getId()) && !entity.getType().is(STONY_TAG) && !isDullAlly(entity)) {
                  entity.hurt(source, damage);
                  if (fire) {
                     entity.setSecondsOnFire(4);
                  }

                  hitEntities.add(entity.getId());
               }
            }

            if (fire && d % 2.25 < 0.75) {
               igniteAt(level, BlockPos.containing(p));
            }
         }

         if (explodeTip) {
            Vec3 tip = traceBeamTip(level, owner, start, end);
            level.explode(owner, tip.x, tip.y, tip.z, 2.0F, ExplosionInteraction.MOB);
         }
      }
   }

   public static Vec3 traceBeamTip(ServerLevel level, Entity owner, Vec3 start, Vec3 end) {
      BlockHitResult hit = level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, owner));
      return hit.getType() == Type.BLOCK ? hit.getLocation() : end;
   }

   private static void igniteAt(ServerLevel level, BlockPos pos) {
      BlockPos firePos = pos;
      if (!level.getBlockState(pos).isAir()) {
         firePos = pos.relative(level.random.nextBoolean() ? Direction.UP : Direction.NORTH);
      }

      if (level.getBlockState(firePos).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(level, firePos)) {
         level.setBlock(firePos, Blocks.FIRE.defaultBlockState(), 3);
      }
   }
}
