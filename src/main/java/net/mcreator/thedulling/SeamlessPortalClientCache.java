package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public final class SeamlessPortalClientCache {
   private static ResourceLocation syncedDimension = null;
   private static final List<SeamlessPortalClientCache.ClientLink> LINKS = new ArrayList<>();

   private SeamlessPortalClientCache() {
   }

   public static synchronized void accept(ResourceLocation dimension, List<SeamlessPortalClientCache.ClientLink> links) {
      syncedDimension = dimension;
      LINKS.clear();
      LINKS.addAll(links);
   }

   public static synchronized void clear() {
      syncedDimension = null;
      LINKS.clear();
   }

   public static synchronized List<SeamlessPortalClientCache.ClientLink> getLinks(ResourceLocation currentDimension) {
      return (List<SeamlessPortalClientCache.ClientLink>)(syncedDimension != null && syncedDimension.equals(currentDimension)
         ? new ArrayList<>(LINKS)
         : Collections.emptyList());
   }

   public static synchronized boolean isLinked(ResourceLocation currentDimension, BlockPos pos) {
      if (syncedDimension != null && syncedDimension.equals(currentDimension)) {
         BlockPos immutable = pos.immutable();

         for (SeamlessPortalClientCache.ClientLink link : LINKS) {
            if (link.from().equals(immutable) || link.to().equals(immutable)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static record ClientLink(BlockPos from, BlockPos to) {
   }
}
