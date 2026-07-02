package net.mcreator.thedulling.block;

import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModFluids;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

public class DullfireBlock extends Block implements LiquidBlockContainer {
   public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
   public static final BooleanProperty DULLGELLOGGED = BooleanProperty.create("dullgellogged");
   private static final TagKey<EntityType<?>> DULL_ENTITY_TYPES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "dull"));
   private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);
   private static final ResourceLocation PREACHING_LEGS_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "preaching_leggings");

   public DullfireBlock() {
      super(Properties.of().sound(SoundType.EMPTY).instabreak().noCollission().lightLevel(s -> 10).noOcclusion());
      this.registerDefaultState((BlockState)((BlockState)((BlockState)this.stateDefinition.any()).setValue(WATERLOGGED, false)).setValue(DULLGELLOGGED, false));
   }

   private static boolean isDullgelFluid(Fluid fluid) {
      ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
      return id != null && "thedulling".equals(id.getNamespace()) && id.getPath().contains("dullgel");
   }

   private static boolean isDullfireAlly(LivingEntity living) {
      AttributeInstance dullInst = living.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
      boolean isDull = dullInst != null && dullInst.getValue() > 0.0;
      if (isDull) {
         return true;
      } else {
         if (living instanceof Player) {
            ItemStack legs = living.getItemBySlot(EquipmentSlot.LEGS);
            if (!legs.isEmpty()) {
               Item preachingLegs = (Item)ForgeRegistries.ITEMS.getValue(PREACHING_LEGS_ID);
               return preachingLegs != null && legs.getItem() == preachingLegs;
            }
         }

         return false;
      }
   }

   private static BlockState containedFluidLegacyBlock(BlockState state) {
      if (!(Boolean)state.getValue(WATERLOGGED)) {
         return Blocks.AIR.defaultBlockState();
      } else if ((Boolean)state.getValue(DULLGELLOGGED)) {
         FluidState fs = ((FlowingFluid)ThedullingModFluids.DULLGEL.get()).defaultFluidState();
         return fs.createLegacyBlock();
      } else {
         return Blocks.WATER.defaultBlockState();
      }
   }

   public boolean canBeReplaced(BlockState state, Fluid fluid) {
      return fluid != Fluids.WATER && !isDullgelFluid(fluid) ? super.canBeReplaced(state, fluid) : false;
   }

   public BlockState getStateForPlacement(BlockPlaceContext ctx) {
      FluidState fs = ctx.getLevel().getFluidState(ctx.getClickedPos());
      boolean inWater = fs.getType() == Fluids.WATER;
      boolean inDullgel = isDullgelFluid(fs.getType());
      if (inWater) {
         return (BlockState)((BlockState)this.defaultBlockState().setValue(WATERLOGGED, true)).setValue(DULLGELLOGGED, false);
      } else {
         return inDullgel
            ? (BlockState)((BlockState)this.defaultBlockState().setValue(WATERLOGGED, true)).setValue(DULLGELLOGGED, true)
            : this.defaultBlockState();
      }
   }

   public FluidState getFluidState(BlockState state) {
      if (!(Boolean)state.getValue(WATERLOGGED)) {
         return super.getFluidState(state);
      } else {
         return state.getValue(DULLGELLOGGED) ? ((FlowingFluid)ThedullingModFluids.DULLGEL.get()).getSource(false) : Fluids.WATER.getSource(false);
      }
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{WATERLOGGED, DULLGELLOGGED});
   }

   public boolean canPlaceLiquid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
      return state.getValue(WATERLOGGED) ? false : fluid == Fluids.WATER || isDullgelFluid(fluid);
   }

   public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
      if ((Boolean)state.getValue(WATERLOGGED)) {
         return false;
      } else {
         Fluid f = fluidState.getType();
         if (f != Fluids.WATER && !isDullgelFluid(f)) {
            return false;
         } else {
            boolean dullgel = isDullgelFluid(f);
            level.setBlock(pos, (BlockState)((BlockState)state.setValue(WATERLOGGED, true)).setValue(DULLGELLOGGED, dullgel), 3);
            level.scheduleTick(pos, f, f.getTickDelay(level));
            return true;
         }
      }
   }

   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      BlockPos belowPos = pos.below();
      BlockState below = level.getBlockState(belowPos);
      return below.isFaceSturdy(level, belowPos, Direction.UP);
   }

   public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
      if (!(Boolean)state.getValue(WATERLOGGED)) {
         FluidState here = level.getFluidState(pos);
         Fluid f = here.getType();
         if (f == Fluids.WATER) {
            state = (BlockState)((BlockState)state.setValue(WATERLOGGED, true)).setValue(DULLGELLOGGED, false);
         } else if (isDullgelFluid(f)) {
            state = (BlockState)((BlockState)state.setValue(WATERLOGGED, true)).setValue(DULLGELLOGGED, true);
         }
      }

      if ((Boolean)state.getValue(WATERLOGGED)) {
         Fluid f = state.getFluidState().getType();
         level.scheduleTick(pos, f, f.getTickDelay(level));
      }

      if (dir == Direction.DOWN) {
         BlockPos belowPos = pos.below();
         BlockState below = level.getBlockState(belowPos);
         if (!below.isFaceSturdy(level, belowPos, Direction.UP)) {
            return containedFluidLegacyBlock(state);
         }

         if (!below.is((Block)ThedullingModBlocks.DARKSLATE.get()) && level instanceof ServerLevel sl) {
            int delay = 40 + sl.getRandom().nextInt(41);
            sl.scheduleTick(pos, this, delay);
         }
      }

      return state;
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
      return SHAPE;
   }

   public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
      if (!level.isClientSide) {
         if (entity instanceof LivingEntity living) {
            if (isDullfireAlly(living)) {
               living.clearFire();
               living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0, true, true, true));
            } else {
               living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, true, true, true));
               if (!entity.fireImmune()) {
                  entity.hurt(level.damageSources().inFire(), 1.0F);
                  entity.setSecondsOnFire(2);
               }
            }
         }
      }
   }

   public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
      if (rand.nextInt(60) == 0) {
         int count = 1 + rand.nextInt(2);

         for (int i = 0; i < count; i++) {
            double x = (double)pos.getX() + 0.2 + rand.nextDouble() * 0.6;
            double y = (double)pos.getY() + 0.05 + rand.nextDouble() * 0.25;
            double z = (double)pos.getZ() + 0.2 + rand.nextDouble() * 0.6;
            double vx = (rand.nextDouble() - 0.5) * 0.01;
            double vy = 0.01 + rand.nextDouble() * 0.01;
            double vz = (rand.nextDouble() - 0.5) * 0.01;
            level.addParticle((ParticleOptions)ThedullingModParticleTypes.EYE.get(), x, y, z, vx, vy, vz);
         }
      }
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rand) {
      BlockPos belowPos = pos.below();
      BlockState below = level.getBlockState(belowPos);
      if (!below.isFaceSturdy(level, belowPos, Direction.UP)) {
         level.setBlock(pos, containedFluidLegacyBlock(state), 3);
      } else {
         if (!below.is((Block)ThedullingModBlocks.DARKSLATE.get())) {
            level.setBlock(pos, containedFluidLegacyBlock(state), 3);
         }
      }
   }

   public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
      super.onPlace(state, level, pos, oldState, isMoving);
      if (!level.isClientSide) {
         BlockPos belowPos = pos.below();
         BlockState below = level.getBlockState(belowPos);
         if (!below.isFaceSturdy(level, belowPos, Direction.UP)) {
            level.setBlock(pos, containedFluidLegacyBlock(state), 3);
         } else {
            if ((Boolean)state.getValue(WATERLOGGED)) {
               Fluid f = state.getFluidState().getType();
               level.scheduleTick(pos, f, f.getTickDelay(level));
            }

            if (!below.is((Block)ThedullingModBlocks.DARKSLATE.get())) {
               int delay = 40 + level.getRandom().nextInt(41);
               level.scheduleTick(pos, this, delay);
            }
         }
      }
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }
}
