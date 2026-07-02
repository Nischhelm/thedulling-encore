package net.mcreator.thedulling.handlers;

import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.item.RodOfFlyingItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class RodOfFlyingHandler {
   private static final String NBT_COOLDOWN = "thedulling.RodOfFlyingCooldown";
   private static final String NBT_CONSUME_TICK = "thedulling.RodOfFlyingConsumeTick";
   private static final String NBT_GRANTED_MAYFLY = "thedulling.RodOfFlyingGrantedMayfly";
   private static final int CONSUME_PERIOD_TICKS = 100;
   private static final int DISABLE_COOLDOWN_TICKS = 600;

   @SubscribeEvent
   public static void onHurt(LivingHurtEvent e) {
      if (e.getEntity() instanceof ServerPlayer sp) {
         if (!sp.isCreative() && !sp.isSpectator()) {
            boolean holdingRod = isRodInOffhand(sp);
            boolean rodGrantedFlight = didRodGrantMayfly(sp);
            if (e.getAmount() >= 2.0F && (holdingRod || rodGrantedFlight)) {
               setCooldown(sp, 600);
               revokeRodFlight(sp);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.player instanceof ServerPlayer sp) {
            if (!sp.isCreative() && !sp.isSpectator()) {
               int cd = getCooldown(sp);
               if (cd > 0) {
                  setCooldown(sp, cd - 1);
                  revokeRodFlight(sp);
               } else {
                  boolean holdingRod = isRodInOffhand(sp);
                  if (!holdingRod) {
                     revokeRodFlight(sp);
                  } else {
                     if (!sp.getAbilities().mayfly) {
                        sp.getAbilities().mayfly = true;
                        sp.onUpdateAbilities();
                        setRodGrantedMayfly(sp, true);
                     }

                     if (sp.getAbilities().flying) {
                        int t = getConsumeTick(sp) + 1;
                        if (t >= 100) {
                           t = 0;
                           if (!ManaPlayerData.spendMana(sp, 1)) {
                              revokeRodFlight(sp);
                           }
                        }

                        setConsumeTick(sp, t);
                     } else {
                        setConsumeTick(sp, 0);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isRodInOffhand(Player p) {
      ItemStack off = p.getOffhandItem();
      return !off.isEmpty() && off.getItem() instanceof RodOfFlyingItem;
   }

   private static void revokeRodFlight(ServerPlayer sp) {
      if (didRodGrantMayfly(sp)) {
         if (sp.getAbilities().flying) {
            sp.getAbilities().flying = false;
         }

         if (sp.getAbilities().mayfly) {
            sp.getAbilities().mayfly = false;
         }

         sp.onUpdateAbilities();
         setRodGrantedMayfly(sp, false);
      }

      setConsumeTick(sp, 0);
   }

   private static int getCooldown(ServerPlayer sp) {
      return sp.getPersistentData().getInt("thedulling.RodOfFlyingCooldown");
   }

   private static void setCooldown(ServerPlayer sp, int ticks) {
      sp.getPersistentData().putInt("thedulling.RodOfFlyingCooldown", Math.max(0, ticks));
   }

   private static int getConsumeTick(ServerPlayer sp) {
      return sp.getPersistentData().getInt("thedulling.RodOfFlyingConsumeTick");
   }

   private static void setConsumeTick(ServerPlayer sp, int v) {
      sp.getPersistentData().putInt("thedulling.RodOfFlyingConsumeTick", Math.max(0, v));
   }

   private static boolean didRodGrantMayfly(ServerPlayer sp) {
      return sp.getPersistentData().getBoolean("thedulling.RodOfFlyingGrantedMayfly");
   }

   private static void setRodGrantedMayfly(ServerPlayer sp, boolean value) {
      sp.getPersistentData().putBoolean("thedulling.RodOfFlyingGrantedMayfly", value);
   }
}
