package com.gearchecklist.client;

import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.view.CompletionTracker;
import com.gearchecklist.view.NearCompletionTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Locale;

/** Pone en cola las placas: sets y mods completos, y sets con un solo pendiente. */
public final class AchievementToasts {

    private AchievementToasts() {
    }

    public static void show(List<CompletionTracker.Completion> completions) {
        for (CompletionTracker.Completion done : completions) {
            boolean set = done.kind() == CompletionTracker.Kind.SET;
            String title = tr(set ? "gui.gearchecklist.achievement.set" : "gui.gearchecklist.achievement.mod");
            String subtitle = set ? setLabel(done.category(), done.material()) : done.modName();
            Minecraft.getInstance().getToasts().addToast(
                    new AchievementToast(title, subtitle, icon(done.iconId())));
        }
    }

    /** Placa de "falta 1": el icono es el ítem que falta. */
    public static void showNear(List<NearCompletionTracker.Near> nears) {
        for (NearCompletionTracker.Near near : nears) {
            String title = tr("gui.gearchecklist.achievement.near");
            String subtitle = setLabel(near.category(), near.material());
            Minecraft.getInstance().getToasts().addToast(
                    new AchievementToast(title, subtitle, icon(near.pendingId())));
        }
    }

    private static String setLabel(GearCategory category, String material) {
        String text = tr("gui.gearchecklist.category." + category.name().toLowerCase(Locale.ROOT));
        return material == null ? text : text + " · " + titleCase(material);
    }

    private static ItemStack icon(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        Item item = location == null ? null : ForgeRegistries.ITEMS.getValue(location);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static String tr(String key) {
        return Component.translatable(key).getString();
    }

    private static String titleCase(String raw) {
        StringBuilder out = new StringBuilder();
        for (String word : raw.split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }
}
