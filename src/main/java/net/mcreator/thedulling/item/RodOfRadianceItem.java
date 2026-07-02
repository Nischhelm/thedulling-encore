package net.mcreator.thedulling.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableMultimap.Builder;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.AngelicBeamManager;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class RodOfRadianceItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("9f2d8c91-763d-43a5-b0df-fb54b88b6b1a");
   private static final int MARK_DELAY_TICKS = 60;
   private static final int BEAM_HOLD_TICKS = 60;
   private static final double RING_RADIUS = 1.35;
   private static final int RING_POINTS = 18;
   private static final Map<UUID, RodOfRadianceItem.PendingRadianceMark> PENDING_MARKS = new HashMap<>();

   public RodOfRadianceItem() {
      super(new Properties().durability(225).fireResistant().rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      list.add(Component.translatable("item.thedulling.rod_of_radiance.description_0"));
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Radiance mana cost", 10.0, Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer serverPlayer) {
         int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
         if (!ManaPlayerData.spendMana(serverPlayer, manaCost)) {
            return InteractionResultHolder.fail(stack);
         } else {
            ServerLevel serverLevel = serverPlayer.serverLevel();
            Vec3 markedPos = new Vec3(serverPlayer.getX(), serverPlayer.getBoundingBox().minY, serverPlayer.getZ());
            PENDING_MARKS.put(
               serverPlayer.getUUID(),
               new RodOfRadianceItem.PendingRadianceMark(serverPlayer.getUUID(), serverLevel.dimension(), markedPos, serverLevel.getGameTime() + 60L)
            );
            spawnMarkParticles(serverLevel, serverPlayer);
            stack.hurtAndBreak(1, serverPlayer, p -> p.broadcastBreakEvent(hand));
            return InteractionResultHolder.consume(stack);
         }
      } else {
         return InteractionResultHolder.sidedSuccess(stack, true);
      }
   }

   private static void spawnMarkParticles(ServerLevel level, Player player) {
      double centerX = player.getX();
      double centerY = player.getBoundingBox().minY + 0.1;
      double centerZ = player.getZ();

      for (int i = 0; i < 18; i++) {
         double angle = (Math.PI * 2) * (double)i / 18.0;
         double x = centerX + Math.cos(angle) * 1.35;
         double z = centerZ + Math.sin(angle) * 1.35;
         level.sendParticles(ParticleTypes.END_ROD, x, centerY, z, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !PENDING_MARKS.isEmpty()) {
         Iterator<Entry<UUID, RodOfRadianceItem.PendingRadianceMark>> it = PENDING_MARKS.entrySet().iterator();

         while (it.hasNext()) {
            RodOfRadianceItem.PendingRadianceMark mark = it.next().getValue();
            ServerLevel level = event.getServer().getLevel(mark.dimension);
            if (level == null) {
               it.remove();
            } else if (level.getGameTime() >= mark.triggerGameTime) {
               AngelicBeamManager.trigger(level, mark.position, 60);
               it.remove();
            }
         }
      }
   }

   public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
      return repair.is((Item)ThedullingModItems.VERGLASTEEL_INGOT.get()) || super.isValidRepairItem(toRepair, repair);
   }

   private static final class PendingRadianceMark {
      private final UUID playerId;
      private final ResourceKey<Level> dimension;
      private final Vec3 position;
      private final long triggerGameTime;

      private PendingRadianceMark(UUID playerId, ResourceKey<Level> dimension, Vec3 position, long triggerGameTime) {
         this.playerId = playerId;
         this.dimension = dimension;
         this.position = position;
         this.triggerGameTime = triggerGameTime;
      }
   }
}
