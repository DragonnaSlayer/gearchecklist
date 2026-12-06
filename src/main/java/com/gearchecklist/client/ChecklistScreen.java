package com.gearchecklist.client;

import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.config.ChecklistConfig;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressEntry;
import com.gearchecklist.domain.ProgressRules;
import com.gearchecklist.domain.ProgressStore;
import com.gearchecklist.domain.ProgressSummary;
import com.gearchecklist.domain.StatusOrigin;
import com.gearchecklist.session.ChecklistSession;
import com.gearchecklist.view.ChecklistFilter;
import com.gearchecklist.view.ChecklistRow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pantalla del checklist.
 * Clic izquierdo: ✓ · Clic derecho: ✗ · Shift + clic izquierdo: devolver a automático · Clic en cabecera: plegar.
 */
public final class ChecklistScreen extends Screen {

    private static final int ROW_HEIGHT = 18;
    private static final int LIST_TOP = 68;
    private static final int FOOTER = 28;
    private static final int MARGIN = 10;
    private static final int TEXT = 0xFFFFFF;
    private static final int SUBTLE = 0xE0E0E0;
    private static final int DIM = 0x8C8C8C;
    private static final int OK = 0x55FF55;
    private static final int BAD = 0xFF5555;

    private final ChecklistSession session = ChecklistSession.get();
    private final Set<String> collapsed = new HashSet<>();
    private final Map<String, ItemStack> icons = new HashMap<>();

    private EditBox search;
    private Button obtainedButton;
    private Button excludedButton;
    private boolean hideObtained;
    private boolean hideExcluded;
    private List<ChecklistRow> rows = List.of();
    private ProgressSummary summary = new ProgressSummary(0, 0, 0);
    private double scroll;
    private long shownRevision = -1L;

    public ChecklistScreen() {
        super(Component.translatable("gui.gearchecklist.title"));
    }

    @Override
    protected void init() {
        hideObtained = ChecklistConfig.HIDE_OBTAINED.get();
        hideExcluded = ChecklistConfig.HIDE_EXCLUDED.get();

        search = new EditBox(font, MARGIN, 22, Math.min(260, width - 20), 18,
                Component.translatable("gui.gearchecklist.search"));
        search.setResponder(text -> {
            scroll = 0;
            rebuild();
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        obtainedButton = addRenderableWidget(Button.builder(obtainedLabel(), button -> {
            hideObtained = !hideObtained;
            button.setMessage(obtainedLabel());
            rebuild();
        }).bounds(width - 216, 22, 104, 18).build());

        excludedButton = addRenderableWidget(Button.builder(excludedLabel(), button -> {
            hideExcluded = !hideExcluded;
            button.setMessage(excludedLabel());
            rebuild();
        }).bounds(width - 108, 22, 98, 18).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.gearchecklist.close"), button -> onClose())
                .bounds(width - 90, height - 24, 80, 18).build());

        rebuild();
    }

    private Component obtainedLabel() {
        return Component.translatable("gui.gearchecklist.hide_obtained", yesNo(hideObtained));
    }

    private Component excludedLabel() {
        return Component.translatable("gui.gearchecklist.hide_excluded", yesNo(hideExcluded));
    }

    private static Component yesNo(boolean value) {
        return Component.translatable(value ? "gui.gearchecklist.yes" : "gui.gearchecklist.no");
    }

    private void rebuild() {
        ProgressStore store = session.store();
        String query = search == null ? "" : search.getValue();
        rows = ChecklistFilter.build(ChecklistSession.catalog(), store, new ChecklistFilter.Options(
                query, hideObtained, hideExcluded, collapsed, this::categoryLabel));
        summary = session.summary();
        shownRevision = store.revision();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (session.store().revision() != shownRevision) {
            rebuild();
        }

        g.fill(0, 0, width, height, 0xC8101010);
        g.drawString(font, title.getString(), MARGIN, 6, TEXT, true);

        String progress = Component.translatable("gui.gearchecklist.progress",
                summary.obtained(), summary.total(),
                String.format(Locale.ROOT, "%.1f", summary.percent()),
                summary.excluded()).getString();
        g.drawString(font, progress, MARGIN, 44, TEXT, true);

        int barWidth = width - MARGIN * 2;
        int filled = (int) Math.round(barWidth * summary.percent() / 100.0);
        g.fill(MARGIN, 56, MARGIN + barWidth, 61, 0xFF333333);
        g.fill(MARGIN, 56, MARGIN + filled, 61, 0xFF4CAF50);

        drawRows(g);

        g.drawString(font, Component.translatable("gui.gearchecklist.hint").getString(),
                MARGIN, height - 20, DIM, false);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawRows(GuiGraphics g) {
        int bottom = height - FOOTER;
        g.enableScissor(0, LIST_TOP, width, bottom);
        int y = LIST_TOP - (int) scroll;
        for (ChecklistRow row : rows) {
            if (y + ROW_HEIGHT > LIST_TOP && y < bottom) {
                drawRow(g, row, y);
            }
            y += ROW_HEIGHT;
        }
        g.disableScissor();
    }

    private void drawRow(GuiGraphics g, ChecklistRow row, int y) {
        if (row instanceof ChecklistRow.ModHeader mod) {
            g.fill(MARGIN, y, width - MARGIN, y + ROW_HEIGHT - 2, 0xFF2A2A3A);
            String text = (mod.collapsed() ? "[+] " : "[-] ")
                    + mod.modName() + "  " + mod.obtained() + "/" + mod.total();
            g.drawString(font, text, MARGIN + 4, y + 4, TEXT, false);
        } else if (row instanceof ChecklistRow.SetHeader set) {
            String text = (set.collapsed() ? "[+] " : "[-] ")
                    + setLabel(set.set()) + "  " + set.obtained() + "/" + set.total();
            g.drawString(font, text, MARGIN + 14, y + 4, SUBTLE, false);
        } else if (row instanceof ChecklistRow.ItemRow item) {
            drawItem(g, item.entry(), item.progress(), y);
        }
    }

    private void drawItem(GuiGraphics g, CatalogEntry entry, ProgressEntry progress, int y) {
        int boxX = MARGIN + 26;
        g.fill(boxX, y + 2, boxX + 12, y + 14, 0xFF777777);
        g.fill(boxX + 1, y + 3, boxX + 11, y + 13, 0xFF1E1E1E);
        if (progress.status() == ItemStatus.OBTAINED) {
            g.drawString(font, "✓", boxX + 2, y + 3, OK, false);
        } else if (progress.status() == ItemStatus.EXCLUDED) {
            g.drawString(font, "✗", boxX + 2, y + 3, BAD, false);
        }

        ItemStack icon = icon(entry.id());
        if (!icon.isEmpty()) {
            g.renderItem(icon, boxX + 18, y + 1);
        }

        int textX = boxX + 40;
        int color = progress.status() == ItemStatus.PENDING ? TEXT : DIM;
        g.drawString(font, entry.name(), textX, y + 5, color, false);
        if (progress.status() != ItemStatus.PENDING) {
            int strikeWidth = font.width(entry.name());
            g.fill(textX, y + 9, textX + strikeWidth, y + 10, color);
        }

        if (progress.origin() != StatusOrigin.NONE) {
            String origin = Component.translatable("gui.gearchecklist.origin."
                    + progress.origin().name().toLowerCase(Locale.ROOT)).getString();
            g.drawString(font, origin, width - MARGIN - 60, y + 5, DIM, false);
        }
    }

    private ItemStack icon(String id) {
        return icons.computeIfAbsent(id, key -> {
            ResourceLocation location = ResourceLocation.tryParse(key);
            Item item = location == null ? null : ForgeRegistries.ITEMS.getValue(location);
            return item == null ? ItemStack.EMPTY : new ItemStack(item);
        });
    }

    private String setLabel(GearSet set) {
        String category = categoryLabel(set.category());
        return set.hasMaterial() ? category + " · " + titleCase(set.material()) : category;
    }

    private String categoryLabel(GearCategory category) {
        return Component.translatable("gui.gearchecklist.category."
                + category.name().toLowerCase(Locale.ROOT)).getString();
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

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int bottom = height - FOOTER;
        if (mouseY < LIST_TOP || mouseY >= bottom || mouseX < MARGIN || mouseX > width - MARGIN) {
            return false;
        }
        int index = (int) ((mouseY - LIST_TOP + scroll) / ROW_HEIGHT);
        if (index < 0 || index >= rows.size()) {
            return false;
        }
        handleClick(rows.get(index), button, hasShiftDown());
        return true;
    }

    private void handleClick(ChecklistRow row, int button, boolean shift) {
        if (row instanceof ChecklistRow.ModHeader mod) {
            toggleCollapsed(ChecklistFilter.modKey(mod.modId()));
        } else if (row instanceof ChecklistRow.SetHeader set) {
            toggleCollapsed(ChecklistFilter.setKey(set.modId(), set.set()));
        } else if (row instanceof ChecklistRow.ItemRow item) {
            ProgressStore store = session.store();
            String id = item.entry().id();
            if (button == 0 && shift) {
                store.update(id, progress -> ProgressRules.resetToAuto());
            } else if (button == 0) {
                store.update(id, ProgressRules::toggleObtained);
            } else if (button == 1) {
                store.update(id, ProgressRules::toggleExcluded);
            }
            rebuild();
        }
    }

    private void toggleCollapsed(String key) {
        if (!collapsed.remove(key)) {
            collapsed.add(key);
        }
        rebuild();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        double viewport = height - FOOTER - LIST_TOP;
        double max = Math.max(0, rows.size() * ROW_HEIGHT - viewport);
        scroll = Math.max(0, Math.min(max, scroll - delta * ROW_HEIGHT * 2));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        session.flush();
        Minecraft.getInstance().setScreen(null);
    }
}
