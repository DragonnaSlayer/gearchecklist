package com.gearchecklist.catalog;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Recorre todo el registro de ítems y arma el catálogo de equipo.
 * Un ítem que falle al leerse se omite y se registra; nunca tumba el catálogo completo.
 */
public final class CatalogBuilder {

    private CatalogBuilder() {
    }

    public static Catalog build() {
        List<CatalogEntry> entries = new ArrayList<>();
        int skipped = 0;
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            try {
                CatalogEntry entry = toEntry(item);
                if (entry != null) {
                    entries.add(entry);
                }
            } catch (RuntimeException e) {
                skipped++;
                GearChecklist.LOGGER.debug("Checklist: se omitió un ítem que no pudo leerse", e);
            }
        }
        if (skipped > 0) {
            GearChecklist.LOGGER.warn("Checklist: {} ítems se omitieron porque no pudieron leerse", skipped);
        }
        return Catalog.of(entries);
    }

    private static CatalogEntry toEntry(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        if (id == null) {
            return null;
        }
        String path = id.getPath();
        Optional<GearCategory> category = GearClassifier.classify(ItemTraitsReader.read(item, path));
        if (category.isEmpty()) {
            return null;
        }
        GearCategory found = category.get();
        String modId = id.getNamespace();
        GearPiece piece = SetResolver.pieceOf(found, path);
        GearSet set = SetResolver.resolve(found, path, ItemTraitsReader.armorMaterialName(item));
        String name = new ItemStack(item).getHoverName().getString();
        return new CatalogEntry(id.toString(), modId, ModNames.displayName(modId), set, piece, name);
    }
}
