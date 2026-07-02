package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.entity.WarbleEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.BlockState;

public class LivingMusicDiscItem extends Item {
   public LivingMusicDiscItem() {
      super(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.living_music_disc.description_0"));
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      BlockPos pos = ctx.getClickedPos();
      BlockState state = level.getBlockState(pos);
      Block block = state.getBlock();
      if (!(block instanceof JukeboxBlock)) {
         return super.useOn(ctx);
      } else if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         Player player = ctx.getPlayer();
         ItemStack held = ctx.getItemInHand();
         level.destroyBlock(pos, true);
         if (player == null || !player.getAbilities().instabuild) {
            held.shrink(1);
         }

         if (level instanceof ServerLevel serverLevel) {
            EntityType<?> type = (EntityType<?>)ThedullingModEntities.WARBLE.get();
            Entity e = type.create(serverLevel);
            if (e != null) {
               e.moveTo((double)pos.getX() + 0.5, (double)pos.getY() + 0.05, (double)pos.getZ() + 0.5, serverLevel.random.nextFloat() * 360.0F, 0.0F);
               serverLevel.addFreshEntity(e);
            }
         }

         return InteractionResult.CONSUME;
      }
   }

   public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
      Level level = target.level();
      if (!(target instanceof WarbleEntity)) {
         return super.interactLivingEntity(stack, player, target, hand);
      } else if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         if (!player.getAbilities().instabuild) {
            stack.shrink(1);
         }

         if (level instanceof ServerLevel serverLevel) {
            EntityType<WarbleEntity> type = (EntityType<WarbleEntity>)ThedullingModEntities.WARBLE.get();
            WarbleEntity e = (WarbleEntity)type.create(serverLevel);
            if (e != null) {
               double ox = (serverLevel.random.nextDouble() - 0.5) * 0.4;
               double oz = (serverLevel.random.nextDouble() - 0.5) * 0.4;
               e.moveTo(target.getX() + ox, target.getY(), target.getZ() + oz, serverLevel.random.nextFloat() * 360.0F, 0.0F);
               serverLevel.addFreshEntity(e);
            }
         }

         return InteractionResult.CONSUME;
      }
   }
}
