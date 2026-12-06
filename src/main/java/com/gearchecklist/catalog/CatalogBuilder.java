package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Recorre todo el registro de ítems y arma el catálogo de equipo. */
public final class CatalogBuilder {

    private CatalogBuilder() {
    }

    public static Catalog build() {
        List<CatalogEntry> entries = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id == null) {
                continue;
            }
            Optional<GearCategory> category = GearClassifier.classify(ItemTraitsReader.read(item));
            if (category.isEmpty()) {
                continue;
            }
            String modId = id.getNamespace();
            entries.add(new CatalogEntry(
                    id.toString(),
                    modId,
                    ModNames.displayName(modId),
                    SetResolver.resolve(category.get(), id.getPath()),
                    new ItemStack(item).getHoverName().getString()));
        }
        return Catalog.of(entries);
    }
}
