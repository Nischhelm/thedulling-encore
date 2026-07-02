package net.mcreator.thedulling.item;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.TimeReverseManager;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class BrandofchronosItem extends Item {
   private static final ArrayList<BrandofchronosItem.PendingStart> PENDING_STARTS = new ArrayList<>();

   public BrandofchronosItem() {
      super(new Properties().durability(50).fireResistant().rarity(Rarity.RARE));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide()) {
         return InteractionResultHolder.success(stack);
      } else if (player instanceof ServerPlayer serverPlayer) {
         if (TimeReverseManager.isReversing(serverPlayer)) {
            return InteractionResultHolder.fail(stack);
         } else if (TimeReverseManager.isTimerActive(serverPlayer)) {
            boolean stopped = TimeReverseManager.forceStop(serverPlayer);
            if (stopped) {
               damageBrand(stack, serverPlayer, hand);
               player.getCooldowns().addCooldown(this, 5);
               return InteractionResultHolder.consume(stack);
            } else {
               return InteractionResultHolder.fail(stack);
            }
         } else if (TimeReverseManager.isActive(serverPlayer)) {
            return InteractionResultHolder.fail(stack);
         } else if (hasPendingStart(serverPlayer.getUUID())) {
            return InteractionResultHolder.fail(stack);
         } else {
            damageBrand(stack, serverPlayer, hand);
            PENDING_STARTS.add(new BrandofchronosItem.PendingStart(serverPlayer.getUUID(), 1));
            player.getCooldowns().addCooldown(this, 5);
            return InteractionResultHolder.consume(stack);
         }
      } else {
         return InteractionResultHolder.fail(stack);
      }
   }

   private static void damageBrand(ItemStack stack, ServerPlayer player, InteractionHand hand) {
      stack.hurtAndBreak(1, player, brokenPlayer -> brokenPlayer.broadcastBreakEvent(hand));
   }

   private static boolean hasPendingStart(UUID playerUuid) {
      for (BrandofchronosItem.PendingStart pending : PENDING_STARTS) {
         if (pending.playerUuid.equals(playerUuid)) {
            return true;
         }
      }

      return false;
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!PENDING_STARTS.isEmpty()) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) {
               PENDING_STARTS.clear();
            } else {
               Iterator<BrandofchronosItem.PendingStart> iterator = PENDING_STARTS.iterator();

               while (iterator.hasNext()) {
                  BrandofchronosItem.PendingStart pending = iterator.next();
                  pending.ticksRemaining--;
                  if (pending.ticksRemaining <= 0) {
                     ServerPlayer player = server.getPlayerList().getPlayer(pending.playerUuid);
                     if (player != null && player.isAlive() && !TimeReverseManager.isActive(player)) {
                        TimeReverseManager.startTimer(player);
                     }

                     iterator.remove();
                  }
               }
            }
         }
      }
   }

   public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
      return repairCandidate.is((Item)ThedullingModItems.KER_METAL.get());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.brandofchronos.description_0"));
   }

   private static final class PendingStart {
      private final UUID playerUuid;
      private int ticksRemaining;

      private PendingStart(UUID playerUuid, int ticksRemaining) {
         this.playerUuid = playerUuid;
         this.ticksRemaining = ticksRemaining;
      }
   }
}
