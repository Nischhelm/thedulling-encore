package net.mcreator.thedulling.item;

import java.util.List;
import net.mcreator.thedulling.event.DreadBellSequenceManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

public class DreadBellItem extends Item {
   public DreadBellItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.UNCOMMON));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!level.dimension().equals(Level.OVERWORLD)) {
         return InteractionResultHolder.pass(stack);
      } else {
         if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hexring"));
            if (sound != null) {
               float pitch = 0.6F + serverLevel.random.nextFloat() * 0.1F;
               serverLevel.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.5F, pitch);
            }

            DreadBellSequenceManager.start(serverLevel, player.blockPosition());
            if (!player.getAbilities().instabuild) {
               stack.shrink(1);
            }
         }

         return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.dread_bell.description_0"));
   }
}
