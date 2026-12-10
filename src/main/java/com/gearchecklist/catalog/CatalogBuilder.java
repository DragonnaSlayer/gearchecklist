package com.gearchecklist.catalog;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.config.ChecklistConfig;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import com.gearchecklist.util.ItemIds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Recorre el registro de ítems y arma el catálogo de equipo.
 * Aplica las exclusiones de la configuración y, si está activa, solo las pestañas creativas.
 * Un ítem que falle al leerse se omite y se registra.
 */
public final class CatalogBuilder {

    private CatalogBuilder() {
    }

    public static Catalog build() {
        Set<String> creative = ChecklistConfig.ONLY_CREATIVE_TABS.get() ? creativeIds() : Set.of();
        Set<String> excludedItems = new HashSet<>(ChecklistConfig.EXCLUDED_ITEMS.get());
        Set<String> excludedMods = new HashSet<>(ChecklistConfig.EXCLUDED_MODS.get());
        List<CatalogEntry> entries = new ArrayList<>();
        int skipped = 0;
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            try {
                CatalogEntry entry = toEntry(item);
                if (entry != null
                        && !Exclusions.isExcluded(entry.id(), entry.modId(), excludedItems, excludedMods)
                        && (creative.isEmpty() || creative.contains(entry.id()))) {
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

    private static Set<String> creativeIds() {
        Set<String> ids = new HashSet<>();
        try {
            for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
                for (ItemStack stack : tab.getDisplayItems()) {
                    ItemIds.of(stack.getItem()).ifPresent(ids::add);
                }
            }
        } catch (RuntimeException e) {
            GearChecklist.LOGGER.warn("Checklist: no se pudieron leer las pestañas creativas; se usan todos los ítems", e);
            return Set.of();
        }
        if (ids.isEmpty()) {
            GearChecklist.LOGGER.warn("Checklist: las pestañas creativas están vacías; se usan todos los ítems");
        }
        return ids;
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
