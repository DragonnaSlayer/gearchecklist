package com.gearchecklist.client;

import com.gearchecklist.catalog.Catalog;
import com.gearchecklist.catalog.CatalogEntry;
import com.gearchecklist.catalog.GearSet;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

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
 * Arriba: categorías (solo las que tienen ítems), sub-filtros y estado (todos, conseguidos, descartados, pendientes).
 * Clic izq: ✓ · Clic der: ✗ · Shift + clic izq: automático · Clic en cabecera: plegar
 * Botón de sección: completa o deshace lo visible de esa sección.
 * Búsqueda: texto, @mod, #set, $categoría o pieza.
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

    private static final int TEXT = 0xFFFFFF;
    private static final int SUBTLE = 0xE0E0E0;
    private static final int DIM = 0x8C8C8C;
    private static final int OK = 0x55FF55;
    private static final int BAD = 0xFF5555;

    private static final GearCategory[] TAB_ORDER = {
            GearCategory.ARMOR, GearCategory.WEAPON, GearCategory.TOOL,
            GearCategory.CURIO, GearCategory.SHIELD, GearCategory.MUSIC};

    private enum Drag { NONE, VERTICAL, HORIZONTAL }

    /** Botón dibujado a mano: pestañas, sub-filtros, estados y botones de sección. */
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
    private static SortMode lastSort = SortMode.GAME_ORDER;
    private SortMode sortMode = lastSort;
    private Pill sortButton;
    private Set<GearCategory> presentCategories = Set.of();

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
        rows = ChecklistFilter.build(catalog, store, new ChecklistFilter.Options(
                query, hideObtained, hideExcluded, collapsed, category, piece, statusView, sortMode,
                new Labels(this::categoryLabel, this::pieceLabel)));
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

        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Solo muestra las categorías que tienen ítems: si Curios no está instalado, su pestaña no aparece. */
    private void drawCategoryRow(GuiGraphics g) {
        int x = addPill(g, MARGIN, CATEGORY_Y, tr("gui.gearchecklist.tab.all"), category == null,
                () -> selectCategory(null));
        for (GearCategory tab : TAB_ORDER) {
            if (!presentCategories.contains(tab)) {
                continue;
            }
            x = addPill(g, x, CATEGORY_Y, tr("gui.gearchecklist.tab." + key(tab)), category == tab,
                    () -> selectCategory(tab));
        }
    }

    private void drawPieceRow(GuiGraphics g) {
        if (category == null) {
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

    private void drawStatusRow(GuiGraphics g) {
        int x = MARGIN;
        for (StatusView view : StatusView.values()) {
            x = addPill(g, x, STATUS_Y, tr("gui.gearchecklist.status." + view.name().toLowerCase(Locale.ROOT)),
                    statusView == view, () -> selectStatus(view));
        }
    }

    private int addPill(GuiGraphics g, int x, int y, String text, boolean selected, Runnable action) {
        Pill pill = new Pill(x, y, font.width(text) + 16, PILL_H, text, selected, action);
        pills.add(pill);
        drawPill(g, pill, contains(pill, lastMouseX, lastMouseY));
        return x + pill.w() + 4;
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
            g.fill(MARGIN, y, viewRight, y + ROW_HEIGHT - 2, 0xFF2A2A3A);
            String text = (mod.collapsed() ? "[+] " : "[-] ")
                    + mod.modName() + "  " + mod.obtained() + "/" + mod.total();
            g.drawString(font, text, x0 + 4, y + 4, TEXT, false);
        } else if (row instanceof ChecklistRow.SetHeader set) {
            String text = (set.collapsed() ? "[+] " : "[-] ")
                    + setLabel(set.set()) + "  " + set.obtained() + "/" + set.total();
            g.drawString(font, text, x0 + 8, y + 4, SUBTLE, false);
            drawSectionButton(g, set, y, viewRight, bottom);
        } else if (row instanceof ChecklistRow.ItemRow item) {
            drawItem(g, item.entry(), item.progress(), x0, y, viewRight);
        }
    }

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

    private void drawFooter(GuiGraphics g) {
        int bottom = listBottom();
        int first = rows.isEmpty() ? 0 : Math.max(0, (int) (scrollY / ROW_HEIGHT)) + 1;
        int last = rows.isEmpty() ? 0
                : Math.min(rows.size(), first - 1 + Math.max(1, (bottom - LIST_TOP) / ROW_HEIGHT));
        String counter = Component.translatable("gui.gearchecklist.counter",
                visibleItems, totalItems, first, last, rows.size()).getString();
        g.drawString(font, counter, MARGIN, height - 28, SUBTLE, false);
        g.drawString(font, tr("gui.gearchecklist.hint"), MARGIN, height - 16, DIM, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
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
