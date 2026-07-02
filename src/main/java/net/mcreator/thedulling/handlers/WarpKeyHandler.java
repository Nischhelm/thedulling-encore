package net.mcreator.thedulling.handlers;

import net.mcreator.thedulling.item.WarpKeyItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public class WarpKeyHandler {
   private static final int COOLDOWN_TICKS = 100;

   @SubscribeEvent
   public static void onLeftClickBlock(LeftClickBlock e) {
      if (e.getEntity() instanceof ServerPlayer sp) {
         ItemStack held = sp.getMainHandItem();
         if (held.getItem() instanceof WarpKeyItem) {
            if (WarpKeyItem.tryBlink(sp)) {
               sp.getCooldowns().addCooldown(held.getItem(), 100);
               sp.swing(e.getHand(), true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onAttackEntity(AttackEntityEvent e) {
      if (e.getEntity() instanceof ServerPlayer sp) {
         ItemStack held = sp.getMainHandItem();
         if (held.getItem() instanceof WarpKeyItem) {
            if (WarpKeyItem.tryBlink(sp)) {
               sp.getCooldowns().addCooldown(held.getItem(), 100);
            }
         }
      }
   }
}
