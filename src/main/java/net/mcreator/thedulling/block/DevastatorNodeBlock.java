package net.mcreator.thedulling.block;

import net.mcreator.thedulling.system.DevastatorNodeSummonSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;

public class DevastatorNodeBlock extends Block {
   public DevastatorNodeBlock() {
      super(Properties.of().sound(SoundType.STONE).strength(-1.0F, 3600000.0F));
   }

   public int getLightBlock(BlockState state, BlockGetter worldIn, BlockPos pos) {
      return 15;
   }

   public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (level instanceof ServerLevel sl) {
         if (player instanceof ServerPlayer sp) {
            ItemStack stack = sp.getItemInHand(hand);
            if (isCatalyst(stack)) {
               boolean started = DevastatorNodeSummonSystem.tryStart(sl, pos);
               if (started && !sp.getAbilities().instabuild) {
                  stack.shrink(1);
               }

               return InteractionResult.CONSUME;
            } else {
               sendHint(sp);
               return InteractionResult.CONSUME;
            }
         } else {
            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.CONSUME;
      }
   }

   public void attack(BlockState state, Level level, BlockPos pos, Player player) {
      if (!level.isClientSide) {
         if (player instanceof ServerPlayer sp) {
            sendHint(sp);
         }
      }
   }

   private static void sendHint(ServerPlayer sp) {
      sp.displayClientMessage(Component.literal("Use a Catalyst on this Node to summon the Devastator.").withStyle(ChatFormatting.YELLOW), false);
   }

   private static boolean isCatalyst(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Item catalyst = (Item)ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "catalyst"));
         return catalyst != null && stack.getItem() == catalyst;
      } else {
         return false;
      }
   }
}
