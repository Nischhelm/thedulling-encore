package net.mcreator.thedulling.block.entity;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.AncientEnchantmentRegistry;
import net.mcreator.thedulling.OmegaAltarRitualHooks;
import net.mcreator.thedulling.ThedullingModBlockEntities;
import net.mcreator.thedulling.init.ThedullingModItems;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class OmegaAltarBlockEntity extends BlockEntity {
   private static final String NBT_RITUAL_ACTIVE = "RitualActive";
   private static final String NBT_RITUAL_TICKS = "RitualTicks";
   private static final String NBT_RITUAL_OUT = "RitualOutput";
   private boolean ritualActive = false;
   private int ritualTicks = 0;
   private ItemStack ritualOutput = ItemStack.EMPTY;
   private static final String NBT_BOOK1 = "Book1";
   private static final String NBT_BOOK2 = "Book2";
   private static final String NBT_REJECT_UNTIL = "thedulling_omega_reject_until";
   private ItemStack book1 = ItemStack.EMPTY;
   private ItemStack book2 = ItemStack.EMPTY;
   private static final String NBT_ACTIVATED = "Activated";
   private static final String NBT_ACTIVATION_PENDING = "ActivationPending";
   private static final ResourceLocation SHADOW_KEY_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "shadow_key");
   private static final ResourceLocation PRAEFECTUS_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "praefectus");
   private boolean activated = false;
   private boolean activationPending = false;
   private ResourceLocation storedEnchantId = null;

   public OmegaAltarBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ThedullingModBlockEntities.OMEGA_ALTAR.get(), pos, state);
   }

   private boolean isShadowKey(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         Item key = (Item)ForgeRegistries.ITEMS.getValue(SHADOW_KEY_ID);
         return key != null && stack.is(key);
      } else {
         return false;
      }
   }

   private void spawnPraefectus(ServerLevel level, BlockPos pos) {
      EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(PRAEFECTUS_ID);
      if (type != null) {
         Entity e = type.create(level);
         if (e != null) {
            float yaw = level.random.nextFloat() * 360.0F;
            e.moveTo((double)pos.getX() + 0.5, (double)pos.getY() + 1.05, (double)pos.getZ() + 0.5, yaw, 0.0F);
            if (e instanceof Mob mob) {
               mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null, null);
               mob.setPersistenceRequired();
            }

            level.addFreshEntity(e);
         }
      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, OmegaAltarBlockEntity be) {
      if (!level.isClientSide) {
         if (be.ritualActive) {
            be.tickRitual((ServerLevel)level, pos);
         } else {
            be.refreshStoredEnchantId();
            AABB box = new AABB(
                  (double)pos.getX(), (double)pos.getY(), (double)pos.getZ(), (double)(pos.getX() + 1), (double)pos.getY() + 1.25, (double)(pos.getZ() + 1)
               )
               .inflate(0.05);
            List<ItemEntity> items = level.getEntitiesOfClass(
               ItemEntity.class,
               box,
               e -> {
                  if (e != null && !e.isRemoved()) {
                     long until = e.getPersistentData().getLong("thedulling_omega_reject_until");
                     if (until > level.getGameTime()) {
                        return false;
                     } else {
                        ItemStack stack = e.getItem();
                        if (stack.isEmpty()) {
                           return false;
                        } else {
                           return !be.activated
                              ? true
                              : stack.is(Items.ENCHANTED_BOOK) || stack.is((Item)ThedullingModItems.DARK_CATALYST.get()) || be.isShadowKey(stack);
                        }
                     }
                  } else {
                     return false;
                  }
               }
            );
            if (!items.isEmpty()) {
               ItemEntity itemEntity = items.get(0);
               ItemStack entityStack = itemEntity.getItem();
               if (!entityStack.isEmpty()) {
                  ItemStack taken = entityStack.copy();
                  taken.setCount(1);
                  entityStack.shrink(1);
                  if (entityStack.isEmpty()) {
                     itemEntity.discard();
                  }

                  be.playPickupFx((ServerLevel)level, pos);
                  if (be.isShadowKey(taken)) {
                     be.handleShadowKey((ServerLevel)level, pos, taken);
                  } else if (!be.activated) {
                     be.reject((ServerLevel)level, pos, taken, Component.literal("This altar must be activated with a Shadow Key."));
                  } else {
                     if (taken.is(Items.ENCHANTED_BOOK)) {
                        be.handleEnchantedBook((ServerLevel)level, pos, taken);
                     } else if (taken.is((Item)ThedullingModItems.DARK_CATALYST.get())) {
                        be.handleDarkCatalyst((ServerLevel)level, pos, taken);
                     }
                  }
               }
            }
         }
      }
   }

   private void tickRitual(ServerLevel level, BlockPos pos) {
      int DURATION = 300;
      level.sendParticles(
         (SimpleParticleType)ThedullingModParticleTypes.EYE.get(),
         (double)pos.getX() + 0.5,
         (double)pos.getY() + 1.15,
         (double)pos.getZ() + 0.5,
         2,
         0.35,
         0.2,
         0.35,
         0.01
      );
      this.ritualTicks++;
      if (this.ritualTicks >= 300) {
         level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.0F, 1.5F);
         level.sendParticles(
            ParticleTypes.EXPLOSION_EMITTER, (double)pos.getX() + 0.5, (double)pos.getY() + 1.05, (double)pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0
         );
         level.sendParticles(ParticleTypes.POOF, (double)pos.getX() + 0.5, (double)pos.getY() + 1.05, (double)pos.getZ() + 0.5, 18, 1.0, 0.6, 1.0, 0.02);
         if (this.activationPending) {
            this.activated = true;
            this.activationPending = false;
            this.spawnPraefectus(level, pos);
         } else if (!this.ritualOutput.isEmpty()) {
            this.spitOut(level, pos, this.ritualOutput);
         }

         this.ritualActive = false;
         this.ritualTicks = 0;
         this.ritualOutput = ItemStack.EMPTY;
         this.setChanged();
      }
   }

   private void handleEnchantedBook(ServerLevel level, BlockPos pos, ItemStack bookStack) {
      List<OmegaAltarBlockEntity.StoredEnchant> enchants = readStoredBookEnchantments(bookStack);
      if (enchants.size() != 1) {
         this.reject(level, pos, bookStack, Component.literal("Omega Altar rejects this book: it must contain exactly ONE enchantment."));
      } else {
         OmegaAltarBlockEntity.StoredEnchant se = enchants.get(0);
         if (se.enchantment == null) {
            this.reject(level, pos, bookStack, Component.literal("Omega Altar rejects this book: unknown enchantment."));
         } else {
            int max = se.enchantment.getMaxLevel();
            if (se.level <= max) {
               this.reject(
                  level,
                  pos,
                  bookStack,
                  Component.literal("Omega Altar rejects this book: enchantment must be ABOVE its vanilla max. Find an Ancient Enchantment Core.")
               );
            } else if (this.book1.isEmpty()) {
               this.book1 = bookStack;
               this.storedEnchantId = ForgeRegistries.ENCHANTMENTS.getKey(se.enchantment);
               this.setChanged();
            } else if (this.book2.isEmpty()) {
               ResourceLocation incomingId = ForgeRegistries.ENCHANTMENTS.getKey(se.enchantment);
               if (incomingId != null && this.storedEnchantId != null && incomingId.equals(this.storedEnchantId)) {
                  this.book2 = bookStack;
                  this.setChanged();
               } else {
                  ItemStack old = this.book1;
                  this.book1 = ItemStack.EMPTY;
                  this.book2 = ItemStack.EMPTY;
                  this.storedEnchantId = null;
                  this.setChanged();
                  Player p = level.getNearestPlayer((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 16.0, false);
                  this.spitOutRejected(level, pos, old, p);
                  this.spitOutRejected(level, pos, bookStack, p);
                  if (p != null) {
                     p.displayClientMessage(Component.literal("Omega Altar rejects the offering: both books must be the SAME enchantment."), false);
                  }
               }
            } else {
               this.reject(level, pos, bookStack, Component.literal("Omega Altar is already holding two books. Insert a Dark Catalyst."));
            }
         }
      }
   }

   private void handleDarkCatalyst(ServerLevel level, BlockPos pos, ItemStack catalyst) {
      if (!this.book1.isEmpty() && !this.book2.isEmpty() && this.storedEnchantId != null) {
         Enchantment inputEnchant = (Enchantment)ForgeRegistries.ENCHANTMENTS.getValue(this.storedEnchantId);
         if (inputEnchant == null) {
            this.reject(level, pos, catalyst, Component.literal("Omega Altar rejects: internal enchantment lookup failed."));
         } else {
            AncientEnchantmentRegistry.AncientOutput out = AncientEnchantmentRegistry.getAncientOutput(inputEnchant);
            if (out != null && out.enchantment != null && out.level > 0) {
               this.book1 = ItemStack.EMPTY;
               this.book2 = ItemStack.EMPTY;
               this.storedEnchantId = null;
               ItemStack ancientBook = new ItemStack((ItemLike)ThedullingModItems.ANCIENT_ENCHANTED_BOOK.get());
               ancientBook.enchant(out.enchantment, out.level);
               this.ritualActive = true;
               this.ritualTicks = 0;
               this.ritualOutput = ancientBook;
               this.setChanged();
               OmegaAltarRitualHooks.beforeDispense(level, pos, inputEnchant, out.enchantment);
            } else {
               Player p = level.getNearestPlayer((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 16.0, false);
               this.spitOutRejected(level, pos, catalyst, p);
               ItemStack b1 = this.book1;
               ItemStack b2 = this.book2;
               this.book1 = ItemStack.EMPTY;
               this.book2 = ItemStack.EMPTY;
               this.storedEnchantId = null;
               this.setChanged();
               if (!b1.isEmpty()) {
                  this.spitOutRejected(level, pos, b1, p);
               }

               if (!b2.isEmpty()) {
                  this.spitOutRejected(level, pos, b2, p);
               }

               if (p != null) {
                  p.displayClientMessage(
                     Component.literal(
                        "This enchantment has no Ancient counterpart yet. More Ancient Enchantments will be added in future updates, until every vanilla enchantment has an ancient counterpart."
                     ),
                     false
                  );
               }
            }
         }
      } else {
         this.reject(level, pos, catalyst, Component.literal("Omega Altar rejects the Dark Catalyst: insert it AFTER two matching over-max enchanted books."));
      }
   }

   private void handleShadowKey(ServerLevel level, BlockPos pos, ItemStack keyStack) {
      if (this.activated) {
         this.reject(level, pos, keyStack, Component.literal("This altar is already activated, doofus."));
      } else {
         this.ritualActive = true;
         this.ritualTicks = 0;
         this.ritualOutput = ItemStack.EMPTY;
         this.activationPending = true;
         this.setChanged();
         OmegaAltarRitualHooks.beforeActivation(level, pos);
      }
   }

   private void reject(ServerLevel level, BlockPos pos, ItemStack stack, Component message) {
      Player p = level.getNearestPlayer((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 16.0, false);
      this.spitOutRejected(level, pos, stack, p);
      if (p != null) {
         p.displayClientMessage(message, false);
      }
   }

   private void spitOut(ServerLevel level, BlockPos pos, ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         ItemEntity out = new ItemEntity(level, (double)pos.getX() + 0.5, (double)pos.getY() + 1.1, (double)pos.getZ() + 0.5, stack.copy());
         out.setDeltaMovement(0.0, 0.15, 0.0);
         out.setPickUpDelay(10);
         out.getPersistentData().putLong("thedulling_omega_reject_until", level.getGameTime() + 20L);
         level.addFreshEntity(out);
      }
   }

   private void spitOutRejected(ServerLevel level, BlockPos pos, ItemStack stack, Player toward) {
      if (stack != null && !stack.isEmpty()) {
         ItemEntity out = new ItemEntity(level, (double)pos.getX() + 0.5, (double)pos.getY() + 1.1, (double)pos.getZ() + 0.5, stack.copy());
         Vec3 vel;
         if (toward != null) {
            Vec3 from = new Vec3((double)pos.getX() + 0.5, (double)pos.getY() + 1.1, (double)pos.getZ() + 0.5);
            Vec3 to = new Vec3(toward.getX(), toward.getY() + 0.9, toward.getZ());
            Vec3 dir = to.subtract(from);
            if (dir.lengthSqr() < 1.0E-4) {
               dir = new Vec3(0.0, 1.0, 0.0);
            }

            dir = dir.normalize();
            vel = dir.scale(0.55);
            vel = new Vec3(vel.x, Math.max(0.25, vel.y + 0.15), vel.z);
         } else {
            vel = new Vec3((level.random.nextDouble() - 0.5) * 0.25, 0.25, (level.random.nextDouble() - 0.5) * 0.25);
         }

         out.setDeltaMovement(vel);
         out.setPickUpDelay(10);
         out.getPersistentData().putLong("thedulling_omega_reject_until", level.getGameTime() + 60L);
         level.addFreshEntity(out);
      }
   }

   private void playPickupFx(ServerLevel level, BlockPos pos) {
      level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.2F);
      level.sendParticles(
         (SimpleParticleType)ThedullingModParticleTypes.EYE.get(),
         (double)pos.getX() + 0.5,
         (double)pos.getY() + 1.05,
         (double)pos.getZ() + 0.5,
         24,
         0.2,
         0.15,
         0.2,
         0.02
      );
   }

   private void refreshStoredEnchantId() {
      if (this.storedEnchantId == null) {
         if (!this.book1.isEmpty()) {
            List<OmegaAltarBlockEntity.StoredEnchant> e = readStoredBookEnchantments(this.book1);
            if (e.size() == 1 && e.get(0).enchantment != null) {
               this.storedEnchantId = ForgeRegistries.ENCHANTMENTS.getKey(e.get(0).enchantment);
            }
         }
      }
   }

   private static List<OmegaAltarBlockEntity.StoredEnchant> readStoredBookEnchantments(ItemStack enchantedBook) {
      List<OmegaAltarBlockEntity.StoredEnchant> out = new ArrayList<>();
      CompoundTag tag = enchantedBook.getTag();
      if (tag == null) {
         return out;
      } else {
         ListTag list = tag.getList("StoredEnchantments", 10);

         for (int i = 0; i < list.size(); i++) {
            CompoundTag eTag = list.getCompound(i);
            String idStr = eTag.getString("id");
            if (idStr != null && !idStr.isEmpty()) {
               ResourceLocation id = ResourceLocation.tryParse(idStr);
               if (id != null) {
                  Enchantment ench = (Enchantment)ForgeRegistries.ENCHANTMENTS.getValue(id);
                  int lvl = eTag.getShort("lvl");
                  out.add(new OmegaAltarBlockEntity.StoredEnchant(ench, lvl));
               }
            }
         }

         return out;
      }
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      if (!this.book1.isEmpty()) {
         CompoundTag b1 = new CompoundTag();
         this.book1.save(b1);
         tag.put("Book1", b1);
      }

      if (!this.book2.isEmpty()) {
         CompoundTag b2 = new CompoundTag();
         this.book2.save(b2);
         tag.put("Book2", b2);
      }

      tag.putBoolean("RitualActive", this.ritualActive);
      tag.putInt("RitualTicks", this.ritualTicks);
      if (!this.ritualOutput.isEmpty()) {
         CompoundTag r = new CompoundTag();
         this.ritualOutput.save(r);
         tag.put("RitualOutput", r);
      }

      tag.putBoolean("Activated", this.activated);
      tag.putBoolean("ActivationPending", this.activationPending);
   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.book1 = tag.contains("Book1", 10) ? ItemStack.of(tag.getCompound("Book1")) : ItemStack.EMPTY;
      this.book2 = tag.contains("Book2", 10) ? ItemStack.of(tag.getCompound("Book2")) : ItemStack.EMPTY;
      this.storedEnchantId = null;
      this.refreshStoredEnchantId();
      this.ritualActive = tag.getBoolean("RitualActive");
      this.ritualTicks = tag.getInt("RitualTicks");
      this.ritualOutput = tag.contains("RitualOutput", 10) ? ItemStack.of(tag.getCompound("RitualOutput")) : ItemStack.EMPTY;
      this.activated = tag.getBoolean("Activated");
      this.activationPending = tag.getBoolean("ActivationPending");
   }

   public void dropContents(ServerLevel level, BlockPos pos) {
      if (!this.book1.isEmpty()) {
         this.spitOut(level, pos, this.book1);
      }

      if (!this.book2.isEmpty()) {
         this.spitOut(level, pos, this.book2);
      }

      this.book1 = ItemStack.EMPTY;
      this.book2 = ItemStack.EMPTY;
      this.storedEnchantId = null;
      this.setChanged();
   }

   private static final class StoredEnchant {
      final Enchantment enchantment;
      final int level;

      StoredEnchant(Enchantment enchantment, int level) {
         this.enchantment = enchantment;
         this.level = level;
      }
   }
}
