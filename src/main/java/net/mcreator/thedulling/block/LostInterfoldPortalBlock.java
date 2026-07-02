package net.mcreator.thedulling.block;

import java.util.Optional;
import net.mcreator.thedulling.world.teleporter.LostInterfoldPortalShape;
import net.mcreator.thedulling.world.teleporter.LostInterfoldTeleporter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.registries.ForgeRegistries;

public class LostInterfoldPortalBlock extends NetherPortalBlock {
   public LostInterfoldPortalBlock() {
      super(
         Properties.of().noCollission().randomTicks().pushReaction(PushReaction.BLOCK).strength(-1.0F).sound(SoundType.GLASS).lightLevel(s -> 0).noLootTable()
      );
   }

   public void randomTick(BlockState blockstate, ServerLevel world, BlockPos pos, RandomSource random) {
   }

   public static void portalSpawn(Level world, BlockPos pos) {
      Optional<LostInterfoldPortalShape> optional = LostInterfoldPortalShape.findEmptyPortalShape(world, pos, Axis.X);
      if (optional.isPresent()) {
         optional.get().createPortalBlocks();
      }
   }

   public BlockState updateShape(BlockState p_54928_, Direction p_54929_, BlockState p_54930_, LevelAccessor p_54931_, BlockPos p_54932_, BlockPos p_54933_) {
      Axis direction$axis = p_54929_.getAxis();
      Axis direction$axis1 = (Axis)p_54928_.getValue(AXIS);
      boolean flag = direction$axis1 != direction$axis && direction$axis.isHorizontal();
      return !flag && !p_54930_.is(this) && !new LostInterfoldPortalShape(p_54931_, p_54932_, direction$axis1).isComplete()
         ? Blocks.AIR.defaultBlockState()
         : super.updateShape(p_54928_, p_54929_, p_54930_, p_54931_, p_54932_, p_54933_);
   }

   @OnlyIn(Dist.CLIENT)
   public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
      for (int i = 0; i < 4; i++) {
         double px = (double)((float)pos.getX() + random.nextFloat());
         double py = (double)((float)pos.getY() + random.nextFloat());
         double pz = (double)((float)pos.getZ() + random.nextFloat());
         double vx = ((double)random.nextFloat() - 0.5) / 2.0;
         double vy = ((double)random.nextFloat() - 0.5) / 2.0;
         double vz = ((double)random.nextFloat() - 0.5) / 2.0;
         int j = random.nextInt(4) - 1;
         if (world.getBlockState(pos.west()).getBlock() != this && world.getBlockState(pos.east()).getBlock() != this) {
            px = (double)pos.getX() + 0.5 + 0.25 * (double)j;
            vx = (double)(random.nextFloat() * 2.0F * (float)j);
         } else {
            pz = (double)pos.getZ() + 0.5 + 0.25 * (double)j;
            vz = (double)(random.nextFloat() * 2.0F * (float)j);
         }

         world.addParticle(ParticleTypes.PORTAL, px, py, pz, vx, vy, vz);
      }

      if (random.nextInt(110) == 0) {
         world.playSound(
            null,
            (double)pos.getX() + 0.5,
            (double)pos.getY() + 0.5,
            (double)pos.getZ() + 0.5,
            (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft","block.portal.ambient")),
            SoundSource.BLOCKS,
            0.5F,
            random.nextFloat() * 0.4F + 0.8F
         );
      }
   }

   public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity) {
      if (entity.canChangeDimensions() && !entity.level().isClientSide()) {
         if (entity.isOnPortalCooldown()) {
            entity.setPortalCooldown();
         } else if (entity.level().dimension() != ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "lost_interfold"))) {
            entity.setPortalCooldown();
            this.teleportToDimension(entity, pos, ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "lost_interfold")));
         } else {
            entity.setPortalCooldown();
            this.teleportToDimension(entity, pos, Level.OVERWORLD);
         }
      }
   }

   private void teleportToDimension(Entity entity, BlockPos pos, ResourceKey<Level> destinationType) {
      entity.changeDimension(entity.getServer().getLevel(destinationType), new LostInterfoldTeleporter(entity.getServer().getLevel(destinationType), pos));
   }
}
