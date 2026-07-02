package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;

public class TreacheryItem extends SwordItem {
   public static final String LEAP_ACTIVE_TAG = "thedulling_treachery_leap_active";
   public static final String LEAP_LEFT_GROUND_TAG = "thedulling_treachery_leap_left_ground";
   public static final String LEAP_START_TICK_TAG = "thedulling_treachery_leap_start_tick";
   private static final int LEAP_COOLDOWN_TICKS = 60;
   private static final UUID UUID_BLOCK_REACH_MAIN = UUID.fromString("e2a4f5a0-0d10-4b0e-9c3f-64ff0c4a0d01");
   private static final UUID UUID_ENTITY_REACH_MAIN = UUID.fromString("e2a4f5a0-0d10-4b0e-9c3f-64ff0c4a0d02");
   private static final UUID UUID_ARMOR_MAIN = UUID.fromString("e2a4f5a0-0d10-4b0e-9c3f-64ff0c4a0d03");
   private static final UUID UUID_MANA_COST_MAIN = UUID.fromString("e2a4f5a0-0d10-4b0e-9c3f-64ff0c4a0d07");
   private static final UUID UUID_BLOCK_REACH_OFF = UUID.fromString("e2a4f5a0-0d10-4b0e-9c3f-64ff0c4a0d04");
   private static final UUID UUID_ENTITY_REACH_OFF = UUID.fromString("e2a4f5a0-0d10-4b0e-9c3f-64ff0c4a0d05");
   private static final UUID UUID_ARMOR_OFF = UUID.fromString("e2a4f5a0-0d10-4b0e-9c3f-64ff0c4a0d06");
   private static final UUID UUID_MANA_COST_OFF = UUID.fromString("e2a4f5a0-0d10-4b0e-9c3f-64ff0c4a0d08");

   public TreacheryItem() {
      super(new Tier() {
         public int getUses() {
            return 6006;
         }

         public float getSpeed() {
            return 0.0F;
         }

         public float getAttackDamageBonus() {
            return 10.0F;
         }

         public int getLevel() {
            return 4;
         }

         public int getEnchantmentValue() {
            return 14;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of();
         }
      }, 3, -2.5F, new Properties().fireResistant());
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.treachery.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Multimap<Attribute, AttributeModifier> base = super.getDefaultAttributeModifiers(slot);
      if (slot == EquipmentSlot.MAINHAND) {
         Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
         b.putAll(base);
         b.put((Attribute)ForgeMod.BLOCK_REACH.get(), new AttributeModifier(UUID_BLOCK_REACH_MAIN, "Treachery block reach", 1.0, Operation.MULTIPLY_TOTAL));
         b.put((Attribute)ForgeMod.ENTITY_REACH.get(), new AttributeModifier(UUID_ENTITY_REACH_MAIN, "Treachery entity reach", 1.0, Operation.MULTIPLY_TOTAL));
         b.put(Attributes.ARMOR, new AttributeModifier(UUID_ARMOR_MAIN, "Treachery armor", 2.0, Operation.ADDITION));
         b.put((Attribute)ThedullingModAttributes.MANA_COST.get(), new AttributeModifier(UUID_MANA_COST_MAIN, "Treachery mana cost", 4.0, Operation.ADDITION));
         return b.build();
      } else if (slot == EquipmentSlot.OFFHAND) {
         Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
         b.put(
            (Attribute)ForgeMod.BLOCK_REACH.get(),
            new AttributeModifier(UUID_BLOCK_REACH_OFF, "Treachery block reach (offhand)", 1.0, Operation.MULTIPLY_TOTAL)
         );
         b.put(
            (Attribute)ForgeMod.ENTITY_REACH.get(),
            new AttributeModifier(UUID_ENTITY_REACH_OFF, "Treachery entity reach (offhand)", 1.0, Operation.MULTIPLY_TOTAL)
         );
         b.put(Attributes.ARMOR, new AttributeModifier(UUID_ARMOR_OFF, "Treachery armor (offhand)", 2.0, Operation.ADDITION));
         b.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(UUID_MANA_COST_OFF, "Treachery mana cost (offhand)", 4.0, Operation.ADDITION)
         );
         return b.build();
      } else {
         return base;
      }
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (level.isClientSide) {
         return InteractionResultHolder.success(stack);
      } else if (player.getCooldowns().isOnCooldown(this)) {
         return InteractionResultHolder.fail(stack);
      } else if (player instanceof ServerPlayer sp) {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (manaCost > 0 && !ManaPlayerData.spendMana(sp, manaCost)) {
            return InteractionResultHolder.fail(stack);
         } else {
            player.getCooldowns().addCooldown(this, 60);
            Vec3 look = player.getLookAngle();
            Vec3 horiz = new Vec3(look.x, 0.0, look.z);
            if (horiz.lengthSqr() < 1.0E-6) {
               horiz = new Vec3(0.0, 0.0, 1.0);
            }

            horiz = horiz.normalize();
            double forward = 1.15;
            double up = 0.75;
            Vec3 vel = new Vec3(horiz.x * forward, up, horiz.z * forward);
            player.setDeltaMovement(vel);
            player.hasImpulse = true;
            player.fallDistance = 0.0F;
            sp.connection.send(new ClientboundSetEntityMotionPacket(sp));
            sp.hurtMarked = true;
            player.getPersistentData().putBoolean("thedulling_treachery_leap_active", true);
            player.getPersistentData().putBoolean("thedulling_treachery_leap_left_ground", false);
            player.getPersistentData().putLong("thedulling_treachery_leap_start_tick", level.getGameTime());
            SoundEvent gospel = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "gospel"));
            if (gospel != null) {
               level.playSound(null, player.blockPosition(), gospel, SoundSource.PLAYERS, 1.0F, 1.0F);
            }

            return InteractionResultHolder.consume(stack);
         }
      } else {
         return InteractionResultHolder.fail(stack);
      }
   }
}
