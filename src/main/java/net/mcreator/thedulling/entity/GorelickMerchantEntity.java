package net.mcreator.thedulling.entity;

import java.util.HashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import javax.annotation.Nullable;
import net.mcreator.thedulling.GorelickMerchantTrades;
import net.mcreator.thedulling.GorelickTrust;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PlayMessages.SpawnEntity;

public class GorelickMerchantEntity extends GorelickEntity implements Merchant {
   private static final String NBT_DAY = "MerchantOffersDay";
   private static final String NBT_COMMON = "MerchantCommonOffers";
   private static final String NBT_RARE = "MerchantRareOffers";
   private int merchantXp = 0;
   private int lastTradeContainerId = -1;
   @Nullable
   private Player tradingPlayer;
   private long offersDay = -1L;
   private MerchantOffers commonOffers = new MerchantOffers();
   private MerchantOffers rareOffers = new MerchantOffers();
   private final MerchantOffers activeOffers = new MerchantOffers();

   public GorelickMerchantEntity(SpawnEntity packet, Level world) {
      this((EntityType<? extends GorelickMerchantEntity>)ThedullingModEntities.GORELICK_MERCHANT.get(), world);
   }

   public GorelickMerchantEntity(EntityType<? extends GorelickMerchantEntity> type, Level world) {
      super(type, world);
      this.setCustomName(Component.literal("Gorelick Merchant"));
      this.setCustomNameVisible(true);
   }

   @Override
   protected InteractionResult mobInteract(Player player, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND && player.isShiftKeyDown()) {
         return super.mobInteract(player, hand);
      } else if (hand == InteractionHand.MAIN_HAND) {
         if (!this.level().isClientSide) {
            int trust = GorelickTrust.getTrust(player);
            if (trust < 100) {
               player.displayClientMessage(
                  Component.literal("The Merchant refuses to sell its wares to you, build trust with the Gorelicks first.").withStyle(ChatFormatting.RED), true
               );
               return InteractionResult.CONSUME;
            }

            if (player instanceof ServerPlayer sp) {
               this.openTradeMenu(sp, trust);
            }
         }

         return InteractionResult.sidedSuccess(this.level().isClientSide);
      } else {
         return super.mobInteract(player, hand);
      }
   }

   private void openTradeMenu(ServerPlayer sp, int trust) {
      this.ensureOffersForToday();
      this.buildActiveOffersForTrust(trust);
      this.setTradingPlayer(sp);
      MenuProvider provider = new SimpleMenuProvider((id, inv, p) -> new MerchantMenu(id, inv, this), Component.literal("Gorelick Merchant"));
      OptionalInt cid = sp.openMenu(provider);
      if (cid.isPresent()) {
         this.lastTradeContainerId = cid.getAsInt();
         sp.sendMerchantOffers(this.lastTradeContainerId, this.getOffers(), 1, 0, false, true);
      }
   }

   private void ensureOffersForToday() {
      long day = this.level().getDayTime() / 24000L;
      if (day != this.offersDay || this.commonOffers.isEmpty()) {
         this.offersDay = day;
         this.commonOffers = this.rollDistinct(GorelickMerchantTrades.COMMON(), 3, this.getRandom());
         this.rareOffers = this.rollDistinct(GorelickMerchantTrades.RARE(), 3, this.getRandom());
      }
   }

   private void buildActiveOffersForTrust(int trust) {
      this.activeOffers.clear();
      this.activeOffers.addAll(this.commonOffers);
      if (trust >= 400) {
         this.activeOffers.addAll(this.rareOffers);
      }
   }

   private MerchantOffers rollDistinct(List<GorelickMerchantTrades.TradeFactory> pool, int count, RandomSource random) {
      MerchantOffers out = new MerchantOffers();
      if (pool != null && !pool.isEmpty()) {
         Set<Integer> used = new HashSet<>();
         int guard = 0;

         while (out.size() < count && guard++ < 200) {
            int idx = random.nextInt(pool.size());
            if (used.add(idx)) {
               MerchantOffer offer = pool.get(idx).create(random);
               if (offer != null) {
                  out.add(offer);
               }
            }
         }

         return out;
      } else {
         return out;
      }
   }

   public void setTradingPlayer(@Nullable Player player) {
      this.tradingPlayer = player;
   }

   @Nullable
   public Player getTradingPlayer() {
      return this.tradingPlayer;
   }

   public MerchantOffers getOffers() {
      return this.activeOffers;
   }

   public void overrideOffers(@Nullable MerchantOffers offers) {
      this.activeOffers.clear();
      if (offers != null) {
         this.activeOffers.addAll(offers);
      }
   }

   public void notifyTrade(MerchantOffer offer) {
      if (offer != null) {
         if (!this.level().isClientSide) {
            offer.increaseUses();
            if (this.tradingPlayer instanceof ServerPlayer sp && this.lastTradeContainerId >= 0) {
               sp.sendMerchantOffers(this.lastTradeContainerId, this.getOffers(), 1, this.getVillagerXp(), false, this.canRestock());
            }
         }
      }
   }

   public void notifyTradeUpdated(ItemStack stack) {
   }

   public boolean isClientSide() {
      return this.level().isClientSide;
   }

   public int getVillagerXp() {
      return this.merchantXp;
   }

   public void overrideXp(int xp) {
      this.merchantXp = xp;
   }

   public boolean showProgressBar() {
      return false;
   }

   public boolean canRestock() {
      return true;
   }

   public SoundEvent getNotifyTradeSound() {
      return SoundEvents.VILLAGER_YES;
   }

   @Override
   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putLong("MerchantOffersDay", this.offersDay);
      tag.put("MerchantCommonOffers", saveOffers(this.commonOffers));
      tag.put("MerchantRareOffers", saveOffers(this.rareOffers));
   }

   @Override
   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.offersDay = tag.contains("MerchantOffersDay") ? tag.getLong("MerchantOffersDay") : -1L;
      if (tag.contains("MerchantCommonOffers", 9)) {
         this.commonOffers = loadOffers(tag.getList("MerchantCommonOffers", 10));
      }

      if (tag.contains("MerchantRareOffers", 9)) {
         this.rareOffers = loadOffers(tag.getList("MerchantRareOffers", 10));
      }
   }

   private static ListTag saveOffers(MerchantOffers offers) {
      ListTag list = new ListTag();

      for (MerchantOffer o : offers) {
         list.add(o.createTag());
      }

      return list;
   }

   private static MerchantOffers loadOffers(ListTag list) {
      MerchantOffers offers = new MerchantOffers();

      for (int i = 0; i < list.size(); i++) {
         offers.add(new MerchantOffer(list.getCompound(i)));
      }

      return offers;
   }

   public static Builder createAttributes() {
      Builder builder = Mob.createMobAttributes();
      builder = builder.add(Attributes.MOVEMENT_SPEED, 0.25);
      builder = builder.add(Attributes.MAX_HEALTH, 70.0);
      builder = builder.add(Attributes.ARMOR, 7.0);
      builder = builder.add(Attributes.ATTACK_DAMAGE, 4.0);
      builder = builder.add(Attributes.FOLLOW_RANGE, 16.0);
      builder = builder.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
      return builder.add(Attributes.ATTACK_KNOCKBACK, 0.2);
   }
}
