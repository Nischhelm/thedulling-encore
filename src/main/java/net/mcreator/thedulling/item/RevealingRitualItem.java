package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.block.RitualCoreBlock;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class RevealingRitualItem extends Item {
   public RevealingRitualItem() {
      super(new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.revealing_ritual.description_0"));
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else if (!(level instanceof ServerLevel sl)) {
         return InteractionResult.PASS;
      } else {
         Player player = ctx.getPlayer();
         if (player == null) {
            return InteractionResult.PASS;
         } else {
            BlockPos corePos = ctx.getClickedPos();
            BlockState coreState = level.getBlockState(corePos);
            if (!(coreState.getBlock() instanceof RitualCoreBlock)) {
               return InteractionResult.PASS;
            } else if (coreState.hasProperty(RitualCoreBlock.RITUALREADY) && (Boolean)coreState.getValue(RitualCoreBlock.RITUALREADY)) {
               BlockPos sacrificePos = corePos.above();
               BlockState sacrificeState = level.getBlockState(sacrificePos);
               if (!sacrificeState.is((Block)ThedullingModBlocks.REVEALING_SACRIFICE.get())) {
                  return InteractionResult.PASS;
               } else {
                  ItemStack stack = ctx.getItemInHand();
                  if (!player.getAbilities().instabuild) {
                     stack.shrink(1);
                  }

                  level.destroyBlock(sacrificePos, false);
                  LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(sl);
                  if (bolt != null) {
                     bolt.moveTo((double)corePos.getX() + 0.5, (double)corePos.getY() + 1.0, (double)corePos.getZ() + 0.5);
                     sl.addFreshEntity(bolt);
                  }

                  double r = 64.0;
                  AABB box = new AABB(player.blockPosition()).inflate(r);

                  for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box, ent -> ent.isAlive() && !(ent instanceof Player))) {
                     e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 3600, 0, false, true));
                  }

                  player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600, 0, false, true));
                  return InteractionResult.CONSUME;
               }
            } else {
               return InteractionResult.PASS;
            }
         }
      }
   }
}
