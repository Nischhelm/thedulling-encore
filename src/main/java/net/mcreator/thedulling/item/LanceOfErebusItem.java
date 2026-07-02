package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.KerAttackUtil;
import net.mcreator.thedulling.LanceOfErebusBeamManager;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.network.KerAttackVfxS2CPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class LanceOfErebusItem extends AxeItem {
   private static final int CHARGE_TICKS = 30;
   private static final int USE_DURATION = 72000;
   private static final UUID LANCE_MANA_COST_UUID = UUID.fromString("6b36d4a7-1d37-4f46-9d3b-1a7f0a0c4e91");
   private static final double LANCE_MANA_COST = 10.0;

   public LanceOfErebusItem() {
      super(new Tier() {
         public int getUses() {
            return 0;
         }

         public float getSpeed() {
            return 1.0F;
         }

         public float getAttackDamageBonus() {
            return 12.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 10;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of();
         }
      }, 1.0F, -3.0F, new Properties().fireResistant());
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(LANCE_MANA_COST_UUID, "Lance of Erebus mana cost", 10.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.BOW;
   }

   public int getUseDuration(ItemStack stack) {
      return 72000;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      return !this.tryStartCharging(level, player, hand, stack) ? InteractionResultHolder.fail(stack) : InteractionResultHolder.consume(stack);
   }

   public InteractionResult useOn(UseOnContext context) {
      Player player = context.getPlayer();
      if (player == null) {
         return InteractionResult.PASS;
      } else {
         return !this.tryStartCharging(context.getLevel(), player, context.getHand(), context.getItemInHand())
            ? InteractionResult.FAIL
            : InteractionResult.CONSUME;
      }
   }

   private boolean tryStartCharging(Level level, Player player, InteractionHand hand, ItemStack stack) {
      if (hand != InteractionHand.MAIN_HAND) {
         return false;
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return false;
      } else {
         if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (LanceOfErebusBeamManager.isActive(serverPlayer)) {
               return false;
            }

            int manaCost = getCurrentManaCost(serverPlayer);
            playChargeTelegraph(serverPlayer);
         }

         player.startUsingItem(hand);
         return true;
      }
   }

   public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
      if (entity instanceof ServerPlayer serverPlayer) {
         int usedTicks = this.getUseDuration(stack) - timeLeft;
         if (usedTicks >= 30) {
            if (!serverPlayer.getCooldowns().isOnCooldown(this)) {
               if (!LanceOfErebusBeamManager.isActive(serverPlayer)) {
                  int manaCost = getCurrentManaCost(serverPlayer);
                  if (manaCost <= 0 || ManaPlayerData.spendMana(serverPlayer, manaCost)) {
                     if (!LanceOfErebusBeamManager.start(serverPlayer)) {
                        if (manaCost > 0) {
                           ManaPlayerData.giveMana(serverPlayer, manaCost);
                        }
                     } else {
                        serverPlayer.getCooldowns().addCooldown(this, 10);
                     }
                  }
               }
            }
         }
      }
   }

   private static int getCurrentManaCost(Player player) {
      double rawCost = player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get());
      return Mth.ceil(Math.max(0.0, rawCost));
   }

   private static void playChargeTelegraph(ServerPlayer player) {
      if (player.level() instanceof ServerLevel level) {
         Vec3 var4 = player.position().add(0.0, (double)player.getBbHeight() * 0.5, 0.0);
         SoundEvent absorb = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "absorbing"));
         if (absorb != null) {
            level.playSound(null, var4.x, var4.y, var4.z, absorb, player.getSoundSource(), 2.0F, 0.9F + level.random.nextFloat() * 0.2F);
         }

         KerAttackUtil.sendVfx(
            KerAttackVfxS2CPacket.attachedOrb(player.getId(), new Vec3(0.0, (double)player.getBbHeight() * 0.5, 0.0), 30, 2.35F, 1.0F, level.random.nextLong())
         );
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.lance_of_erebus.description_0"));
   }
}
