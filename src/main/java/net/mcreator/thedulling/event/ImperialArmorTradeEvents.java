package net.mcreator.thedulling.event;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.item.ImperialArmorItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ImperialArmorTradeEvents {
   private static final Map<UUID, ImperialArmorTradeEvents.TradeState> STATES = new HashMap<>();

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide()) {
            if (player instanceof ServerPlayer serverPlayer) {
               ImperialArmorTradeEvents.TradeState state = STATES.computeIfAbsent(player.getUUID(), id -> new ImperialArmorTradeEvents.TradeState());
               MerchantMenu currentMenu = player.containerMenu instanceof MerchantMenu mm ? mm : null;
               if (state.menu != null && state.menu != currentMenu) {
                  restoreOriginalOffers(state);
                  clearStateIfIdle(player.getUUID(), state);
               }

               if (currentMenu == null) {
                  clearStateIfIdle(player.getUUID(), state);
               } else if (state.menu != currentMenu) {
                  MerchantOffers liveOffers = currentMenu.getOffers();
                  if (liveOffers != null) {
                     state.menu = currentMenu;
                     state.originalOffers = copyOffers(liveOffers);
                     state.liveOffers = liveOffers;
                     state.appliedDiscount = -ImperialArmorItem.getImperialPieces(player);
                     if (state.appliedDiscount != 0) {
                        applyDiscountDelta(liveOffers, state.appliedDiscount);
                        syncOffers(serverPlayer, currentMenu, liveOffers);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLoggedOut(PlayerLoggedOutEvent event) {
      Player player = event.getEntity();
      ImperialArmorTradeEvents.TradeState state = STATES.remove(player.getUUID());
      if (state != null) {
         restoreOriginalOffers(state);
      }
   }

   private static MerchantOffers copyOffers(MerchantOffers offers) {
      return offers == null ? null : new MerchantOffers(offers.createTag());
   }

   private static void applyDiscountDelta(MerchantOffers offers, int delta) {
      if (offers != null && delta != 0) {
         for (MerchantOffer offer : offers) {
            offer.addToSpecialPriceDiff(delta);
         }
      }
   }

   private static void restoreOriginalOffers(ImperialArmorTradeEvents.TradeState state) {
      if (state.menu != null && state.originalOffers != null) {
         MerchantOffers current = state.menu.getOffers();
         if (current != null) {
            current.clear();
            current.addAll(copyOffers(state.originalOffers));
         }

         state.menu = null;
         state.originalOffers = null;
         state.liveOffers = null;
         state.appliedDiscount = 0;
      }
   }

   private static void syncOffers(ServerPlayer player, MerchantMenu menu, MerchantOffers offers) {
      player.sendMerchantOffers(menu.containerId, offers, menu.getTraderLevel(), menu.getTraderXp(), menu.showProgressBar(), menu.canRestock());
   }

   private static void clearStateIfIdle(UUID playerId, ImperialArmorTradeEvents.TradeState state) {
      if (state.menu == null && state.originalOffers == null && state.liveOffers == null && state.appliedDiscount == 0) {
         STATES.remove(playerId);
      }
   }

   private static final class TradeState {
      MerchantMenu menu;
      MerchantOffers originalOffers;
      MerchantOffers liveOffers;
      int appliedDiscount;
   }
}
