package net.mcreator.thedulling.world;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.item.VerglasteelArmorItem;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class VerglasteelSetBonusHandler {
   private static final UUID VERGLASTEEL_SET_WARMTH_UUID = UUID.fromString("7b8e7fd2-0b7a-4b67-9f9a-555555555555");
   private static final AttributeModifier VERGLASTEEL_SET_WARMTH = new AttributeModifier(
      VERGLASTEEL_SET_WARMTH_UUID, "Verglasteel set warmth bonus", 1.0, Operation.ADDITION
   );

   private static boolean hasFullVerglasteel(Player p) {
      int count = 0;

      for (ItemStack stack : p.getArmorSlots()) {
         if (stack.getItem() instanceof VerglasteelArmorItem) {
            count++;
         }
      }

      return count >= 4;
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (!event.player.level().isClientSide) {
            Player p = event.player;
            AttributeInstance inst = p.getAttribute((Attribute)ThedullingModAttributes.WARMTH.get());
            if (inst != null) {
               boolean full = hasFullVerglasteel(p);
               boolean hasMod = inst.getModifier(VERGLASTEEL_SET_WARMTH_UUID) != null;
               if (full && !hasMod) {
                  inst.addTransientModifier(VERGLASTEEL_SET_WARMTH);
               } else if (!full && hasMod) {
                  inst.removeModifier(VERGLASTEEL_SET_WARMTH_UUID);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide) {
         if (event.getEntity() instanceof Player victim) {
            if (hasFullVerglasteel(victim)) {
               DamageSource src = event.getSource();
               if (src.getEntity() != null) {
                  if (src.getDirectEntity() == src.getEntity()) {
                     if (src.getEntity() instanceof LivingEntity attacker) {
                        attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1, false, true, true));
                     }
                  }
               }
            }
         }
      }
   }
}
