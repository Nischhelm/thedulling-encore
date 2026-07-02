package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class DullcapBlock extends FallingBlock {
   private static final String NBT_BOUNCE_MULT = "thedulling_dullcap_bounce_mult";
   private static final String NBT_LAST_BOUNCE_TICK = "thedulling_dullcap_bounce_time";
   private static final double BOUNCE_RAMP = 1.25;
   private static final long RESET_AFTER_TICKS = 40L;

   public DullcapBlock() {
      super(Properties.of().sound(SoundType.SHROOMLIGHT).strength(2.0F, 1.0F).lightLevel(s -> 9).noOcclusion().isRedstoneConductor((bs, br, bp) -> false));
   }

   public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
      return true;
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 0;
   }

   public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
      entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
      if (!level.isClientSide && fallDistance > 0.2F) {
         if (level instanceof ServerLevel sl) {
            sl.sendParticles(
               (SimpleParticleType)ThedullingModParticleTypes.WYRD_PARTICLE.get(),
               (double)pos.getX() + 0.5,
               (double)pos.getY() + 1.05,
               (double)pos.getZ() + 0.5,
               6,
               0.15,
               0.05,
               0.15,
               0.01
            );
         }

         SoundEvent boing = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "boing"));
         if (boing != null) {
            float pitch = 0.9F + level.random.nextFloat() * 0.2F;
            level.playSound(null, pos, boing, SoundSource.BLOCKS, 0.8F, pitch);
         }
      }
   }

   public void updateEntityAfterFallOn(BlockGetter getter, Entity entity) {
      Vec3 motion = entity.getDeltaMovement();
      if (motion.y < 0.0) {
         double mult = 1.0;
         if (getter instanceof Level level) {
            CompoundTag tag = entity.getPersistentData();
            long now = level.getGameTime();
            long last = tag.getLong("thedulling_dullcap_bounce_time");
            mult = tag.contains("thedulling_dullcap_bounce_mult") ? tag.getDouble("thedulling_dullcap_bounce_mult") : 1.0;
            if (mult < 1.0) {
               mult = 1.0;
            }

            if (last != 0L && now - last > 40L) {
               mult = 1.0;
            }

            tag.putLong("thedulling_dullcap_bounce_time", now);
            tag.putDouble("thedulling_dullcap_bounce_mult", mult * 1.25);
         }

         entity.setDeltaMovement(motion.x, -motion.y * mult, motion.z);
         entity.hasImpulse = true;
      } else {
         super.updateEntityAfterFallOn(getter, entity);
      }
   }
}
