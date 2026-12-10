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
 * Pantalla del checklist, con la misma organización que la maqueta:
 * encabezado con Opciones y cerrar; búsqueda con Árbol/Mods; categorías; sub-filtros; estados con orden;
 * progreso; lista de mods, sets e ítems; pie con contador y ayuda. Las opciones van en un panel aparte.
 */
public final class ChecklistScreen extends Screen {

    private static final int CARD_MARGIN = 10;
    private static final int PAD = 10;
    private static final int ROW_HEIGHT = 18;
    private static final int PILL_H = 16;
    private static final int TEXT_X = 68;
    private static final int PANEL_W = 210;
    private static final int HELP_W = 280;
    private static final int HELP_H = 140;

    private static final int OVERLAY = 0xB0000000;
    private static final int CARD_BG = 0xF0141414;
    private static final int CARD_EDGE = 0xFF2E2E2E;
    private static final int PANEL_BG = 0xFF1C1C1C;
    private static final int ROW_MOD_BG = 0xFF262626;
    private static final int SEG_BG = 0xFF1F1F1F;
    private static final int SEG_HOVER = 0xFF333333;
    private static final int SEG_SELECTED = 0xFF3E7A2E;
    private static final int SEG_BORDER = 0xFF4A4A4A;
    private static final int SEG_SELECTED_BORDER = 0xFF9BE37A;
    private static final int DANGER_BORDER = 0xFFB04A4A;
    private static final int BAR_BG = 0xFF333333;
    private static final int BAR_FILL = 0xFF4CAF50;
    private static final int SWITCH_OFF = 0xFF4A4A4A;
    private static final int SWITCH_ON = 0xFF4CAF50;
    private static final int KNOB = 0xFFEEEEEE;
    private static final int BOX_EDGE = 0xFF6A6A6A;
    private static final int BOX_FILL = 0xFF1E1E1E;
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

    /** Posiciones de la pantalla, calculadas en cada cuadro a partir del tamaño de la ventana. */
    private record Layout(int left, int top, int right, int bottom, int searchY, int categoryY, int pieceY,
                          int statusY, int progressY, int listTop, int listBottom, int footerY,
                          boolean pieceRow, boolean treeMode) {
    }

    /** Botón dibujado a mano. */
    private record Pill(int x, int y, int w, int h, String label, boolean selected, Runnable action) {
    }

    /** Zona clicable sin dibujo propio (filas del panel de opciones). */
    private record Hit(int x, int y, int w, int h, Runnable action) {
    }

    private final ChecklistSession session = ChecklistSession.get();
    private final Set<String> collapsed = new HashSet<>();
    private final Map<String, ItemStack> icons = new HashMap<>();
    private final List<Pill> pills = new ArrayList<>();
    private final List<Hit> panelHits = new ArrayList<>();

    private EditBox search;
    private Layout layout;
    private boolean hideObtained;
    private boolean hideExcluded;
    private boolean hideCompletedMods;
    private boolean craftableOnly;
    private boolean optionsOpen;
    private boolean helpOpen;
    private boolean resetArmed;
    private ViewMode viewMode = ViewMode.TREE;
    private GearCategory category;
    private GearPiece piece;
    private StatusView statusView = StatusView.ALL;
    private Set<GearCategory> presentCategories = Set.of();
    private static SortMode lastSort = SortMode.GAME_ORDER;
    private SortMode sortMode = lastSort;
    private Set<String> craftableCache = Set.of();
    private String craftableKey = "";
    private String flashText = "";
    private long flashUntil;
    private Pill sortButton;
    private Hit optionsBox;
    private Hit resetHit;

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
        layout = computeLayout();

        search = new EditBox(font, 0, 0, 100, 18, Component.translatable("gui.gearchecklist.search"));
        if (ChecklistOptions.keepSearch()) {
            search.setValue(ChecklistOptions.lastSearch());
        }
        search.setResponder(text -> {
            ChecklistOptions.rememberSearch(text);
            scrollY = 0;
            rebuild();
        });
        addRenderableWidget(search);
        setInitialFocus(search);

        rebuild();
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
                contentWidth = Math.max(contentWidth, 18 + font.width(setLabel(set.set())) + 110);
            } else if (row instanceof ChecklistRow.ModHeader mod) {
                contentWidth = Math.max(contentWidth, 6 + font.width(mod.modName()) + 60);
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

    private Layout computeLayout() {
        int left = CARD_MARGIN;
        int top = CARD_MARGIN;
        int right = width - CARD_MARGIN;
        int bottom = height - CARD_MARGIN;
        boolean treeMode = viewMode == ViewMode.TREE;
        boolean pieceRow = treeMode && category != null && !GearPiece.forCategory(category).isEmpty();
        int searchY = top + 30;
        int categoryY = top + 56;
        int pieceY = categoryY + 20;
        int statusY = pieceRow ? pieceY + 20 : categoryY + 20;
        int progressY = treeMode ? statusY + 22 : categoryY + 20;
        int footerY = bottom - 22;
        int listTop = progressY + 24;
        int listBottom = Math.max(listTop + ROW_HEIGHT, footerY - 12);
        return new Layout(left, top, right, bottom, searchY, categoryY, pieceY, statusY, progressY,
                listTop, listBottom, footerY, pieceRow, treeMode);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (session.store().revision() != shownRevision) {
            rebuild();
        }
        layout = computeLayout();
        int segW = segWidth(tr("gui.gearchecklist.view.tree_short"), tr("gui.gearchecklist.view.mods_short"));
        search.setX(layout.left() + PAD);
        search.setY(layout.searchY());
        search.setWidth(Math.max(60, layout.right() - PAD - segW - 6 - (layout.left() + PAD)));
        clampScroll();

        g.fill(0, 0, width, height, OVERLAY);
        g.fill(layout.left(), layout.top(), layout.right(), layout.bottom(), CARD_BG);
        g.fill(layout.left(), layout.top(), layout.right(), layout.top() + 1, CARD_EDGE);
        g.fill(layout.left(), layout.bottom() - 1, layout.right(), layout.bottom(), CARD_EDGE);
        g.fill(layout.left(), layout.top(), layout.left() + 1, layout.bottom(), CARD_EDGE);
        g.fill(layout.right() - 1, layout.top(), layout.right(), layout.bottom(), CARD_EDGE);

        pills.clear();
        drawHeader(g, layout);
        drawSearchSegments(g, layout);
        if (layout.treeMode()) {
            drawCategoryRow(g, layout);
            if (layout.pieceRow()) {
                drawPieceRow(g, layout);
            }
            drawStatusRow(g, layout);
        } else {
            drawSortOnly(g, layout);
        }
        drawProgress(g, layout);
        drawList(g, layout);
        drawScrollbars(g, layout);
        drawFooter(g, layout);
        drawOverlays(g, layout);

        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Título, mensaje breve y los botones de la derecha: Opciones y cerrar. */
    private void drawHeader(GuiGraphics g, Layout l) {
        g.drawString(font, title.getString(), l.left() + PAD, l.top() + 9, TEXT, true);
        if (System.currentTimeMillis() < flashUntil) {
            g.drawString(font, flashText, l.left() + 150, l.top() + 9, OK, true);
        }
        int closeW = 16;
        int closeX = l.right() - PAD - closeW;
        Pill close = new Pill(closeX, l.top() + 5, closeW, PILL_H, "×", false, this::onClose);
        pills.add(close);
        drawPill(g, close, contains(close, lastMouseX, lastMouseY));

        String options = tr("gui.gearchecklist.options");
        int optionsW = font.width(options) + 14;
        int optionsX = closeX - 6 - optionsW;
        Pill optionsPill = new Pill(optionsX, l.top() + 5, optionsW, PILL_H, options, optionsOpen, this::toggleOptions);
        pills.add(optionsPill);
        drawPill(g, optionsPill, contains(optionsPill, lastMouseX, lastMouseY));
    }

    /** Selector Árbol / Mods, a la derecha de la búsqueda. */
    private void drawSearchSegments(GuiGraphics g, Layout l) {
        String tree = tr("gui.gearchecklist.view.tree_short");
        String mods = tr("gui.gearchecklist.view.mods_short");
        int x = l.right() - PAD - segWidth(tree, mods);
        x = addSeg(g, x, l.searchY(), tree, viewMode == ViewMode.TREE, () -> setViewMode(ViewMode.TREE));
        addSeg(g, x, l.searchY(), mods, viewMode == ViewMode.MODS, () -> setViewMode(ViewMode.MODS));
    }

    private void drawCategoryRow(GuiGraphics g, Layout l) {
        int x = addPill(g, l.left() + PAD, l.categoryY(), tr("gui.gearchecklist.tab.all"), category == null,
                () -> selectCategory(null));
        for (GearCategory tab : TAB_ORDER) {
            if (!presentCategories.contains(tab)) {
                continue;
            }
            x = addPill(g, x, l.categoryY(), tr("gui.gearchecklist.tab." + key(tab)), category == tab,
                    () -> selectCategory(tab));
        }
    }

    private void drawPieceRow(GuiGraphics g, Layout l) {
        int x = addPill(g, l.left() + PAD, l.pieceY(), tr("gui.gearchecklist.piece.all"), piece == null,
                () -> selectPiece(null));
        for (GearPiece option : GearPiece.forCategory(category)) {
            x = addPill(g, x, l.pieceY(), pieceLabel(option), piece == option, () -> selectPiece(option));
        }
    }

    /** Estados en un selector y, a la derecha, el botón de orden. */
    private void drawStatusRow(GuiGraphics g, Layout l) {
        int x = l.left() + PAD;
        for (StatusView view : StatusView.values()) {
            x = addSeg(g, x, l.statusY(), tr("gui.gearchecklist.status." + view.name().toLowerCase(Locale.ROOT)),
                    statusView == view, () -> selectStatus(view));
        }
        drawSortPill(g, l, l.statusY());
    }

    /** En la vista de mods no hay categorías ni estados: solo el orden, a la derecha de la fila de categorías. */
    private void drawSortOnly(GuiGraphics g, Layout l) {
        drawSortPill(g, l, l.categoryY());
    }

    private void drawSortPill(GuiGraphics g, Layout l, int y) {
        String text = tr("gui.gearchecklist.sort.label") + ": "
                + tr("gui.gearchecklist.sort." + sortMode.name().toLowerCase(Locale.ROOT));
        int w = font.width(text) + 14;
        sortButton = new Pill(l.right() - PAD - w, y, w, PILL_H, text, sortMode != SortMode.GAME_ORDER, () -> { });
        drawPill(g, sortButton, contains(sortButton, lastMouseX, lastMouseY));
    }

    /** Texto de progreso y barra debajo, a todo el ancho. */
    private void drawProgress(GuiGraphics g, Layout l) {
        String text = Component.translatable("gui.gearchecklist.progress",
                summary.obtained(), summary.total(),
                String.format(Locale.ROOT, "%.1f", summary.percent()),
                summary.excluded()).getString();
        g.drawString(font, text, l.left() + PAD, l.progressY(), SUBTLE, false);
        int barLeft = l.left() + PAD;
        int barWidth = l.right() - PAD - barLeft;
        int filled = (int) Math.round(barWidth * summary.percent() / 100.0);
        g.fill(barLeft, l.progressY() + 12, barLeft + barWidth, l.progressY() + 16, BAR_BG);
        g.fill(barLeft, l.progressY() + 12, barLeft + filled, l.progressY() + 16, BAR_FILL);
    }

    private void drawList(GuiGraphics g, Layout l) {
        int viewLeft = l.left() + PAD;
        int viewRight = l.right() - 12;
        g.enableScissor(viewLeft, l.listTop(), viewRight, l.listBottom());
        int first = Math.max(0, (int) (scrollY / ROW_HEIGHT));
        int visible = (l.listBottom() - l.listTop()) / ROW_HEIGHT + 2;
        int last = Math.min(rows.size(), first + visible);
        for (int i = first; i < last; i++) {
            int y = l.listTop() + i * ROW_HEIGHT - (int) scrollY;
            drawRow(g, rows.get(i), y, viewLeft, viewRight);
        }
        g.disableScissor();
    }

    private void drawRow(GuiGraphics g, ChecklistRow row, int y, int viewLeft, int viewRight) {
        int x0 = viewLeft - (int) scrollX;
        if (row instanceof ChecklistRow.ModHeader mod) {
            if (viewMode == ViewMode.MODS) {
                drawModBar(g, mod, y, viewLeft, viewRight);
            } else {
                g.fill(viewLeft, y, viewRight, y + ROW_HEIGHT - 2, ROW_MOD_BG);
                g.drawString(font, (mod.collapsed() ? "[+] " : "[-] ") + mod.modName(), x0 + 6, y + 5, TEXT, false);
                String counts = mod.obtained() + " / " + mod.total();
                g.drawString(font, counts, viewRight - 6 - font.width(counts), y + 5, SUBTLE, false);
            }
        } else if (row instanceof ChecklistRow.SetHeader set) {
            String text = (set.collapsed() ? "[+] " : "[-] ") + setLabel(set.set());
            g.drawString(font, text, x0 + 18, y + 5, SUBTLE, false);
            String counts = set.obtained() + "/" + set.total();
            g.drawString(font, counts, x0 + 18 + font.width(text) + 8, y + 5, DIM, false);
            drawSectionButton(g, set, y, viewRight);
        } else if (row instanceof ChecklistRow.ItemRow item) {
            drawItem(g, item.entry(), item.progress(), x0, y, viewRight);
        }
    }

    /** Fila de mod en la vista de mods: nombre, barra de avance y porcentaje. */
    private void drawModBar(GuiGraphics g, ChecklistRow.ModHeader mod, int y, int viewLeft, int viewRight) {
        g.fill(viewLeft, y, viewRight, y + ROW_HEIGHT - 2, ROW_MOD_BG);
        g.drawString(font, mod.modName(), viewLeft + 6, y + 5, TEXT, false);
        int barRight = viewRight - 110;
        int barLeft = barRight - 150;
        double ratio = mod.total() == 0 ? 0 : (double) mod.obtained() / mod.total();
        g.fill(barLeft, y + 6, barRight, y + 10, BAR_BG);
        g.fill(barLeft, y + 6, barLeft + (int) Math.round(150 * ratio), y + 10, BAR_FILL);
        String counts = mod.obtained() + " / " + mod.total() + "  " + String.format(Locale.ROOT, "%.0f%%", ratio * 100);
        g.drawString(font, counts, barRight + 8, y + 5, SUBTLE, false);
    }

    /** Fila de ítem: casilla, icono, nombre, y a la derecha la fecha y el botón Receta. */
    private void drawItem(GuiGraphics g, CatalogEntry entry, ProgressEntry progress, int x0, int y, int viewRight) {
        int boxX = x0 + 30;
        g.fill(boxX, y + 3, boxX + 12, y + 15, BOX_EDGE);
        g.fill(boxX + 1, y + 4, boxX + 11, y + 14, BOX_FILL);
        if (progress.status() == ItemStatus.OBTAINED) {
            g.fill(boxX + 1, y + 4, boxX + 11, y + 14, SWITCH_ON);
            g.drawString(font, "✓", boxX + 2, y + 4, 0xFF101010, false);
        } else if (progress.status() == ItemStatus.EXCLUDED) {
            g.fill(boxX + 1, y + 4, boxX + 11, y + 14, 0xFF5A2A2A);
            g.drawString(font, "✗", boxX + 2, y + 4, BAD, false);
        }

        ItemStack icon = icon(entry.id());
        if (!icon.isEmpty()) {
            g.renderItem(icon, x0 + 48, y + 1);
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
        if (hasRecipe && y + 1 >= layout.listTop() && y + ROW_HEIGHT - 3 <= layout.listBottom()) {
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

    /** Botón de la cabecera de sección: completa lo visible, o deshace si ya está todo. */
    private void drawSectionButton(GuiGraphics g, ChecklistRow.SetHeader set, int y, int viewRight) {
        int top = y + 1;
        int buttonH = ROW_HEIGHT - 4;
        if (top < layout.listTop() || top + buttonH > layout.listBottom()) {
            return;
        }
        boolean done = SectionActions.allObtained(session.store(), set.visibleIds());
        String text = tr(done ? "gui.gearchecklist.section.undo" : "gui.gearchecklist.section.complete");
        int w = font.width(text) + 14;
        Pill pill = new Pill(viewRight - w - 4, top, w, buttonH, text, done, () -> toggleSection(set));
        pills.add(pill);
        drawPill(g, pill, contains(pill, lastMouseX, lastMouseY));
    }

    private void drawScrollbars(GuiGraphics g, Layout l) {
        int viewH = l.listBottom() - l.listTop();
        int contentH = rows.size() * ROW_HEIGHT;
        int trackX = l.right() - 6;
        g.fill(trackX, l.listTop(), trackX + 4, l.listBottom(), 0xFF202020);
        if (contentH > viewH) {
            int thumb = Math.max(16, viewH * viewH / contentH);
            int thumbY = l.listTop() + (int) ((viewH - thumb) * (scrollY / maxScrollY()));
            g.fill(trackX, thumbY, trackX + 4, thumbY + thumb, 0xFF9E9E9E);
        }

        int viewLeft = l.left() + PAD;
        int trackY = l.footerY() - 7;
        g.fill(viewLeft, trackY, viewLeft + viewWidth(), trackY + 4, 0xFF202020);
        if (contentWidth > viewWidth()) {
            int thumb = Math.max(16, viewWidth() * viewWidth() / contentWidth);
            int thumbX = viewLeft + (int) ((viewWidth() - thumb) * (scrollX / maxScrollX()));
            g.fill(thumbX, trackY, thumbX + thumb, trackY + 4, 0xFF9E9E9E);
        }
    }

    /** Contador a la izquierda y el botón de ayuda a la derecha. */
    private void drawFooter(GuiGraphics g, Layout l) {
        int first = rows.isEmpty() ? 0 : Math.max(0, (int) (scrollY / ROW_HEIGHT)) + 1;
        int visible = Math.max(1, (l.listBottom() - l.listTop()) / ROW_HEIGHT);
        int last = rows.isEmpty() ? 0 : Math.min(rows.size(), first - 1 + visible);
        String counter = Component.translatable("gui.gearchecklist.counter",
                visibleItems, totalItems, first, last, rows.size()).getString();
        g.drawString(font, counter, l.left() + PAD, l.footerY() + 7, SUBTLE, false);
        String source = session.sourceLabel();
        int sourceX = l.left() + PAD + font.width(counter) + 12;
        int sourceMax = l.right() - PAD - 24 - sourceX;
        if (!source.isEmpty() && sourceMax > 30) {
            g.drawString(font, font.plainSubstrByWidth(source, sourceMax), sourceX, l.footerY() + 7, DIM, false);
        }

        Pill help = new Pill(l.right() - PAD - 18, l.footerY() + 3, 18, PILL_H, "?", helpOpen, this::toggleHelp);
        pills.add(help);
        drawPill(g, help, contains(help, lastMouseX, lastMouseY));
    }

    private void drawOverlays(GuiGraphics g, Layout l) {
        if (optionsOpen) {
            drawOptionsPanel(g, l);
        }
        if (helpOpen) {
            drawHelpPanel(g);
        }
        if (openRecipes != null) {
            drawRecipePanel(g);
        }
    }

    /** Panel de Opciones: interruptores de visualización y los botones de respaldo y reinicio. */
    private void drawOptionsPanel(GuiGraphics g, Layout l) {
        int x = l.right() - PAD - PANEL_W;
        int y = l.top() + 26;
        int h = 208;
        panelHits.clear();
        optionsBox = new Hit(x, y, PANEL_W, h, null);
        g.fill(x, y, x + PANEL_W, y + h, CARD_EDGE);
        g.fill(x + 1, y + 1, x + PANEL_W - 1, y + h - 1, PANEL_BG);
        g.drawString(font, tr("gui.gearchecklist.options"), x + 10, y + 8, TEXT, false);

        int row = y + 26;
        row = toggleRow(g, x, row, tr("gui.gearchecklist.opt.hide_obtained"), hideObtained, this::toggleHideObtained);
        row = toggleRow(g, x, row, tr("gui.gearchecklist.opt.hide_excluded"), hideExcluded, this::toggleHideExcluded);
        row = toggleRow(g, x, row, tr("gui.gearchecklist.opt.hide_completed"), hideCompletedMods,
                this::toggleHideCompletedMods);
        row = toggleRow(g, x, row, tr("gui.gearchecklist.craftable"), craftableOnly, this::toggleCraftable);
        row = toggleRow(g, x, row, tr("gui.gearchecklist.opt.near"), ChecklistOptions.nearToasts(),
                this::toggleNearToasts);
        row = toggleRow(g, x, row, tr("gui.gearchecklist.opt.items"), ChecklistOptions.itemToasts(),
                this::toggleItemToasts);
        row = toggleRow(g, x, row, tr("gui.gearchecklist.opt.keep_search"), ChecklistOptions.keepSearch(),
                this::toggleKeepSearch);
        g.fill(x + 10, row + 3, x + PANEL_W - 10, row + 4, SEG_BORDER);
        row += 10;
        row = buttonRow(g, x, row, tr("gui.gearchecklist.backup"), false, this::onBackupClicked, null);
        String resetText = tr(resetArmed ? "gui.gearchecklist.reset_confirm" : "gui.gearchecklist.reset");
        Hit reset = new Hit(x + 10, row, PANEL_W - 20, 16, this::onResetClicked);
        resetHit = reset;
        row = buttonRow(g, x, row, resetText, true, this::onResetClicked, reset);
    }

    private int toggleRow(GuiGraphics g, int x, int row, String label, boolean on, Runnable action) {
        g.drawString(font, label, x + 10, row + 4, TEXT, false);
        int switchX = x + PANEL_W - 10 - 22;
        g.fill(switchX, row + 4, switchX + 22, row + 12, on ? SWITCH_ON : SWITCH_OFF);
        int knobX = on ? switchX + 12 : switchX + 2;
        g.fill(knobX, row + 5, knobX + 8, row + 11, KNOB);
        panelHits.add(new Hit(x + 4, row, PANEL_W - 8, 16, action));
        return row + 18;
    }

    private int buttonRow(GuiGraphics g, int x, int row, String label, boolean danger, Runnable action, Hit given) {
        int bx = x + 10;
        int bw = PANEL_W - 20;
        g.fill(bx, row, bx + bw, row + 16, danger ? DANGER_BORDER : SEG_BORDER);
        g.fill(bx + 1, row + 1, bx + bw - 1, row + 15, SEG_BG);
        g.drawString(font, label, bx + (bw - font.width(label)) / 2, row + 4, danger ? BAD : SUBTLE, false);
        panelHits.add(given != null ? given : new Hit(bx, row, bw, 16, action));
        return row + 20;
    }

    /** Ventana de atajos. Se cierra con un clic o con Escape. */
    private void drawHelpPanel(GuiGraphics g) {
        int x = (width - HELP_W) / 2;
        int y = (height - HELP_H) / 2;
        g.fill(0, 0, width, height, OVERLAY);
        g.fill(x, y, x + HELP_W, y + HELP_H, CARD_EDGE);
        g.fill(x + 1, y + 1, x + HELP_W - 1, y + HELP_H - 1, PANEL_BG);
        g.drawString(font, tr("gui.gearchecklist.help.title"), x + 10, y + 8, TEXT, false);
        String[] lines = {"gui.gearchecklist.help.check", "gui.gearchecklist.help.auto",
                "gui.gearchecklist.help.collapse", "gui.gearchecklist.help.complete",
                "gui.gearchecklist.help.search", "gui.gearchecklist.help.sort", "gui.gearchecklist.help.recipe"};
        for (int i = 0; i < lines.length; i++) {
            g.drawString(font, tr(lines[i]), x + 10, y + 26 + i * 14, SUBTLE, false);
        }
        g.drawString(font, tr("gui.gearchecklist.help.close"), x + 10, y + HELP_H - 14, DIM, false);
    }

    /** Ventana con la receta propia, solo si JEI no está instalado. */
    private void drawRecipePanel(GuiGraphics g) {
        RecipeIndex.Recipe recipe = openRecipes.get(openIndex);
        int panelW = 150;
        int panelH = 110;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;
        g.fill(x, y, x + panelW, y + panelH, 0xF0101010);
        g.fill(x + 1, y + 1, x + panelW - 1, y + panelH - 1, 0xF0202020);
        g.drawString(font, font.plainSubstrByWidth(openTitle, panelW - 16), x + 8, y + 8, TEXT, false);

        List<List<ItemStack>> slots = recipe.slots();
        int columns = Math.max(1, Math.min(3, recipe.width()));
        for (int i = 0; i < slots.size() && i < 9; i++) {
            int sx = x + 8 + (i % columns) * 18;
            int sy = y + 26 + (i / columns) * 18;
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
            panelPrev = new Pill(x + 8, y + panelH - 22, 24, PILL_H, "<", false, () -> { });
            panelNext = new Pill(x + panelW - 32, y + panelH - 22, 24, PILL_H, ">", false, () -> { });
            drawPill(g, panelPrev, contains(panelPrev, lastMouseX, lastMouseY));
            drawPill(g, panelNext, contains(panelNext, lastMouseX, lastMouseY));
            g.drawString(font, counter, x + (panelW - font.width(counter)) / 2, y + panelH - 18, DIM, false);
        }
    }

    private int addPill(GuiGraphics g, int x, int y, String text, boolean selected, Runnable action) {
        Pill pill = new Pill(x, y, font.width(text) + 14, PILL_H, text, selected, action);
        pills.add(pill);
        drawPill(g, pill, contains(pill, lastMouseX, lastMouseY));
        return x + pill.w() + 4;
    }

    /** Segmento de un selector: sin separación, para que parezca un solo control. */
    private int addSeg(GuiGraphics g, int x, int y, String text, boolean selected, Runnable action) {
        Pill pill = new Pill(x, y, font.width(text) + 14, PILL_H, text, selected, action);
        pills.add(pill);
        drawPill(g, pill, contains(pill, lastMouseX, lastMouseY));
        return x + pill.w();
    }

    private int segWidth(String... labels) {
        int total = 0;
        for (String label : labels) {
            total += font.width(label) + 14;
        }
        return total;
    }

    private void drawPill(GuiGraphics g, Pill pill, boolean hovered) {
        int border = pill.selected() ? SEG_SELECTED_BORDER : SEG_BORDER;
        int fill = pill.selected() ? SEG_SELECTED : hovered ? SEG_HOVER : SEG_BG;
        g.fill(pill.x(), pill.y(), pill.x() + pill.w(), pill.y() + pill.h(), border);
        g.fill(pill.x() + 1, pill.y() + 1, pill.x() + pill.w() - 1, pill.y() + pill.h() - 1, fill);
        int textX = pill.x() + (pill.w() - font.width(pill.label())) / 2;
        int textY = pill.y() + (pill.h() - 9) / 2 + 1;
        g.drawString(font, pill.label(), textX, textY, pill.selected() ? TEXT : SUBTLE, false);
    }

    private static boolean contains(Pill pill, double x, double y) {
        return x >= pill.x() && x < pill.x() + pill.w() && y >= pill.y() && y < pill.y() + pill.h();
    }

    private static boolean containsHit(Hit hit, double x, double y) {
        return x >= hit.x() && x < hit.x() + hit.w() && y >= hit.y() && y < hit.y() + hit.h();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (helpOpen) {
                helpOpen = false;
                return true;
            }
            if (openRecipes != null) {
                closeRecipe();
                return true;
            }
            if (optionsOpen) {
                optionsOpen = false;
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (resetHit == null || !containsHit(resetHit, mouseX, mouseY)) {
            resetArmed = false;
        }
        if (helpOpen) {
            helpOpen = false;
            return true;
        }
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
        if (optionsOpen) {
            if (optionsBox != null && containsHit(optionsBox, mouseX, mouseY)) {
                for (Hit hit : panelHits) {
                    if (hit.action() != null && containsHit(hit, mouseX, mouseY)) {
                        hit.action().run();
                        return true;
                    }
                }
                return true;
            }
            optionsOpen = false;
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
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
        if (mouseY < layout.listTop() || mouseY >= layout.listBottom()
                || mouseX < layout.left() + PAD || mouseX > layout.right() - 12) {
            return false;
        }
        int index = (int) ((mouseY - layout.listTop() + scrollY) / ROW_HEIGHT);
        if (index < 0 || index >= rows.size()) {
            return false;
        }
        handleRowClick(rows.get(index), button, hasShiftDown());
        return true;
    }

    private boolean startScrollbarDrag(double mouseX, double mouseY) {
        int trackX = layout.right() - 6;
        if (mouseX >= trackX - 3 && mouseX <= trackX + 7
                && mouseY >= layout.listTop() && mouseY <= layout.listBottom()) {
            drag = Drag.VERTICAL;
            setScrollFromVertical(mouseY);
            return true;
        }
        int trackY = layout.footerY() - 7;
        int viewLeft = layout.left() + PAD;
        if (mouseY >= trackY - 3 && mouseY <= trackY + 7
                && mouseX >= viewLeft && mouseX <= viewLeft + viewWidth()) {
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
        int viewH = layout.listBottom() - layout.listTop();
        double ratio = (mouseY - layout.listTop()) / (double) viewH;
        scrollY = clamp(ratio * maxScrollY(), 0, maxScrollY());
    }

    private void setScrollFromHorizontal(double mouseX) {
        double ratio = (mouseX - (layout.left() + PAD)) / (double) viewWidth();
        scrollX = clamp(ratio * maxScrollX(), 0, maxScrollX());
    }

    private int viewWidth() {
        return Math.max(1, layout.right() - 12 - (layout.left() + PAD));
    }

    private double maxScrollX() {
        return Math.max(0, contentWidth - viewWidth());
    }

    private double maxScrollY() {
        return Math.max(0, rows.size() * ROW_HEIGHT - (layout.listBottom() - layout.listTop()));
    }

    private void clampScroll() {
        scrollY = clamp(scrollY, 0, maxScrollY());
        scrollX = clamp(scrollX, 0, maxScrollX());
    }

    private static double clamp(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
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

    private void setViewMode(ViewMode mode) {
        viewMode = mode;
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

    private void toggleOptions() {
        optionsOpen = !optionsOpen;
    }

    private void toggleHelp() {
        helpOpen = !helpOpen;
    }

    private void toggleHideObtained() {
        hideObtained = !hideObtained;
        rebuild();
    }

    private void toggleHideExcluded() {
        hideExcluded = !hideExcluded;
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

    private void toggleNearToasts() {
        ChecklistOptions.setNearToasts(!ChecklistOptions.nearToasts());
    }

    private void toggleItemToasts() {
        ChecklistOptions.setItemToasts(!ChecklistOptions.itemToasts());
    }

    private void toggleKeepSearch() {
        ChecklistOptions.setKeepSearch(!ChecklistOptions.keepSearch());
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
