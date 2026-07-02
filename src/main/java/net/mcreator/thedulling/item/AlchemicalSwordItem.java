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
public class AlchemicalSwordItem extends SwordItem {
   private static final String NBT_IMBUE_KIND = "alch_kind";
   private static final String NBT_EFFECT_ID = "alch_effect";
   private static final String NBT_AMPLIFIER = "alch_amp";
   private static final String NBT_HITS = "alch_hits";
   private static final String NBT_COLOR = "alch_color";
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

   public AlchemicalSwordItem() {
      super(new Tier() {
         public int getUses() {
            return 1929;
         }

         public float getSpeed() {
            return 4.0F;
         }

         public float getAttackDamageBonus() {
            return 3.5F;
         }

         public int getLevel() {
            return 0;
         }

         public int getEnchantmentValue() {
            return 19;
         }

         public Ingredient getRepairIngredient() {
            return Ingredient.of(new ItemStack[]{new ItemStack((ItemLike)ThedullingModItems.RADIANT_ALLOY.get())});
         }
      }, 3, -2.4F, new Properties());
   }

   private static void setImbuePotion(ItemStack sword, MobEffect effect, int amplifier, int hits, int colorRGB) {
      CompoundTag tag = sword.getOrCreateTag();
      tag.putString("alch_kind", "potion");
      ResourceLocation effId = ForgeRegistries.MOB_EFFECTS.getKey(effect);
      tag.putString("alch_effect", effId != null ? effId.toString() : "");
      tag.putInt("alch_amp", amplifier);
      tag.putInt("alch_hits", hits);
      tag.putInt("alch_color", colorRGB);
   }

   private static void setImbueEffect(ItemStack sword, MobEffect effect, int amplifier, int addHits, int colorRGB, boolean stack) {
      CompoundTag tag = sword.getOrCreateTag();
      String newId = Optional.ofNullable(ForgeRegistries.MOB_EFFECTS.getKey(effect)).<String>map(ResourceLocation::toString).orElse("");
      if (stack && "effect".equals(tag.getString("alch_kind"))) {
         String curId = tag.getString("alch_effect");
         if (curId.equals(newId)) {
            tag.putInt("alch_hits", Math.min(Integer.MAX_VALUE, tag.getInt("alch_hits") + addHits));
            return;
         }
      }

      tag.putString("alch_kind", "effect");
      tag.putString("alch_effect", newId);
      tag.putInt("alch_amp", amplifier);
      tag.putInt("alch_hits", addHits);
      tag.putInt("alch_color", colorRGB);
   }

   private static void addImbueFire(ItemStack sword, int addHits) {
      CompoundTag tag = sword.getOrCreateTag();
      if ("fire".equals(tag.getString("alch_kind"))) {
         tag.putInt("alch_hits", Math.min(Integer.MAX_VALUE, tag.getInt("alch_hits") + addHits));
      } else {
         tag.putString("alch_kind", "fire");
         tag.putString("alch_effect", "");
         tag.putInt("alch_amp", 0);
         tag.putInt("alch_hits", addHits);
         tag.putInt("alch_color", 16755200);
      }
   }

   private static void addImbueInstant(ItemStack sword, String kind, int level, int addHits, int colorRGB) {
      CompoundTag tag = sword.getOrCreateTag();
      if ("iharm".equals(kind) || "iheal".equals(kind)) {
         if (kind.equals(tag.getString("alch_kind"))) {
            int newHits = Mth.clamp(tag.getInt("alch_hits") + addHits, 0, 100);
            tag.putInt("alch_hits", newHits);
            tag.putInt("alch_amp", level);
            tag.putInt("alch_color", colorRGB);
         } else {
            tag.putString("alch_kind", kind);
            tag.putString("alch_effect", "");
            tag.putInt("alch_amp", level);
            tag.putInt("alch_hits", Mth.clamp(addHits, 0, 100));
            tag.putInt("alch_color", colorRGB);
         }
      }
   }

   private static void clearImbue(ItemStack sword) {
      CompoundTag tag = sword.getOrCreateTag();
      tag.remove("alch_kind");
      tag.remove("alch_effect");
      tag.remove("alch_amp");
      tag.remove("alch_hits");
      tag.remove("alch_color");
   }

   private static String getKind(ItemStack sword) {
      return sword.getOrCreateTag().getString("alch_kind");
   }

   private static int getHits(ItemStack sword) {
      return sword.getOrCreateTag().getInt("alch_hits");
   }

   private static int getAmp(ItemStack sword) {
      return sword.getOrCreateTag().getInt("alch_amp");
   }

   private static int getColor(ItemStack sword) {
      return sword.getOrCreateTag().getInt("alch_color");
   }

   private static Optional<MobEffect> getEffect(ItemStack sword) {
      String id = sword.getOrCreateTag().getString("alch_effect");
      return id != null && !id.isEmpty() ? Optional.ofNullable((MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath(id))) : Optional.empty();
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
                        addImbueInstant(stack, "iharm", levelVal, 10, colorx);
                        consumePotion(player, off);
                        player.displayClientMessage(
                           Component.literal("Sword imbued: Instant Damage +" + levelVal + " (+10 hits)").withStyle(ChatFormatting.GRAY), true
                        );
                        return;
                     }

                     if (isEffect(eff, "minecraft", "instant_health") || isEffect(eff, "minecraft", "heal")) {
                        addImbueInstant(stack, "iheal", levelVal, 10, colorx);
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
                  setImbuePotion(stack, chosen.getEffect(), chosen.getAmplifier(), hits, colorx);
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
               addImbueFire(sword, 1);
               player.displayClientMessage(Component.literal("Siphoned fire: +1 flaming hit").withStyle(ChatFormatting.GOLD), true);
               return InteractionResult.SUCCESS;
            }
         } else {
            return InteractionResult.PASS;
         }
      }
   }

   public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      String kind = getKind(stack);
      int hits = getHits(stack);
      if (!target.level().isClientSide && hits > 0) {
         switch (kind) {
            case "fire":
               target.setSecondsOnFire(5);
               decrementHit(stack);
               break;
            case "iharm": {
               int levelVal = Math.max(1, getAmp(stack));
               DamageSource src = attacker instanceof Player pl ? target.damageSources().playerAttack(pl) : target.damageSources().mobAttack(attacker);
               target.hurt(src, (float)levelVal);
               decrementHitWithCap(stack, 100);
               break;
            }
            case "iheal": {
               int levelVal = Math.max(1, getAmp(stack));
               target.heal((float)levelVal);
               decrementHitWithCap(stack, 100);
               break;
            }
            case "potion":
            case "effect":
               getEffect(stack).ifPresent(effect -> {
                  int amp = getAmp(stack);
                  target.addEffect(new MobEffectInstance(effect, 100, amp, false, true, true));
                  decrementHit(stack);
               });
         }
      }

      return super.hurtEnemy(stack, target, attacker);
   }

   private static void decrementHit(ItemStack stack) {
      CompoundTag tag = stack.getOrCreateTag();
      int h = Math.max(0, tag.getInt("alch_hits") - 1);
      tag.putInt("alch_hits", h);
      if (h == 0) {
         clearImbue(stack);
      }
   }

   private static void decrementHitWithCap(ItemStack stack, int cap) {
      CompoundTag tag = stack.getOrCreateTag();
      int h = Mth.clamp(tag.getInt("alch_hits") - 1, 0, cap);
      tag.putInt("alch_hits", h);
      if (h == 0) {
         clearImbue(stack);
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent e) {
      if (e.getSource().getEntity() instanceof Player p) {
         ItemStack main = p.getMainHandItem();
         if (main.getItem() instanceof AlchemicalSwordItem) {
            LivingEntity ent = e.getEntity();
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(ent.getType());
            if (key != null) {
               if (key.equals(ENTITY_GUARDIAN)) {
                  MobEffect eff = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(EFFECT_MINING_FATIGUE);
                  if (eff != null) {
                     setImbueEffect(main, eff, 0, 1, eff.getColor(), true);
                  }
               } else if (key.equals(ENTITY_ELDER_GUARDIAN)) {
                  MobEffect eff = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(EFFECT_MINING_FATIGUE);
                  if (eff != null) {
                     setImbueEffect(main, eff, 0, 10, eff.getColor(), true);
                  }
               } else {
                  if (key.equals(ENTITY_CURSEBRINGER)) {
                     MobEffect eff = (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(EFFECT_HERETIC);
                     if (eff != null) {
                        setImbueEffect(main, eff, 0, 5, eff.getColor(), true);
                     }
                  }
               }
            }
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
      super.appendHoverText(stack, level, tooltip, flag);
      String kind = getKind(stack);
      int hits = getHits(stack);
      if (kind != null && !kind.isEmpty() && hits > 0) {
         int color = getColor(stack);
         switch (kind) {
            case "fire":
               tooltip.add(Component.literal("Imbued: Flames").withStyle(s -> s.withColor(color != 0 ? color : 16755200)));
               tooltip.add(Component.literal("Hits remaining: " + hits).withStyle(ChatFormatting.GOLD));
               break;
            case "iharm": {
               int lvl = Math.max(1, getAmp(stack));
               tooltip.add(Component.literal("Imbued: Instant Damage (+" + lvl + " dmg)").withStyle(s -> s.withColor(color != 0 ? color : 11141188)));
               tooltip.add(Component.literal("Hits remaining: " + hits + " / 100").withStyle(ChatFormatting.GRAY));
               break;
            }
            case "iheal": {
               int lvl = Math.max(1, getAmp(stack));
               tooltip.add(Component.literal("Imbued: Instant Health (heals +" + lvl + ")").withStyle(s -> s.withColor(color != 0 ? color : 4500223)));
               tooltip.add(Component.literal("Hits remaining: " + hits + " / 100").withStyle(ChatFormatting.GRAY));
               break;
            }
            case "potion":
            case "effect":
               Optional<MobEffect> effOpt = getEffect(stack);
               if (effOpt.isPresent()) {
                  MobEffect eff = effOpt.get();
                  int amp = getAmp(stack);
                  String name = getEffectName(eff, amp);
                  int tint = color != 0 ? color : eff.getColor();
                  tooltip.add(Component.literal("Imbued: " + name).withStyle(s -> s.withColor(tint)));
                  tooltip.add(Component.literal("Hits remaining: " + hits).withStyle(ChatFormatting.GRAY));
                  tooltip.add(Component.literal("Amplifier: " + amp).withStyle(ChatFormatting.DARK_GRAY));
               } else {
                  tooltip.add(Component.literal("Imbued (unknown effect)").withStyle(ChatFormatting.RED));
                  tooltip.add(Component.literal("Hits remaining: " + hits).withStyle(ChatFormatting.GRAY));
               }
         }
      } else {
         tooltip.add(Component.literal("Not imbued").withStyle(ChatFormatting.DARK_GRAY));
         tooltip.add(Component.literal("Shift+Right-click a potion to imbue").withStyle(ChatFormatting.GRAY));
         tooltip.add(Component.literal("Shift+Right-click fire to siphon flames (+1 hit)").withStyle(ChatFormatting.GRAY));
      }
   }
}
