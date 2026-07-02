package net.mcreator.thedullingmixin;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mixin({ItemStack.class})
public class ItemStackAncientNameMixin {
   private static final TagKey<Enchantment> ANCIENTS = TagKey.create(Registries.ENCHANTMENT, ResourceLocation.fromNamespaceAndPath("thedulling", "ancients"));

   private static boolean isAncient(Enchantment e) {
      return e != null && ForgeRegistries.ENCHANTMENTS.getHolder(e).map(h -> h.is(ANCIENTS)).orElse(false);
   }

   private static boolean hasAnyAncientEnchant(ItemStack stack) {
      Map<Enchantment, Integer> ench = EnchantmentHelper.getEnchantments(stack);
      if (ench != null && !ench.isEmpty()) {
         for (Enchantment e : ench.keySet()) {
            if (isAncient(e)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @Inject(
      method = {"getTooltipLines(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/TooltipFlag;)Ljava/util/List;"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void thedulling$ancientGoldName(@Nullable Player player, TooltipFlag flag, CallbackInfoReturnable<List<Component>> cir) {
      Object ob = this;
      ItemStack self = (ItemStack)ob;
      if (!self.isEmpty()) {
         if (hasAnyAncientEnchant(self)) {
            List<Component> original = (List<Component>)cir.getReturnValue();
            if (original != null && !original.isEmpty()) {
               List<Component> out = new ArrayList<>(original);
               Component name = out.get(0);
               out.set(0, name.copy().withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}));
               cir.setReturnValue(out);
            }
         }
      }
   }
}
