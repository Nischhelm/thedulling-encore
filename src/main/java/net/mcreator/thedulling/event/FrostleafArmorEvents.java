package net.mcreator.thedulling.event;

import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.mcreator.thedulling.item.FrostleafItem;
import net.mcreator.thedulling.world.LostInterfoldColdHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class FrostleafArmorEvents {
   private static final String NBT_NEXT_FROSTLEAF_MANA = "thedulling_frostleaf_next_mana_tick";
   private static final UUID FULL_SET_WARMTH_UUID = UUID.fromString("4b7b91f0-7c53-4a0d-b28d-c5353ff1d9f8");
   private static final AttributeModifier FULL_SET_WARMTH_MODIFIER = new AttributeModifier(
      FULL_SET_WARMTH_UUID, "Frostleaf full set warmth", 1.0, Operation.ADDITION
   );

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.player instanceof ServerPlayer sp) {
            boolean var10 = isWearingFullSet(sp);
            updateFullSetWarmth(sp, var10);
            if (!var10) {
               sp.getPersistentData().putLong("thedulling_frostleaf_next_mana_tick", 0L);
            } else {
               BlockPos below = sp.blockPosition().below();
               if (sp.level().getBlockState(below).is(Blocks.GRASS_BLOCK)) {
                  MobEffectInstance current = sp.getEffect((MobEffect)ThedullingModMobEffects.MANA_REGENERATION.get());
                  if (current == null || current.getDuration() <= 20) {
                     sp.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.MANA_REGENERATION.get(), 80, 0, false, true));
                  }
               }

               int currentMana = ManaPlayerData.getCurrentMana(sp);
               int maxMana = ManaPlayerData.getMaxMana(sp);
               if (maxMana > 0 && currentMana < maxMana) {
                  long now = sp.level().getGameTime();
                  long next = sp.getPersistentData().getLong("thedulling_frostleaf_next_mana_tick");
                  if (next <= 0L) {
                     sp.getPersistentData().putLong("thedulling_frostleaf_next_mana_tick", now + 30L + (long)sp.getRandom().nextInt(11));
                  } else {
                     if (now >= next) {
                        if (LostInterfoldColdHandler.tryConsumeCold(sp, 1)) {
                           ManaPlayerData.giveMana(sp, 1);
                        }

                        sp.getPersistentData().putLong("thedulling_frostleaf_next_mana_tick", now + 30L + (long)sp.getRandom().nextInt(11));
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean isWearingFullSet(Player player) {
      return player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof FrostleafItem
         && player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof FrostleafItem
         && player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof FrostleafItem
         && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof FrostleafItem;
   }

   private static void updateFullSetWarmth(Player player, boolean fullSet) {
      AttributeInstance warmth = player.getAttribute((Attribute)ThedullingModAttributes.WARMTH.get());
      if (warmth != null) {
         boolean has = warmth.getModifier(FULL_SET_WARMTH_UUID) != null;
         if (fullSet) {
            if (!has) {
               warmth.addTransientModifier(FULL_SET_WARMTH_MODIFIER);
            }
         } else if (has) {
            warmth.removeModifier(FULL_SET_WARMTH_UUID);
         }
      }
   }
}
