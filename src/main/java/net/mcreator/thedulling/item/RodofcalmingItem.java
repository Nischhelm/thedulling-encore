package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.EnragementManager;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

public class RodofcalmingItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("0fc733f6-46d3-497d-aa0f-0586fe8481e6");
   private static final int COOLDOWN_TICKS = 100;

   public RodofcalmingItem() {
      super(new Properties().durability(100).fireResistant().rarity(Rarity.RARE));
   }

   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getDefaultAttributeModifiers(slot));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Calming mana cost", 5.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack itemstack = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(itemstack);
      } else if (level.isClientSide) {
         return InteractionResultHolder.sidedSuccess(itemstack, true);
      } else if (player instanceof ServerPlayer serverPlayer) {
         if (serverPlayer.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(itemstack);
         } else {
            int cost = Mth.ceil(Math.max(0.0, serverPlayer.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
            if (!ManaPlayerData.spendMana(serverPlayer, cost)) {
               return InteractionResultHolder.fail(itemstack);
            } else {
               ServerLevel serverLevel = (ServerLevel)level;
               playCastSound(serverLevel, serverPlayer);
               removeNearbyEnragement(serverLevel, serverPlayer);
               serverPlayer.getCooldowns().addCooldown(this, 100);
               return InteractionResultHolder.success(itemstack);
            }
         }
      } else {
         return InteractionResultHolder.fail(itemstack);
      }
   }

   private static void playCastSound(ServerLevel level, Player player) {
      level.playSound(
         null,
         player.getX(),
         player.getY(),
         player.getZ(),
         SoundEvents.EVOKER_CAST_SPELL,
         SoundSource.PLAYERS,
         1.0F,
         0.85F + level.getRandom().nextFloat() * 0.3F
      );
   }

   private static void removeNearbyEnragement(ServerLevel level, Player player) {
      AABB area = player.getBoundingBox().inflate(16.0);

      for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive() && EnragementManager.isEnraged(entity))) {
         EnragementManager.stop(target);
         emitCalmingParticles(level, target);
      }
   }

   private static void emitCalmingParticles(ServerLevel level, LivingEntity target) {
      ParticleType<?> particle = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "effect"));
      if (particle instanceof SimpleParticleType simple) {
         level.sendParticles(
            simple,
            target.getX(),
            target.getY() + (double)target.getBbHeight() * 0.5,
            target.getZ(),
            14,
            (double)target.getBbWidth() * 0.65,
            (double)target.getBbHeight() * 0.35,
            (double)target.getBbWidth() * 0.65,
            0.035
         );
      }
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rodofcalming.description_0"));
   }
}
