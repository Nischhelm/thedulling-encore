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
import net.mcreator.thedulling.ChaosBeamManager;
import net.mcreator.thedulling.ConvictionChainsManager;
import net.mcreator.thedulling.ManaPlayerData;
import net.mcreator.thedulling.entity.BloodVortexEntity;
import net.mcreator.thedulling.entity.FriendlyShatteredConstructEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public class RodOfUltimatePowerItem extends Item {
   private static final UUID MANA_COST_MODIFIER_UUID = UUID.fromString("0a3eb517-c5bd-427f-b8f2-9f2ec1a77d7f");
   private static final String MODE_TAG = "UltimatePowerMode";
   private static final String COOLDOWN_PREFIX = "UltimatePowerCooldown_";
   private static final int RADIANCE_DELAY_TICKS = 60;
   private static final int RADIANCE_HOLD_TICKS = 60;
   private static final Map<UUID, RodOfUltimatePowerItem.PendingRadianceMark> PENDING_RADIANCE = new HashMap<>();

   public RodOfUltimatePowerItem() {
      super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));
   }

   public void appendHoverText(ItemStack itemstack, Level level, List<Component> list, TooltipFlag flag) {
      super.appendHoverText(itemstack, level, list, flag);
      RodOfUltimatePowerItem.SpellMode mode = getMode(itemstack);
      list.add(Component.translatable("item.thedulling.rod_of_ultimate_power.description_0"));
      list.add(Component.literal("Current Spell: " + mode.getDisplayName()));
   }

   public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
      return slotChanged || oldStack.getItem() != newStack.getItem();
   }

   public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
      Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
      builder.putAll(super.getAttributeModifiers(slot, stack));
      if (slot == EquipmentSlot.MAINHAND) {
         RodOfUltimatePowerItem.SpellMode mode = getMode(stack);
         builder.put(
            (Attribute)ThedullingModAttributes.MANA_COST.get(),
            new AttributeModifier(MANA_COST_MODIFIER_UUID, "Rod of Ultimate Power mana cost", mode.getManaAddition(), Operation.ADDITION)
         );
      }

      return builder.build();
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(player.getItemInHand(hand));
      } else {
         ItemStack stack = player.getItemInHand(hand);
         if (level.isClientSide()) {
            return InteractionResultHolder.success(stack);
         } else {
            RodOfUltimatePowerItem.SpellMode oldMode = getMode(stack);
            RodOfUltimatePowerItem.SpellMode newMode = oldMode.next();
            setMode(stack, newMode);
            if (player instanceof ServerPlayer serverPlayer) {
               if (oldMode == RodOfUltimatePowerItem.SpellMode.CHAOS && newMode != RodOfUltimatePowerItem.SpellMode.CHAOS) {
                  ChaosBeamManager.stopExternal(serverPlayer);
               }

               serverPlayer.displayClientMessage(Component.literal("Spell: " + newMode.getDisplayName()), true);
            }

            return InteractionResultHolder.consume(stack);
         }
      }
   }

   public static RodOfUltimatePowerItem.SpellMode getMode(ItemStack stack) {
      return RodOfUltimatePowerItem.SpellMode.byId(stack.getOrCreateTag().getInt("UltimatePowerMode"));
   }

   public static void setMode(ItemStack stack, RodOfUltimatePowerItem.SpellMode mode) {
      stack.getOrCreateTag().putInt("UltimatePowerMode", mode.getId());
   }

   public static void handlePrimaryStart(ServerPlayer player) {
      ItemStack stack = player.getMainHandItem();
      if (stack.is((Item)ThedullingModItems.ROD_OF_ULTIMATE_POWER.get())) {
         RodOfUltimatePowerItem.SpellMode mode = getMode(stack);
         switch (mode) {
            case CONJURING:
               castConjuring(player);
               break;
            case CONVICTION:
               castConviction(player);
               break;
            case RADIANCE:
               castRadiance(player);
               break;
            case TORMENT:
               castTorment(player);
               break;
            case CHAOS:
               ChaosBeamManager.startExternal(player, true);
         }

         player.swing(InteractionHand.MAIN_HAND, true);
      }
   }

   public static void handlePrimaryStop(ServerPlayer player) {
      ChaosBeamManager.stopExternal(player);
   }

   private static boolean isOnSpellCooldown(ServerPlayer player, RodOfUltimatePowerItem.SpellMode mode) {
      if (mode.getCooldownTicks() <= 0) {
         return false;
      } else {
         long until = player.getPersistentData().getLong("UltimatePowerCooldown_" + mode.name());
         return player.serverLevel().getGameTime() < until;
      }
   }

   private static void setSpellCooldown(ServerPlayer player, RodOfUltimatePowerItem.SpellMode mode) {
      if (mode.getCooldownTicks() > 0) {
         player.getPersistentData().putLong("UltimatePowerCooldown_" + mode.name(), player.serverLevel().getGameTime() + (long)mode.getCooldownTicks());
      }
   }

   private static void showCooldownMessage(ServerPlayer player, RodOfUltimatePowerItem.SpellMode mode) {
      player.displayClientMessage(Component.literal(mode.getDisplayName() + " is recharging."), true);
   }

   private static boolean spendCurrentMana(ServerPlayer player) {
      int manaCost = Mth.ceil(Math.max(0.0, player.getAttributeValue((Attribute)ThedullingModAttributes.MANA_COST.get())));
      return ManaPlayerData.spendMana(player, manaCost);
   }

   private static void castConjuring(ServerPlayer player) {
      if (isOnSpellCooldown(player, RodOfUltimatePowerItem.SpellMode.CONJURING)) {
         showCooldownMessage(player, RodOfUltimatePowerItem.SpellMode.CONJURING);
      } else {
         ServerLevel level = player.serverLevel();
         BlockPos spawnPos = findSummonPosition(level, player);
         if (spawnPos != null) {
            if (spendCurrentMana(player)) {
               FriendlyShatteredConstructEntity construct = new FriendlyShatteredConstructEntity(
                  (EntityType<FriendlyShatteredConstructEntity>)ThedullingModEntities.FRIENDLY_SHATTERED_CONSTRUCT.get(), level
               );
               construct.moveTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5, player.getYRot(), 0.0F);
               construct.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), MobSpawnType.MOB_SUMMONED, null, null);
               construct.setOwner(player);
               level.addFreshEntity(construct);
               level.sendParticles(ParticleTypes.SNOWFLAKE, construct.getX(), construct.getY(0.6), construct.getZ(), 24, 0.45, 0.45, 0.45, 0.04);
               level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.EVOKER_CAST_SPELL, SoundSource.PLAYERS, 1.0F, 1.5F);
               setSpellCooldown(player, RodOfUltimatePowerItem.SpellMode.CONJURING);
            }
         }
      }
   }

   private static void castConviction(ServerPlayer player) {
      if (isOnSpellCooldown(player, RodOfUltimatePowerItem.SpellMode.CONVICTION)) {
         showCooldownMessage(player, RodOfUltimatePowerItem.SpellMode.CONVICTION);
      } else if (ConvictionChainsManager.previewTargetCount(player) > 0) {
         if (spendCurrentMana(player)) {
            int applied = ConvictionChainsManager.cast(player);
            if (applied > 0) {
               setSpellCooldown(player, RodOfUltimatePowerItem.SpellMode.CONVICTION);
            }
         }
      }
   }

   private static void castRadiance(ServerPlayer player) {
      if (spendCurrentMana(player)) {
         ServerLevel level = player.serverLevel();
         Vec3 markedPos = new Vec3(player.getX(), player.getBoundingBox().minY, player.getZ());
         PENDING_RADIANCE.put(
            player.getUUID(), new RodOfUltimatePowerItem.PendingRadianceMark(player.getUUID(), level.dimension(), markedPos, level.getGameTime() + 60L)
         );
         spawnRadianceMarkParticles(level, player);
      }
   }

   private static void castTorment(ServerPlayer player) {
      if (isOnSpellCooldown(player, RodOfUltimatePowerItem.SpellMode.TORMENT)) {
         showCooldownMessage(player, RodOfUltimatePowerItem.SpellMode.TORMENT);
      } else if (spendCurrentMana(player)) {
         ServerLevel level = player.serverLevel();
         BloodVortexEntity vortex = new BloodVortexEntity((EntityType<? extends BloodVortexEntity>)ThedullingModEntities.BLOOD_VORTEX.get(), level);
         vortex.setOwnerPlayer(player);
         double spawnDistance = 0.9;
         double spawnY = player.getEyeY() - 0.18;
         Vec3 look = player.getLookAngle().normalize();
         vortex.moveTo(
            player.getX() + look.x * spawnDistance, spawnY + look.y * spawnDistance, player.getZ() + look.z * spawnDistance, player.getYRot(), player.getXRot()
         );
         vortex.setDeltaMovement(look.scale(0.38));
         level.addFreshEntity(vortex);
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "tormentcast"));
         if (sound != null) {
            float pitch = 0.95F + level.random.nextFloat() * 0.1F;
            level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F, pitch);
         }

         setSpellCooldown(player, RodOfUltimatePowerItem.SpellMode.TORMENT);
      }
   }

   private static void spawnRadianceMarkParticles(ServerLevel level, Player player) {
      double centerX = player.getX();
      double centerY = player.getBoundingBox().minY + 0.1;
      double centerZ = player.getZ();
      double ringRadius = 1.35;
      int ringPoints = 18;

      for (int i = 0; i < ringPoints; i++) {
         double angle = (Math.PI * 2) * (double)i / (double)ringPoints;
         double x = centerX + Math.cos(angle) * ringRadius;
         double z = centerZ + Math.sin(angle) * ringRadius;
         level.sendParticles(ParticleTypes.END_ROD, x, centerY, z, 1, 0.0, 0.0, 0.0, 0.0);
      }
   }

   private static BlockPos findSummonPosition(ServerLevel level, Player player) {
      FriendlyShatteredConstructEntity preview = new FriendlyShatteredConstructEntity(
         (EntityType<FriendlyShatteredConstructEntity>)ThedullingModEntities.FRIENDLY_SHATTERED_CONSTRUCT.get(), level
      );
      int baseX = Mth.floor(player.getX());
      int baseY = Mth.floor(player.getBoundingBox().minY);
      int baseZ = Mth.floor(player.getZ());
      int[][] offsets = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}, {0, 0}};
      int[] yOffsets = new int[]{0, 1, -1};

      for (int dy : yOffsets) {
         for (int[] offset : offsets) {
            BlockPos pos = new BlockPos(baseX + offset[0], baseY + dy, baseZ + offset[1]);
            if (canSummonAt(level, preview, pos)) {
               return pos;
            }
         }
      }

      return null;
   }

   private static boolean canSummonAt(ServerLevel level, FriendlyShatteredConstructEntity entity, BlockPos pos) {
      BlockPos below = pos.below();
      BlockState belowState = level.getBlockState(below);
      boolean validSupport = belowState.isCollisionShapeFullBlock(level, below)
         || belowState.getFluidState().is(FluidTags.WATER)
         || belowState.getFluidState().is(FluidTags.LAVA);
      return !validSupport
         ? false
         : level.noCollision(
            entity, entity.getDimensions(entity.getPose()).makeBoundingBox((double)pos.getX() + 0.5, (double)pos.getY(), (double)pos.getZ() + 0.5)
         );
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END && !PENDING_RADIANCE.isEmpty()) {
         Iterator<Entry<UUID, RodOfUltimatePowerItem.PendingRadianceMark>> it = PENDING_RADIANCE.entrySet().iterator();

         while (it.hasNext()) {
            RodOfUltimatePowerItem.PendingRadianceMark mark = it.next().getValue();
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

   public static enum SpellMode {
      CONJURING(0, 5.0, 600, "Conjuring"),
      CONVICTION(1, 3.0, 60, "Conviction"),
      RADIANCE(2, 5.0, 0, "Radiance"),
      TORMENT(3, 5.0, 80, "Torment"),
      CHAOS(4, 0.0, 0, "Chaos");

      private final int id;
      private final double manaAddition;
      private final int cooldownTicks;
      private final String displayName;

      private SpellMode(int id, double manaAddition, int cooldownTicks, String displayName) {
         this.id = id;
         this.manaAddition = manaAddition;
         this.cooldownTicks = cooldownTicks;
         this.displayName = displayName;
      }

      public int getId() {
         return this.id;
      }

      public double getManaAddition() {
         return this.manaAddition;
      }

      public int getCooldownTicks() {
         return this.cooldownTicks;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public RodOfUltimatePowerItem.SpellMode next() {
         int next = (this.ordinal() + 1) % values().length;
         return values()[next];
      }

      public static RodOfUltimatePowerItem.SpellMode byId(int id) {
         for (RodOfUltimatePowerItem.SpellMode mode : values()) {
            if (mode.id == id) {
               return mode;
            }
         }

         return CONJURING;
      }
   }
}
