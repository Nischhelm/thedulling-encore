package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class PsychicAuraMobEffect extends MobEffect {
   public PsychicAuraMobEffect() {
      super(MobEffectCategory.BENEFICIAL, 16738151);
   }

   public List<ItemStack> getCurativeItems() {
      ArrayList<ItemStack> cures = new ArrayList<>();
      cures.add(new ItemStack(Items.MILK_BUCKET));
      return cures;
   }

   @SubscribeEvent
   public static void onLivingVisibility(LivingVisibilityEvent event) {
      if (event.getEntity() instanceof Player player) {
         if (event.getLookingEntity() instanceof Mob) {
            if (player.isAlive() && !player.isSpectator()) {
               if (player.hasEffect((MobEffect)ThedullingModMobEffects.PSYCHIC_AURA.get())) {
                  event.modifyVisibility(0.0);
               }
            }
         }
      }
   }
}
