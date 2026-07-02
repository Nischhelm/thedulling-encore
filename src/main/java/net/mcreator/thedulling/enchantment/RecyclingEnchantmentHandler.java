package net.mcreator.thedulling.enchantment;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber
public class RecyclingEnchantmentHandler {
   @SubscribeEvent
   public static void onBlockBreak(BreakEvent event) {
      if (event.getLevel() instanceof ServerLevel level) {
         Player player = event.getPlayer();
         if (player != null && !player.isCreative()) {
            BlockPos pos = event.getPos();
            BlockState state = event.getState();
            Block block = state.getBlock();
            boolean isTarget = block == Blocks.ANDESITE || block == Blocks.DIORITE || block == Blocks.GRANITE;
            if (isTarget) {
               ItemStack held = player.getMainHandItem();
               if (held.getItem() instanceof PickaxeItem) {
                  int recyclingLevel = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.RECYCLING.get(), held);
                  if (recyclingLevel > 0) {
                     boolean hasSilkTouch = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, held) > 0;
                     Block dropBlock = hasSilkTouch ? Blocks.STONE : Blocks.COBBLESTONE;
                     level.removeBlock(pos, false);
                     Block.popResource(level, pos, new ItemStack(dropBlock));
                     event.setExpToDrop(0);
                  }
               }
            }
         }
      }
   }
}
