package net.mcreator.thedulling.item;

import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling"
)
public class ActinicSwordItem extends SwordItem {
   private static final String NBT_COUNTER = "act_counter";
   private static final String S1_KIND = "act1_kind";
   private static final String S1_EFFECT = "act1_effect";
   private static final String S1_AMP = "act1_amp";
   private static final String S1_HITS = "act1_hits";
   private static final String S1_COLOR = "act1_color";
   private static final String S1_AGE = "act1_age";
   private static final String S2_KIND = "act2_kind";
   private static final String S2_EFFECT = "act2_effect";
   private static final String S2_AMP = "act2_amp";
   private static final String S2_HITS = "act2_hits";
   private static final String S2_COLOR = "act2_color";
   private static final String S2_AGE = "act2_age";
   private static final int DRINK_USE_TICKS = 32;
   private static final int ON_HIT_EFFECT_TICKS = 100;
   private static final int TICKS_PER_SECOND = 20;
   private static final String KIND_POTION = "potion";
   private static final String KIND_FIRE = "fire";
   private static final String KIND_EFFECT = "effect";
   private static final String KIND_IHARM = "iharm";
   private static final String KIND_IHEAL = "iheal";
   private static final int INSTANT_STACK_CAP = 100;
   private static final int INSTANT_BASE_HITS = 10;
   private static final ResourceLocation EFFECT_MINING_FATIGUE = ResourceLocation.fromNamespaceAndPath("minecraft", "mining_fatigue");
   private static final ResourceLocation EFFECT_HERETIC = ResourceLocation.fromNamespaceAndPath("thedulling", "heretic");
   private static final ResourceLocation ENTITY_CURSEBRINGER = ResourceLocation.fromNamespaceAndPath("thedulling", "cursebringer");
   private static final ResourceLocation ENTITY_GUARDIAN = ResourceLocation.fromNamespaceAndPath("minecraft", "guardian");
   private static final ResourceLocation ENTITY_ELDER_GUARDIAN = ResourceLocation.fromNamespaceAndPath("minecraft", "elder_guardian");

   public ActinicSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 2929;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 4.5F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 2;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.RAW_ENTROPITE.get())});
         }
      }, 3, -2.4F, new Properties().fireResistant());
   }

   public UseAnim getUseAnimation(ItemStack stack) {
      return UseAnim.DRINK;
   }

   public int getUseDuration(ItemStack stack) {
      return 32;
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack sword = player.getItemInHand(hand);
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResultHolder.pass(sword);
      } else if (!player.isShiftKeyDown()) {
         return InteractionResultHolder.pass(sword);
      } else {
         ItemStack off = player.getOffhandItem();
         if (off.getItem() instanceof PotionItem) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(sword);
         } else {
            return super.use(level, player, hand);
         }
      }
   }

   public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseDuration) {
      if (!level.isClientSide) {
         if (user instanceof Player player) {
            if (remainingUseDuration == 1) {
               ItemStack off = player.getOffhandItem();
               if (!(off.getItem() instanceof PotionItem)) {
                  return;
               }

               List<MobEffectInstance> effects = PotionUtils.getMobEffects(off);
               if (effects.isEmpty()) {
                  player.displayClientMessage(Component.literal("That potion has no effects.").withStyle(ChatFormatting.RED), true);
                  return;
               }

               MobEffectInstance inst = null;
               Iterator color = effects.iterator();

               while (true) {
                  if (color.hasNext()) {
                     MobEffectInstance mei = (MobEffectInstance)color.next();
                     if (!mei.getEffect().isInstantenous()) {
                        continue;
                     }

                     inst = mei;
                  }

                  int colorx = PotionUtils.getColor(off);
                  if (inst != null) {
                     MobEffect eff = inst.getEffect();
                     int levelVal = inst.getAmplifier() + 1;
                     if (isEffect(eff, "minecraft", "instant_damage") || isEffect(eff, "minecraft", "harm")) {
                        addOrStackInstant(stack, "iharm", levelVal, 10, colorx);
                        consumePotion(player, off);
                        player.displayClientMessage(
                           Component.literal("Sword imbued: Instant Damage +" + levelVal + " (+10 hits)").withStyle(ChatFormatting.GRAY), true
                        );
                        return;
                     }

                     if (isEffect(eff, "minecraft", "instant_health") || isEffect(eff, "minecraft", "heal")) {
                        addOrStackInstant(stack, "iheal", levelVal, 10, colorx);
                        consumePotion(player, off);
                        player.displayClientMessage(
                           Component.literal("Sword imbued: Instant Health (heals +" + levelVal + ", +10 hits)").withStyle(ChatFormatting.GRAY), true
                        );
                        return;
                     }
                  }

                  MobEffectInstance chosen = null;

                  for (MobEffectInstance mei : effects) {
                     if (!mei.getEffect().isInstantenous() && (chosen == null || mei.getDuration() > chosen.getDuration())) {
                        chosen = mei;
                     }
                  }

                  if (chosen == null) {
                     player.displayClientMessage(
                        Component.literal("Instant-only potions are not supported (except Heal/Harm).").withStyle(ChatFormatting.RED), true
                     );
                     return;
                  }

                  int durationTicks = chosen.getDuration();
                  int totalSeconds = durationTicks / 20;
                  int hits = Math.max(1, totalSeconds / 5);
                  setOrReplacePotion(stack, chosen.getEffect(), chosen.getAmplifier(), hits, colorx);
                  consumePotion(player, off);
                  player.displayClientMessage(
                     Component.literal("Sword imbued with " + getEffectName(chosen.getEffect(), chosen.getAmplifier()) + " (" + hits + " hits)")
                        .withStyle(ChatFormatting.GRAY),
                     true
                  );
                  break;
               }
            }
         }
      }
   }

   private static void consumePotion(Player player, ItemStack potionStack) {
      potionStack.shrink(1);
      ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
      if (potionStack.isEmpty()) {
         player.setItemInHand(InteractionHand.OFF_HAND, bottle);
      } else if (!player.addItem(bottle)) {
         player.drop(bottle, false);
      }
   }

   private static boolean isEffect(MobEffect eff, String ns, String path) {
      ResourceLocation key = ForgeRegistries.MOB_EFFECTS.getKey(eff);
      return key != null && key.getNamespace().equals(ns) && key.getPath().equals(path);
   }

   private static String getEffectName(MobEffect effect, int amp) {
      String base = Component.translatable(effect.getDescriptionId()).getString();
      return amp > 0 ? base + " " + (amp + 1) : base;
   }

   public InteractionResult useOn(UseOnContext ctx) {
      Level level = ctx.getLevel();
      if (level.isClientSide) {
         return InteractionResult.SUCCESS;
      } else {
         Player player = ctx.getPlayer();
         if (player != null && player.isShiftKeyDown()) {
            ItemStack sword = ctx.getItemInHand();
            BlockPos pos = ctx.getClickedPos();
            BlockState state = level.getBlockState(pos);
            if (!state.is(Blocks.FIRE) && !state.is(Blocks.SOUL_FIRE)) {
               return InteractionResult.PASS;
            } else {
               level.destroyBlock(pos, false);
               addOrStackFire(sword, 1);
               player.displayClientMessage(Component.literal("Siphoned fire: +1 flaming hit").withStyle(ChatFormatting.GOLD), true);
               return InteractionResult.SUCCESS;
            }
         } else {
            return InteractionResult.PASS;
         }
      }
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      if (!target.level().isClientSide) {
         applySlotOnHit(stack, target, attacker, 1);
         applySlotOnHit(stack, target, attacker, 2);
      }

      return super.hurtEnemy(stack, target, attacker);
   }

   private static void applySlotOnHit(ItemStack stack, LivingEntity target, LivingEntity attacker, int slot) {
      String kind = getKind(stack, slot);
      int hits = getHits(stack, slot);
      if (kind != null && !kind.isEmpty() && hits > 0) {
         switch (kind) {
            case "fire":
               target.setSecondsOnFire(5);
               decrementHit(stack, slot, false);
               break;
            case "iharm": {
               int levelVal = Math.max(1, getAmp(stack, slot));
               DamageSource src = attacker instanceof Player pl ? target.damageSources().playerAttack(pl) : target.damageSources().mobAttack(attacker);
               target.hurt(src, (float)levelVal);
               decrementHit(stack, slot, true);
               break;
            }
            case "iheal": {
               int levelVal = Math.max(1, getAmp(stack, slot));
               target.heal((float)levelVal);
               decrementHit(stack, slot, true);
               break;
            }
            case "potion":
            case "effect":
               getEffect(stack, slot).ifPresent(effect -> {
                  int amp = getAmp(stack, slot);
                  target.addEffect(new MobEffectInstance(effect, 100, amp, false, true, true));
                  decrementHit(stack, slot, false);
               });
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent e) {
      if (e.getSource().getEntity() instanceof Player p) {
         ItemStack main = p.getMainHandItem();
         if (main.getItem() instanceof ActinicSwordItem) {
            LivingEntity ent = e.getEntity();
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(ent.getType());
            if (key != null) {
               if (key.equals(ENTITY_GUARDIAN)) {
                  MobEffect eff = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(EFFECT_MINING_FATIGUE);
                  if (eff != null) {
                     addOrStackEffect(main, eff, 0, 1, eff.getColor());
                  }
               } else if (key.equals(ENTITY_ELDER_GUARDIAN)) {
                  MobEffect eff = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(EFFECT_MINING_FATIGUE);
                  if (eff != null) {
                     addOrStackEffect(main, eff, 0, 10, eff.getColor());
                  }
               } else {
                  if (key.equals(ENTITY_CURSEBRINGER)) {
                     MobEffect eff = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(EFFECT_HERETIC);
                     if (eff != null) {
                        addOrStackEffect(main, eff, 0, 5, eff.getColor());
                     }
                  }
               }
            }
         }
      }
   }

   private static int nextAge(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      int c = tag.getInt("act_counter") + 1;
      tag.putInt("act_counter", c);
      return c;
   }

   private static boolean isSlotEmpty(ItemStack stack, int slot) {
      String k = getKind(stack, slot);
      int h = getHits(stack, slot);
      return k == null || k.isEmpty() || h <= 0;
   }

   private static int pickSlotForNew(ItemStack stack) {
      if (isSlotEmpty(stack, 1)) {
         return 1;
      } else if (isSlotEmpty(stack, 2)) {
         return 2;
      } else {
         int a1 = getAge(stack, 1);
         int a2 = getAge(stack, 2);
         return a1 <= a2 ? 1 : 2;
      }
   }

   private static void clearSlot(ItemStack stack, int slot) {
      CompoundTag tag = stack.getOrCreateTag();
      if (slot == 1) {
         tag.remove("act1_kind");
         tag.remove("act1_effect");
         tag.remove("act1_amp");
         tag.remove("act1_hits");
         tag.remove("act1_color");
         tag.remove("act1_age");
      } else {
         tag.remove("act2_kind");
         tag.remove("act2_effect");
         tag.remove("act2_amp");
         tag.remove("act2_hits");
         tag.remove("act2_color");
         tag.remove("act2_age");
      }
   }

   private static void setSlot(ItemStack stack, int slot, String kind, String effectId, int amp, int hits, int color) {
      CompoundTag tag = stack.getOrCreateTag();
      int age = nextAge(stack);
      if (slot == 1) {
         tag.putString("act1_kind", kind);
         tag.putString("act1_effect", effectId != null ? effectId : "");
         tag.putInt("act1_amp", amp);
         tag.putInt("act1_hits", hits);
         tag.putInt("act1_color", color);
         tag.putInt("act1_age", age);
      } else {
         tag.putString("act2_kind", kind);
         tag.putString("act2_effect", effectId != null ? effectId : "");
         tag.putInt("act2_amp", amp);
         tag.putInt("act2_hits", hits);
         tag.putInt("act2_color", color);
         tag.putInt("act2_age", age);
      }
   }

   private static String getKind(ItemStack stack, int slot) {
      CompoundTag tag = stack.getOrCreateTag();
      return slot == 1 ? tag.getString("act1_kind") : tag.getString("act2_kind");
   }

   private static String getEffectId(ItemStack stack, int slot) {
      CompoundTag tag = stack.getOrCreateTag();
      return slot == 1 ? tag.getString("act1_effect") : tag.getString("act2_effect");
   }

   private static int getAmp(ItemStack stack, int slot) {
      CompoundTag tag = stack.getOrCreateTag();
      return slot == 1 ? tag.getInt("act1_amp") : tag.getInt("act2_amp");
   }

   private static int getHits(ItemStack stack, int slot) {
      CompoundTag tag = stack.getOrCreateTag();
      return slot == 1 ? tag.getInt("act1_hits") : tag.getInt("act2_hits");
   }

   private static int getColor(ItemStack stack, int slot) {
      CompoundTag tag = stack.getOrCreateTag();
      return slot == 1 ? tag.getInt("act1_color") : tag.getInt("act2_color");
   }

   private static int getAge(ItemStack stack, int slot) {
      CompoundTag tag = stack.getOrCreateTag();
      return slot == 1 ? tag.getInt("act1_age") : tag.getInt("act2_age");
   }

   private static Optional<MobEffect> getEffect(ItemStack stack, int slot) {
      String id = getEffectId(stack, slot);
      return id != null && !id.isEmpty() ? Optional.ofNullable((MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath(id))) : Optional.empty();
   }

   private static void setOrReplacePotion(ItemStack sword, MobEffect effect, int amplifier, int hits, int colorRGB) {
      String newId = Optional.ofNullable(ForgeRegistries.MOB_EFFECTS.getKey(effect)).<String>map(ResourceLocation::toString).orElse("");
      int match = findMatchingSlot(sword, "potion", newId);
      int slot = match != 0 ? match : pickSlotForNew(sword);
      setSlot(sword, slot, "potion", newId, amplifier, hits, colorRGB);
   }

   private static void addOrStackEffect(ItemStack sword, MobEffect effect, int amplifier, int addHits, int colorRGB) {
      String newId = Optional.ofNullable(ForgeRegistries.MOB_EFFECTS.getKey(effect)).<String>map(ResourceLocation::toString).orElse("");
      int match = findMatchingSlot(sword, "effect", newId);
      if (match != 0) {
         int newTotal = Math.min(Integer.MAX_VALUE, getHits(sword, match) + addHits);
         setSlotKeepAge(sword, match, "effect", newId, amplifier, newTotal, colorRGB);
      } else {
         int slot = pickSlotForNew(sword);
         setSlot(sword, slot, "effect", newId, amplifier, addHits, colorRGB);
      }
   }

   private static void addOrStackFire(ItemStack sword, int addHits) {
      int match = findMatchingSlot(sword, "fire", "");
      if (match != 0) {
         int newTotal = Math.min(Integer.MAX_VALUE, getHits(sword, match) + addHits);
         setSlotKeepAge(sword, match, "fire", "", 0, newTotal, 16755200);
      } else {
         int slot = pickSlotForNew(sword);
         setSlot(sword, slot, "fire", "", 0, addHits, 16755200);
      }
   }

   private static void addOrStackInstant(ItemStack sword, String kind, int level, int addHits, int colorRGB) {
      if ("iharm".equals(kind) || "iheal".equals(kind)) {
         int match = findMatchingSlot(sword, kind, "");
         if (match != 0) {
            int newHits = Mth.clamp(getHits(sword, match) + addHits, 0, 100);
            setSlotKeepAge(sword, match, kind, "", level, newHits, colorRGB);
         } else {
            int slot = pickSlotForNew(sword);
            setSlot(sword, slot, kind, "", level, Mth.clamp(addHits, 0, 100), colorRGB);
         }
      }
   }

   private static int findMatchingSlot(ItemStack stack, String kind, String effectId) {
      if (!isSlotEmpty(stack, 1) && kind.equals(getKind(stack, 1))) {
         if (!usesEffectId(kind)) {
            return 1;
         }

         if (effectId.equals(getEffectId(stack, 1))) {
            return 1;
         }
      }

      if (!isSlotEmpty(stack, 2) && kind.equals(getKind(stack, 2))) {
         if (!usesEffectId(kind)) {
            return 2;
         }

         if (effectId.equals(getEffectId(stack, 2))) {
            return 2;
         }
      }

      return 0;
   }

   private static boolean usesEffectId(String kind) {
      return "potion".equals(kind) || "effect".equals(kind);
   }

   private static void setSlotKeepAge(ItemStack stack, int slot, String kind, String effectId, int amp, int hits, int color) {
      CompoundTag tag = stack.getOrCreateTag();
      int age = getAge(stack, slot);
      if (slot == 1) {
         tag.putString("act1_kind", kind);
         tag.putString("act1_effect", effectId != null ? effectId : "");
         tag.putInt("act1_amp", amp);
         tag.putInt("act1_hits", hits);
         tag.putInt("act1_color", color);
         tag.putInt("act1_age", age);
      } else {
         tag.putString("act2_kind", kind);
         tag.putString("act2_effect", effectId != null ? effectId : "");
         tag.putInt("act2_amp", amp);
         tag.putInt("act2_hits", hits);
         tag.putInt("act2_color", color);
         tag.putInt("act2_age", age);
      }
   }

   private static void decrementHit(ItemStack stack, int slot, boolean capInstant) {
      CompoundTag tag = stack.getOrCreateTag();
      int cap = capInstant ? 100 : Integer.MAX_VALUE;
      int cur = getHits(stack, slot);
      int h = Mth.clamp(cur - 1, 0, cap);
      if (slot == 1) {
         tag.putInt("act1_hits", h);
      } else {
         tag.putInt("act2_hits", h);
      }

      if (h == 0) {
         clearSlot(stack, slot);
      }
   }

   @OnlyIn(Dist.CLIENT)
   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, level, tooltip, flag);
      boolean e1 = !isSlotEmpty(stack, 1);
      boolean e2 = !isSlotEmpty(stack, 2);
      if (!e1 && !e2) {
         tooltip.add(Component.literal("Not imbued").withStyle(ChatFormatting.DARK_GRAY));
         tooltip.add(Component.literal("Shift+Right-click a potion to imbue (stores up to 2 effects)").withStyle(ChatFormatting.GRAY));
         tooltip.add(Component.literal("Shift+Right-click fire to siphon flames (+1 hit)").withStyle(ChatFormatting.GRAY));
         tooltip.add(Component.literal("New unique imbues replace the oldest slot").withStyle(ChatFormatting.DARK_GRAY));
      } else {
         tooltip.add(Component.literal("Imbues (max 2):").withStyle(ChatFormatting.GRAY));
         if (e1) {
            appendSlotTooltip(stack, tooltip, 1);
         } else {
            tooltip.add(Component.literal("• [Empty]").withStyle(ChatFormatting.DARK_GRAY));
         }

         if (e2) {
            appendSlotTooltip(stack, tooltip, 2);
         } else {
            tooltip.add(Component.literal("• [Empty]").withStyle(ChatFormatting.DARK_GRAY));
         }

         tooltip.add(Component.literal("New unique imbues replace the oldest slot").withStyle(ChatFormatting.DARK_GRAY));
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static void appendSlotTooltip(ItemStack stack, List<Component> tooltip, int slot) {
      String kind = getKind(stack, slot);
      int hits = getHits(stack, slot);
      int color = getColor(stack, slot);
      switch (kind) {
         case "fire": {
            int tint = color != 0 ? color : 16755200;
            tooltip.add(Component.literal("• Flames").withStyle(s -> s.withColor(tint)));
            tooltip.add(Component.literal("  Hits: " + hits).withStyle(ChatFormatting.GOLD));
            break;
         }
         case "iharm": {
            int lvl = Math.max(1, getAmp(stack, slot));
            int tint = color != 0 ? color : 11141188;
            tooltip.add(Component.literal("• Instant Damage (+" + lvl + " dmg)").withStyle(s -> s.withColor(tint)));
            tooltip.add(Component.literal("  Hits: " + hits + " / 100").withStyle(ChatFormatting.GRAY));
            break;
         }
         case "iheal": {
            int lvl = Math.max(1, getAmp(stack, slot));
            int tint = color != 0 ? color : 4500223;
            tooltip.add(Component.literal("• Instant Health (heals +" + lvl + ")").withStyle(s -> s.withColor(tint)));
            tooltip.add(Component.literal("  Hits: " + hits + " / 100").withStyle(ChatFormatting.GRAY));
            break;
         }
         case "potion":
         case "effect":
            Optional<MobEffect> effOpt = getEffect(stack, slot);
            if (effOpt.isPresent()) {
               MobEffect eff = effOpt.get();
               int amp = getAmp(stack, slot);
               String name = getEffectName(eff, amp);
               int tint = color != 0 ? color : eff.getColor();
               tooltip.add(Component.literal("• " + name).withStyle(s -> s.withColor(tint)));
               tooltip.add(Component.literal("  Hits: " + hits).withStyle(ChatFormatting.GRAY));
            } else {
               tooltip.add(Component.literal("• (unknown effect)").withStyle(ChatFormatting.RED));
               tooltip.add(Component.literal("  Hits: " + hits).withStyle(ChatFormatting.GRAY));
            }
            break;
         default:
            tooltip.add(Component.literal("• (unknown imbue)").withStyle(ChatFormatting.RED));
            tooltip.add(Component.literal("  Hits: " + hits).withStyle(ChatFormatting.GRAY));
      }
   }
}
