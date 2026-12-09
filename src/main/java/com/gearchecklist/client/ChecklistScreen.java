package com.gearchecklist.client;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
import com.gearchecklist.compat.jei.JeiRecipes;
import com.gearchecklist.compat.jei.JeiState;
import com.gearchecklist.config.ChecklistConfig;
import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;
import com.gearchecklist.domain.ItemStatus;
import com.gearchecklist.domain.ProgressEntry;
import com.gearchecklist.domain.ProgressRules;
import com.gearchecklist.domain.ProgressStore;
import com.gearchecklist.domain.ProgressSummary;
import com.gearchecklist.domain.SectionActions;
import com.gearchecklist.session.ChecklistSession;
import com.gearchecklist.view.ChecklistFilter;
import com.gearchecklist.view.ChecklistRow;
import com.gearchecklist.view.Labels;
import com.gearchecklist.view.SortMode;
import com.gearchecklist.view.StatusView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pantalla del checklist.
 * Vista de árbol (mod → set → ítems) o vista de mods (una barra por mod; clic abre ese mod).
 * Clic izq: ✓ · Clic der: ✗ · Shift + clic izq: automático · Clic en cabecera: plegar
 * Botón de sección: completa o deshace lo visible. Botón Receta: muestra la receta del ítem.
 */
public final class ChecklistScreen extends Screen {

    private static final int MARGIN = 10;
    private static final int SCROLLBAR = 8;
    private static final int ROW_HEIGHT = 18;
    private static final int PILL_H = 16;
    private static final int TITLE_Y = 6;
    private static final int SEARCH_Y = 22;
    private static final int CATEGORY_Y = 42;
    private static final int PIECE_Y = 60;
    private static final int STATUS_Y = 78;
    private static final int PROGRESS_Y = 98;
    private static final int BAR_Y = 110;
    private static final int LIST_TOP = 122;
    private static final int FOOTER_H = 44;
    private static final int TEXT_X = 58;
    private static final int PANEL_W = 150;
    private static final int PANEL_H = 110;

    private static final int TEXT = 0xFFFFFF;
    private static final int SUBTLE = 0xE0E0E0;
    private static final int DIM = 0x8C8C8C;
    private static final int OK = 0x55FF55;
    private static final int BAD = 0xFF5555;
    private static final int SLOT = 0xFF333333;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final GearCategory[] TAB_ORDER = {
            GearCategory.ARMOR, GearCategory.WEAPON, GearCategory.TOOL,
            GearCategory.CURIO, GearCategory.SHIELD, GearCategory.MUSIC};

    private enum Drag { NONE, VERTICAL, HORIZONTAL }

    private enum ViewMode { TREE, MODS }

    /** Botón dibujado a mano. */
    private record Pill(int x, int y, int w, int h, String label, boolean selected, Runnable action) {
    }

    private final ChecklistSession session = ChecklistSession.get();
    private final Set<String> collapsed = new HashSet<>();
    private final Map<String, ItemStack> icons = new HashMap<>();
    private final List<Pill> pills = new ArrayList<>();

    private EditBox search;
    private boolean hideObtained;
    private boolean hideExcluded;
    private GearCategory category;
    private GearPiece piece;
    private StatusView statusView = StatusView.ALL;
    private Set<GearCategory> presentCategories = Set.of();
    private static SortMode lastSort = SortMode.GAME_ORDER;
    private SortMode sortMode = lastSort;
    private ViewMode viewMode = ViewMode.TREE;
    private boolean hideCompletedMods;
    private boolean craftableOnly;
    private Set<String> craftableCache = Set.of();
    private String craftableKey = "";
    private boolean resetArmed;
    private String flashText = "";
    private long flashUntil;
    private Pill sortButton;
    private Pill resetButton;

    private List<RecipeIndex.Recipe> openRecipes;
    private int openIndex;
    private String openTitle = "";
    private Pill panelPrev;
    private Pill panelNext;

    private List<ChecklistRow> rows = List.of();
    private ProgressSummary summary = new ProgressSummary(0, 0, 0);
    private int visibleItems;
    private int totalItems;
    private int contentWidth;
    private double scrollY;
    private double scrollX;
    private long shownRevision = -1L;
    private double lastMouseX;
    private double lastMouseY;
    private Drag drag = Drag.NONE;

    public ChecklistScreen() {
        super(Component.translatable("gui.gearchecklist.title"));
    }

    @Override
    protected void init() {
        hideObtained = ChecklistConfig.HIDE_OBTAINED.get();
        hideExcluded = ChecklistConfig.HIDE_EXCLUDED.get();

        search = new EditBox(font, MARGIN, SEARCH_Y, Math.min(260, width - 20), 18,
                Component.translatable("gui.gearchecklist.search"));
        search.setResponder(text -> {
            scrollY = 0;
            rebuild();
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        addRenderableWidget(Button.builder(obtainedLabel(), button -> {
            hideObtained = !hideObtained;
            button.setMessage(obtainedLabel());
            rebuild();
        }).bounds(width - 232, SEARCH_Y, 110, 18).build());

        addRenderableWidget(Button.builder(excludedLabel(), button -> {
            hideExcluded = !hideExcluded;
            button.setMessage(excludedLabel());
            rebuild();
        }).bounds(width - 116, SEARCH_Y, 106, 18).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.gearchecklist.close"), button -> onClose())
                .bounds(width - 90, TITLE_Y - 3, 80, 16).build());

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
        Catalog catalog = ChecklistSession.catalog();
        presentCategories = categoriesIn(catalog);
        if (category != null && !presentCategories.contains(category)) {
            category = null;
            piece = null;
        }
        String query = search == null ? "" : search.getValue();
        ChecklistFilter.Options options = new ChecklistFilter.Options(query, hideObtained, hideExcluded,
                collapsed, category, piece, statusView, sortMode, hideCompletedMods, craftableSet(),
                new Labels(this::categoryLabel, this::pieceLabel));
        if (viewMode == ViewMode.MODS) {
            rows = new ArrayList<>(ChecklistFilter.overview(catalog, store, options));
        } else {
            rows = ChecklistFilter.build(catalog, store, options);
        }
        summary = session.summary();
        totalItems = catalog.size();

        visibleItems = 0;
        contentWidth = 0;
        for (ChecklistRow row : rows) {
            if (row instanceof ChecklistRow.ItemRow item) {
                visibleItems++;
                contentWidth = Math.max(contentWidth, TEXT_X + font.width(item.entry().name()) + 12);
            } else if (row instanceof ChecklistRow.SetHeader set) {
                contentWidth = Math.max(contentWidth, 8 + font.width(setLabel(set.set())) + 90);
            } else if (row instanceof ChecklistRow.ModHeader mod) {
                contentWidth = Math.max(contentWidth, 4 + font.width(mod.modName()) + 60);
            }
        }
        shownRevision = store.revision();
    }

    /** Ids fabricables ahora, o nulo si el filtro está apagado. Se recalcula solo si cambia el inventario. */
    private Set<String> craftableSet() {
        if (!craftableOnly) {
            return null;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return Set.of();
        }
        Map<String, Integer> inventory = RecipeIndex.inventoryCounts(player);
        String key = inventory.toString();
        if (!key.equals(craftableKey)) {
            craftableCache = RecipeIndex.craftableNow(inventory);
            craftableKey = key;
        }
        return craftableCache;
    }

    private static Set<GearCategory> categoriesIn(Catalog catalog) {
        Set<GearCategory> present = EnumSet.noneOf(GearCategory.class);
        for (CatalogEntry entry : catalog.entries()) {
            present.add(entry.set().category());
        }
        return present;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (session.store().revision() != shownRevision) {
            rebuild();
        }
        clampScroll();

        g.fill(0, 0, width, height, 0xC8101010);
        g.drawString(font, title.getString(), MARGIN, TITLE_Y, TEXT, true);
        if (System.currentTimeMillis() < flashUntil) {
            g.drawString(font, flashText, MARGIN + 150, TITLE_Y, OK, true);
        }

        pills.clear();
        drawCategoryRow(g);
        drawPieceRow(g);
        drawStatusRow(g);

        String progress = Component.translatable("gui.gearchecklist.progress",
                summary.obtained(), summary.total(),
                String.format(Locale.ROOT, "%.1f", summary.percent()),
                summary.excluded()).getString();
        g.drawString(font, progress, MARGIN, PROGRESS_Y, TEXT, true);
        drawProgressBar(g);
        drawSortButton(g);

        drawList(g);
        drawScrollbars(g);
        drawFooter(g);
        if (openRecipes != null) {
            drawRecipePanel(g);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Pestañas de categoría; a la derecha, el cambio entre vista de árbol y vista de mods. */
    private void drawCategoryRow(GuiGraphics g) {
        addPill(g, MARGIN, CATEGORY_Y, tr("gui.gearchecklist.tab.all"), category == null,
                () -> selectCategory(null));
        int x = MARGIN + font.width(tr("gui.gearchecklist.tab.all")) + 20;
        for (GearCategory tab : TAB_ORDER) {
            if (!presentCategories.contains(tab)) {
                continue;
            }
            String text = tr("gui.gearchecklist.tab." + key(tab));
            x = addPill(g, x, CATEGORY_Y, text, category == tab, () -> selectCategory(tab));
        }
        String viewText = tr(viewMode == ViewMode.TREE ? "gui.gearchecklist.view.mods" : "gui.gearchecklist.view.tree");
        addRightPill(g, CATEGORY_Y, viewText, false, this::toggleViewMode);
    }

    private void drawPieceRow(GuiGraphics g) {
        if (category == null || viewMode == ViewMode.MODS) {
            return;
        }
        List<GearPiece> pieces = GearPiece.forCategory(category);
        if (pieces.isEmpty()) {
            return;
        }
        int x = addPill(g, MARGIN, PIECE_Y, tr("gui.gearchecklist.piece.all"), piece == null,
                () -> selectPiece(null));
        for (GearPiece option : pieces) {
            x = addPill(g, x, PIECE_Y, pieceLabel(option), piece == option, () -> selectPiece(option));
        }
    }

    /** Estados y filtro de fabricables; a la derecha, el interruptor de mods completos. */
    private void drawStatusRow(GuiGraphics g) {
        int x = MARGIN;
        for (StatusView view : StatusView.values()) {
            x = addPill(g, x, STATUS_Y, tr("gui.gearchecklist.status." + view.name().toLowerCase(Locale.ROOT)),
                    statusView == view, () -> selectStatus(view));
        }
        addPill(g, x, STATUS_Y, tr("gui.gearchecklist.craftable"), craftableOnly, this::toggleCraftable);
        String text = tr("gui.gearchecklist.hide_completed_mods") + " " + yesNoText(hideCompletedMods);
        addRightPill(g, STATUS_Y, text, hideCompletedMods, this::toggleHideCompletedMods);
    }

    private int addPill(GuiGraphics g, int x, int y, String text, boolean selected, Runnable action) {
        Pill pill = new Pill(x, y, font.width(text) + 16, PILL_H, text, selected, action);
        pills.add(pill);
        drawPill(g, pill, contains(pill, lastMouseX, lastMouseY));
        return x + pill.w() + 4;
    }

    /** Botón alineado a la derecha de la fila indicada. */
    private void addRightPill(GuiGraphics g, int y, String text, boolean selected, Runnable action) {
        int w = font.width(text) + 16;
        Pill pill = new Pill(width - MARGIN - w, y, w, PILL_H, text, selected, action);
        pills.add(pill);
        drawPill(g, pill, contains(pill, lastMouseX, lastMouseY));
    }

    private void drawPill(GuiGraphics g, Pill pill, boolean hovered) {
        int border = pill.selected() ? 0xFF9BE37A : 0xFF6A6A6A;
        int fill = pill.selected() ? 0xFF3E7A2E : hovered ? 0xFF4C4C4C : 0xFF2B2B2B;
        g.fill(pill.x(), pill.y(), pill.x() + pill.w(), pill.y() + pill.h(), border);
        g.fill(pill.x() + 1, pill.y() + 1, pill.x() + pill.w() - 1, pill.y() + pill.h() - 1, fill);
        int textX = pill.x() + (pill.w() - font.width(pill.label())) / 2;
        int textY = pill.y() + (pill.h() - 9) / 2 + 1;
        g.drawString(font, pill.label(), textX, textY, pill.selected() ? TEXT : SUBTLE, false);
    }

    private static boolean contains(Pill pill, double x, double y) {
        return x >= pill.x() && x < pill.x() + pill.w() && y >= pill.y() && y < pill.y() + pill.h();
    }

    /** Botón de orden a la derecha de la línea de progreso. Clic izq: siguiente; clic der: anterior. */
    private void drawSortButton(GuiGraphics g) {
        String text = tr("gui.gearchecklist.sort.label") + ": "
                + tr("gui.gearchecklist.sort." + sortMode.name().toLowerCase(Locale.ROOT));
        int w = font.width(text) + 16;
        sortButton = new Pill(width - MARGIN - w, PROGRESS_Y - 5, w, PILL_H, text,
                sortMode != SortMode.GAME_ORDER, () -> { });
        drawPill(g, sortButton, contains(sortButton, lastMouseX, lastMouseY));
    }

    private void drawProgressBar(GuiGraphics g) {
        int barWidth = viewWidth();
        int filled = (int) Math.round(barWidth * summary.percent() / 100.0);
        g.fill(MARGIN, BAR_Y, MARGIN + barWidth, BAR_Y + 5, 0xFF333333);
        g.fill(MARGIN, BAR_Y, MARGIN + filled, BAR_Y + 5, 0xFF4CAF50);
    }

    private void drawList(GuiGraphics g) {
        int bottom = listBottom();
        int viewRight = width - MARGIN - SCROLLBAR;
        g.enableScissor(MARGIN, LIST_TOP, viewRight, bottom);
        int first = Math.max(0, (int) (scrollY / ROW_HEIGHT));
        int last = Math.min(rows.size(), first + (bottom - LIST_TOP) / ROW_HEIGHT + 2);
        for (int i = first; i < last; i++) {
            int y = LIST_TOP + i * ROW_HEIGHT - (int) scrollY;
            drawRow(g, rows.get(i), y, viewRight, bottom);
        }
        g.disableScissor();
    }

    private void drawRow(GuiGraphics g, ChecklistRow row, int y, int viewRight, int bottom) {
        int x0 = MARGIN - (int) scrollX;
        if (row instanceof ChecklistRow.ModHeader mod) {
            if (viewMode == ViewMode.MODS) {
                drawModBar(g, mod, y, viewRight);
            } else {
                g.fill(MARGIN, y, viewRight, y + ROW_HEIGHT - 2, 0xFF2A2A3A);
                String text = (mod.collapsed() ? "[+] " : "[-] ")
                        + mod.modName() + "  " + mod.obtained() + "/" + mod.total();
                g.drawString(font, text, x0 + 4, y + 4, TEXT, false);
            }
        } else if (row instanceof ChecklistRow.SetHeader set) {
            String text = (set.collapsed() ? "[+] " : "[-] ")
                    + setLabel(set.set()) + "  " + set.obtained() + "/" + set.total();
            g.drawString(font, text, x0 + 8, y + 4, SUBTLE, false);
            drawSectionButton(g, set, y, viewRight, bottom);
        } else if (row instanceof ChecklistRow.ItemRow item) {
            drawItem(g, item.entry(), item.progress(), x0, y, viewRight);
        }
    }

    /** Fila de mod en la vista de mods: nombre, barra de avance y porcentaje. */
    private void drawModBar(GuiGraphics g, ChecklistRow.ModHeader mod, int y, int viewRight) {
        g.fill(MARGIN, y, viewRight, y + ROW_HEIGHT - 2, 0xFF2A2A3A);
        g.drawString(font, mod.modName(), MARGIN + 6, y + 4, TEXT, false);
        int barRight = viewRight - 96;
        int barLeft = barRight - 160;
        double ratio = mod.total() == 0 ? 0 : (double) mod.obtained() / mod.total();
        g.fill(barLeft, y + 4, barRight, y + 10, 0xFF333333);
        g.fill(barLeft, y + 4, barLeft + (int) Math.round(160 * ratio), y + 10, 0xFF4CAF50);
        String counts = mod.obtained() + "/" + mod.total() + "  " + String.format(Locale.ROOT, "%.0f%%", ratio * 100);
        g.drawString(font, counts, barRight + 8, y + 4, SUBTLE, false);
    }

    /** Fila de ítem: casilla, icono, nombre, botón de receta si existe, y fecha si ya se consiguió. */
    private void drawItem(GuiGraphics g, CatalogEntry entry, ProgressEntry progress, int x0, int y, int viewRight) {
        int boxX = x0 + 16;
        g.fill(boxX, y + 2, boxX + 12, y + 14, 0xFF777777);
        g.fill(boxX + 1, y + 3, boxX + 11, y + 13, 0xFF1E1E1E);
        if (progress.status() == ItemStatus.OBTAINED) {
            g.drawString(font, "✓", boxX + 2, y + 3, OK, false);
        } else if (progress.status() == ItemStatus.EXCLUDED) {
            g.drawString(font, "✗", boxX + 2, y + 3, BAD, false);
        }

        ItemStack icon = icon(entry.id());
        if (!icon.isEmpty()) {
            g.renderItem(icon, x0 + 34, y + 1);
        }

        int textX = x0 + TEXT_X;
        int color = progress.status() == ItemStatus.PENDING ? TEXT : DIM;
        g.drawString(font, entry.name(), textX, y + 5, color, false);
        if (progress.status() != ItemStatus.PENDING) {
            int strike = font.width(entry.name());
            g.fill(textX, y + 9, textX + strike, y + 10, color);
        }

        int rightEdge = viewRight - 6;
        boolean hasRecipe = JeiState.isAvailable() || RecipeIndex.get().containsKey(entry.id());
        if (hasRecipe && y + 1 >= LIST_TOP && y + ROW_HEIGHT - 3 <= listBottom()) {
            String text = tr("gui.gearchecklist.recipe.button");
            int w = font.width(text) + 14;
            Pill pill = new Pill(viewRight - w - 4, y + 1, w, ROW_HEIGHT - 4, text, false, () -> openRecipe(entry));
            pills.add(pill);
            drawPill(g, pill, contains(pill, lastMouseX, lastMouseY));
            rightEdge = viewRight - w - 10;
        }
        if (progress.status() == ItemStatus.OBTAINED && progress.obtainedAt() != null) {
            String when = DATE_FORMAT.format(Instant.ofEpochMilli(progress.obtainedAt()).atZone(ZoneId.systemDefault()));
            g.drawString(font, when, rightEdge - font.width(when), y + 5, DIM, false);
        }
    }

    /** Botón de la cabecera de sección. Fijo a la derecha: no se desplaza con la barra horizontal. */
    private void drawSectionButton(GuiGraphics g, ChecklistRow.SetHeader set, int y, int viewRight, int bottom) {
        int top = y + 1;
        int buttonH = ROW_HEIGHT - 4;
        if (top < LIST_TOP || top + buttonH > bottom) {
            return;
        }
        boolean done = SectionActions.allObtained(session.store(), set.visibleIds());
        String text = tr(done ? "gui.gearchecklist.section.undo" : "gui.gearchecklist.section.complete");
        int w = font.width(text) + 14;
        Pill pill = new Pill(viewRight - w - 4, top, w, buttonH, text, done, () -> toggleSection(set));
        pills.add(pill);
        drawPill(g, pill, contains(pill, lastMouseX, lastMouseY));
    }

    /** Ventana con la receta: cuadrícula de ingredientes, flecha y resultado. Navegable si hay varias. */
    private void drawRecipePanel(GuiGraphics g) {
        RecipeIndex.Recipe recipe = openRecipes.get(openIndex);
        int x = (width - PANEL_W) / 2;
        int y = (height - PANEL_H) / 2;
        g.fill(x, y, x + PANEL_W, y + PANEL_H, 0xF0101010);
        g.fill(x + 1, y + 1, x + PANEL_W - 1, y + PANEL_H - 1, 0xF0202020);
        g.drawString(font, font.plainSubstrByWidth(openTitle, PANEL_W - 16), x + 8, y + 8, TEXT, false);

        List<List<ItemStack>> slots = recipe.slots();
        int columns = Math.max(1, Math.min(3, recipe.width()));
        for (int i = 0; i < slots.size() && i < 9; i++) {
            int col = i % columns;
            int row = i / columns;
            int sx = x + 8 + col * 18;
            int sy = y + 26 + row * 18;
            g.fill(sx, sy, sx + 16, sy + 16, SLOT);
            List<ItemStack> options = slots.get(i);
            if (!options.isEmpty()) {
                int frame = (int) ((System.currentTimeMillis() / 1000L) % options.size());
                g.renderItem(options.get(frame), sx, sy);
            }
        }

        g.drawString(font, ">", x + 84, y + 42, SUBTLE, false);
        int ox = x + 100;
        int oy = y + 34;
        g.fill(ox, oy, ox + 24, oy + 24, SLOT);
        g.renderItem(recipe.result(), ox + 4, oy + 4);

        panelPrev = null;
        panelNext = null;
        if (openRecipes.size() > 1) {
            String counter = (openIndex + 1) + "/" + openRecipes.size();
            panelPrev = new Pill(x + 8, y + PANEL_H - 22, 24, PILL_H, "<", false, () -> { });
            panelNext = new Pill(x + PANEL_W - 32, y + PANEL_H - 22, 24, PILL_H, ">", false, () -> { });
            drawPill(g, panelPrev, contains(panelPrev, lastMouseX, lastMouseY));
            drawPill(g, panelNext, contains(panelNext, lastMouseX, lastMouseY));
            g.drawString(font, counter, x + (PANEL_W - font.width(counter)) / 2, y + PANEL_H - 18, DIM, false);
        }
    }

    private void drawScrollbars(GuiGraphics g) {
        int bottom = listBottom();
        int viewH = bottom - LIST_TOP;
        int contentH = rows.size() * ROW_HEIGHT;
        int trackX = width - MARGIN - 5;
        g.fill(trackX, LIST_TOP, trackX + 5, bottom, 0xFF202020);
        if (contentH > viewH) {
            int thumb = Math.max(16, viewH * viewH / contentH);
            int thumbY = LIST_TOP + (int) ((viewH - thumb) * (scrollY / maxScrollY()));
            g.fill(trackX, thumbY, trackX + 5, thumbY + thumb, 0xFF9E9E9E);
        }

        int trackY = horizontalTrackY();
        int viewW = viewWidth();
        g.fill(MARGIN, trackY, MARGIN + viewW, trackY + 5, 0xFF202020);
        if (contentWidth > viewW) {
            int thumb = Math.max(16, viewW * viewW / contentWidth);
            int thumbX = MARGIN + (int) ((viewW - thumb) * (scrollX / maxScrollX()));
            g.fill(thumbX, trackY, thumbX + thumb, trackY + 5, 0xFF9E9E9E);
        }
    }

    /** Contador a la izquierda; respaldo y reinicio a la derecha. */
    private void drawFooter(GuiGraphics g) {
        int bottom = listBottom();
        int first = rows.isEmpty() ? 0 : Math.max(0, (int) (scrollY / ROW_HEIGHT)) + 1;
        int last = rows.isEmpty() ? 0
                : Math.min(rows.size(), first - 1 + Math.max(1, (bottom - LIST_TOP) / ROW_HEIGHT));
        String counter = Component.translatable("gui.gearchecklist.counter",
                visibleItems, totalItems, first, last, rows.size()).getString();
        g.drawString(font, counter, MARGIN, height - 28, SUBTLE, false);
        g.drawString(font, tr("gui.gearchecklist.hint"), MARGIN, height - 16, DIM, false);

        resetButton = null;
        String resetText = tr(resetArmed ? "gui.gearchecklist.reset_confirm" : "gui.gearchecklist.reset");
        int resetW = font.width(resetText) + 16;
        int resetX = width - MARGIN - resetW;
        Pill reset = new Pill(resetX, height - 32, resetW, PILL_H, resetText, resetArmed, this::onResetClicked);
        pills.add(reset);
        resetButton = reset;
        drawPill(g, reset, contains(reset, lastMouseX, lastMouseY));

        String backupText = tr("gui.gearchecklist.backup");
        int backupW = font.width(backupText) + 16;
        Pill backup = new Pill(resetX - backupW - 4, height - 32, backupW, PILL_H, backupText, false,
                this::onBackupClicked);
        pills.add(backup);
        drawPill(g, backup, contains(backup, lastMouseX, lastMouseY));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (openRecipes != null && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            openRecipes = null;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (openRecipes != null) {
            if (panelPrev != null && contains(panelPrev, mouseX, mouseY)) {
                openIndex = (openIndex - 1 + openRecipes.size()) % openRecipes.size();
                return true;
            }
            if (panelNext != null && contains(panelNext, mouseX, mouseY)) {
                openIndex = (openIndex + 1) % openRecipes.size();
                return true;
            }
            closeRecipe();
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (resetButton == null || !contains(resetButton, mouseX, mouseY)) {
            resetArmed = false;
        }
        if (button == 0 && startScrollbarDrag(mouseX, mouseY)) {
            return true;
        }
        if (sortButton != null && contains(sortButton, mouseX, mouseY)) {
            sortMode = button == 1 ? sortMode.previous() : sortMode.next();
            lastSort = sortMode;
            scrollY = 0;
            rebuild();
            return true;
        }
        for (Pill pill : pills) {
            if (contains(pill, mouseX, mouseY)) {
                pill.action().run();
                return true;
            }
        }
        int bottom = listBottom();
        if (mouseY < LIST_TOP || mouseY >= bottom || mouseX < MARGIN || mouseX > width - MARGIN - SCROLLBAR) {
            return false;
        }
        int index = (int) ((mouseY - LIST_TOP + scrollY) / ROW_HEIGHT);
        if (index < 0 || index >= rows.size()) {
            return false;
        }
        handleRowClick(rows.get(index), button, hasShiftDown());
        return true;
    }

    private boolean startScrollbarDrag(double mouseX, double mouseY) {
        int bottom = listBottom();
        int trackX = width - MARGIN - 5;
        if (mouseX >= trackX - 3 && mouseX <= trackX + 8 && mouseY >= LIST_TOP && mouseY <= bottom) {
            drag = Drag.VERTICAL;
            setScrollFromVertical(mouseY);
            return true;
        }
        int trackY = horizontalTrackY();
        if (mouseY >= trackY - 3 && mouseY <= trackY + 8
                && mouseX >= MARGIN && mouseX <= MARGIN + viewWidth()) {
            drag = Drag.HORIZONTAL;
            setScrollFromHorizontal(mouseX);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (drag == Drag.VERTICAL) {
            setScrollFromVertical(mouseY);
            return true;
        }
        if (drag == Drag.HORIZONTAL) {
            setScrollFromHorizontal(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        drag = Drag.NONE;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (hasShiftDown()) {
            scrollX = clamp(scrollX - delta * ROW_HEIGHT * 2, 0, maxScrollX());
        } else {
            scrollY = clamp(scrollY - delta * ROW_HEIGHT * 2, 0, maxScrollY());
        }
        return true;
    }

    private void setScrollFromVertical(double mouseY) {
        double ratio = (mouseY - LIST_TOP) / (double) (listBottom() - LIST_TOP);
        scrollY = clamp(ratio * maxScrollY(), 0, maxScrollY());
    }

    private void setScrollFromHorizontal(double mouseX) {
        double ratio = (mouseX - MARGIN) / (double) viewWidth();
        scrollX = clamp(ratio * maxScrollX(), 0, maxScrollX());
    }

    private void handleRowClick(ChecklistRow row, int button, boolean shift) {
        if (row instanceof ChecklistRow.ModHeader mod) {
            if (viewMode == ViewMode.MODS) {
                openModTree(mod.modId());
            } else {
                toggleCollapsed(ChecklistFilter.modKey(mod.modId()));
            }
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

    private void toggleViewMode() {
        viewMode = viewMode == ViewMode.TREE ? ViewMode.MODS : ViewMode.TREE;
        scrollY = 0;
        rebuild();
    }

    /** Desde la vista de mods: vuelve al árbol y filtra por ese mod con el buscador (@modid). */
    private void openModTree(String modId) {
        viewMode = ViewMode.TREE;
        scrollY = 0;
        collapsed.remove(ChecklistFilter.modKey(modId));
        search.setValue("@" + modId);
        rebuild();
    }

    private void toggleHideCompletedMods() {
        hideCompletedMods = !hideCompletedMods;
        scrollY = 0;
        rebuild();
    }

    private void toggleCraftable() {
        craftableOnly = !craftableOnly;
        scrollY = 0;
        rebuild();
    }

    /** Con JEI instalado, abre sus recetas; si no, muestra la ventana propia. */
    private void openRecipe(CatalogEntry entry) {
        if (JeiState.isAvailable()) {
            session.flush();
            if (JeiRecipes.showRecipesFor(icon(entry.id()))) {
                return;
            }
        }
        List<RecipeIndex.Recipe> list = RecipeIndex.get().get(entry.id());
        if (list == null || list.isEmpty()) {
            return;
        }
        openRecipes = list;
        openIndex = 0;
        openTitle = tr("gui.gearchecklist.recipe.title") + ": " + entry.name();
    }

    private void closeRecipe() {
        openRecipes = null;
        panelPrev = null;
        panelNext = null;
    }

    private void toggleSection(ChecklistRow.SetHeader set) {
        SectionActions.toggle(session.store(), set.visibleIds());
        rebuild();
    }

    private void toggleCollapsed(String key) {
        if (!collapsed.remove(key)) {
            collapsed.add(key);
        }
        rebuild();
    }

    private void selectCategory(GearCategory selected) {
        category = selected;
        piece = null;
        scrollY = 0;
        rebuild();
    }

    private void selectPiece(GearPiece selected) {
        piece = selected;
        scrollY = 0;
        rebuild();
    }

    private void selectStatus(StatusView selected) {
        statusView = selected;
        scrollY = 0;
        rebuild();
    }

    /** Primer clic arma la confirmación; el segundo borra el progreso de este mundo. */
    private void onResetClicked() {
        if (!resetArmed) {
            resetArmed = true;
            return;
        }
        resetArmed = false;
        session.reset();
        flash(tr("gui.gearchecklist.flash.reset"));
        rebuild();
    }

    private void onBackupClicked() {
        try {
            Path copy = session.backup();
            flash(copy == null ? tr("gui.gearchecklist.flash.none")
                    : tr("gui.gearchecklist.flash.backup") + " " + copy.getFileName());
        } catch (IOException e) {
            flash(tr("gui.gearchecklist.flash.error"));
        }
    }

    private void flash(String text) {
        flashText = text;
        flashUntil = System.currentTimeMillis() + 4000L;
    }

    private int listBottom() {
        return Math.max(LIST_TOP + ROW_HEIGHT, height - FOOTER_H);
    }

    private int horizontalTrackY() {
        return height - 38;
    }

    private int viewWidth() {
        return Math.max(1, width - 2 * MARGIN - SCROLLBAR);
    }

    private double maxScrollX() {
        return Math.max(0, contentWidth - viewWidth());
    }

    private double maxScrollY() {
        return Math.max(0, rows.size() * ROW_HEIGHT - (listBottom() - LIST_TOP));
    }

    private void clampScroll() {
        scrollY = clamp(scrollY, 0, maxScrollY());
        scrollX = clamp(scrollX, 0, maxScrollX());
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    private ItemStack icon(String id) {
        return icons.computeIfAbsent(id, key -> {
            ResourceLocation location = ResourceLocation.tryParse(key);
            Item item = location == null ? null : ForgeRegistries.ITEMS.getValue(location);
            return item == null ? ItemStack.EMPTY : new ItemStack(item);
        });
    }

    private String setLabel(GearSet set) {
        String text = categoryLabel(set.category());
        return set.hasMaterial() ? text + " · " + titleCase(set.material()) : text;
    }

    private String categoryLabel(GearCategory value) {
        return tr("gui.gearchecklist.category." + key(value));
    }

    private String pieceLabel(GearPiece value) {
        return tr("gui.gearchecklist.piece." + value.name().toLowerCase(Locale.ROOT));
    }

    private static String yesNoText(boolean value) {
        return tr(value ? "gui.gearchecklist.yes" : "gui.gearchecklist.no");
    }

    private static String key(GearCategory value) {
        return value.name().toLowerCase(Locale.ROOT);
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
