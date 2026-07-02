package net.mcreator.thedulling.block;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;

public class CapstoneBlock extends Block {
   private static final ResourceKey<Level> LOST_INTERFOLD_DIM = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("thedulling", "lost_interfold"));
   private static final int SLOW_FALLING_TICKS = 400;

   public CapstoneBlock() {
      super(Properties.of().sound(SoundType.STONE).strength(9.0F).requiresCorrectToolForDrops());
   }

   public void appendHoverText(ItemStack itemstack, BlockGetter level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("block.thedulling.capstone.description_0"));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (player instanceof ServerPlayer sp) {
         ResourceKey<Level> currentKey = sp.level().dimension();
         ResourceKey<Level> targetKey = currentKey == LOST_INTERFOLD_DIM ? Level.OVERWORLD : LOST_INTERFOLD_DIM;
         ServerLevel target = sp.server.getLevel(targetKey);
         if (target == null) {
            return InteractionResult.SUCCESS;
         } else {
            double tx = sp.getX();
            double tz = sp.getZ();
            int y = Mth.clamp(200, target.getMinBuildHeight() + 2, target.getMaxBuildHeight() - 2);
            sp.teleportTo(target, tx, (double)y, tz, sp.getYRot(), sp.getXRot());
            sp.removeEffect(MobEffects.SLOW_FALLING);
            sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false, true));
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.SUCCESS;
      }
   }
}
