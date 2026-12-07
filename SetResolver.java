package com.gearchecklist.catalog;

import com.gearchecklist.domain.GearCategory;
import com.gearchecklist.domain.GearPiece;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Obtiene el set (material), la pieza (tipo) y si un nombre debe excluirse.
 * "iron_helmet" → ARMOR / iron / HELMET.   "helmet_of_darkness" → ARMOR / darkness / HELMET.
 * "whisper_staff" → WEAPON / sin material / STAFF.
 * "extinction_spear_inventory" → excluido (variante de inventario, duplicaría el ítem).
 *
 * Si el mod expone el material real de la armadura (ArmorMaterial), ese material manda.
 */
public final class SetResolver {

    /** Palabras de tipo que se reconocen en cualquier posición del nombre. */
    private static final Map<String, GearPiece> PIECE_TOKENS = Map.ofEntries(
            Map.entry("helmet", GearPiece.HELMET), Map.entry("cap", GearPiece.HELMET),
            Map.entry("hood", GearPiece.HELMET), Map.entry("hat", GearPiece.HELMET),
            Map.entry("mask", GearPiece.HELMET),
            Map.entry("chestplate", GearPiece.CHESTPLATE), Map.entry("chest", GearPiece.CHESTPLATE),
            Map.entry("tunic", GearPiece.CHESTPLATE), Map.entry("breastplate", GearPiece.CHESTPLATE),
            Map.entry("robe", GearPiece.CHESTPLATE),
            Map.entry("leggings", GearPiece.LEGGINGS), Map.entry("pants", GearPiece.LEGGINGS),
            Map.entry("greaves", GearPiece.LEGGINGS), Map.entry("trousers", GearPiece.LEGGINGS),
            Map.entry("boots", GearPiece.BOOTS), Map.entry("shoes", GearPiece.BOOTS),
            Map.entry("pickaxe", GearPiece.PICKAXE), Map.entry("pick", GearPiece.PICKAXE),
            Map.entry("axe", GearPiece.AXE),
            Map.entry("shovel", GearPiece.SHOVEL), Map.entry("spade", GearPiece.SHOVEL),
            Map.entry("hoe", GearPiece.HOE),
            Map.entry("shears", GearPiece.SHEARS),
            Map.entry("sword", GearPiece.SWORD), Map.entry("katana", GearPiece.SWORD),
            Map.entry("rapier", GearPiece.SWORD), Map.entry("dagger", GearPiece.SWORD),
            Map.entry("blade", GearPiece.SWORD), Map.entry("sabre", GearPiece.SWORD),
            Map.entry("saber", GearPiece.SWORD), Map.entry("claymore", GearPiece.SWORD),
            Map.entry("falchion", GearPiece.SWORD), Map.entry("scimitar", GearPiece.SWORD),
            Map.entry("cutlass", GearPiece.SWORD), Map.entry("knife", GearPiece.SWORD),
            Map.entry("bow", GearPiece.RANGED), Map.entry("crossbow", GearPiece.RANGED),
            Map.entry("longbow", GearPiece.RANGED), Map.entry("shortbow", GearPiece.RANGED),
            Map.entry("staff", GearPiece.STAFF), Map.entry("wand", GearPiece.STAFF),
            Map.entry("spear", GearPiece.POLEARM), Map.entry("glaive", GearPiece.POLEARM),
            Map.entry("halberd", GearPiece.POLEARM), Map.entry("scythe", GearPiece.POLEARM),
            Map.entry("trident", GearPiece.POLEARM), Map.entry("lance", GearPiece.POLEARM),
            Map.entry("pike", GearPiece.POLEARM), Map.entry("naginata", GearPiece.POLEARM));

    /** Palabras que indican arma por nombre: las de tipo arma más algunas genéricas. */
    private static final Set<String> WEAPON_TOKENS = buildWeaponTokens();

    /** Palabras que no forman parte del material ni del tipo. */
    private static final Set<String> STOPWORDS = Set.of(
            "of", "the", "de", "del", "la", "el", "a", "and", "y", "set", "suit", "gear",
            "armor", "armour", "armadura", "shield", "tool", "tools", "weapon", "weapons",
            "curio", "curios");

    /** Palabras que marcan una variante de otro ítem (inventario, placeholder…). Se excluyen para no duplicar. */
    private static final Set<String> VARIANT_TOKENS = Set.of(
            "inventory", "display", "icon", "placeholder", "dummy", "debug", "test");

    private SetResolver() {
    }

    private static Set<String> buildWeaponTokens() {
        Set<String> weapon = new HashSet<>();
        for (Map.Entry<String, GearPiece> entry : PIECE_TOKENS.entrySet()) {
            if (entry.getValue().category() == GearCategory.WEAPON) {
                weapon.add(entry.getKey());
            }
        }
        weapon.add("mace");
        weapon.add("flail");
        weapon.add("battle");
        return Set.copyOf(weapon);
    }

    /** Partes del nombre en minúsculas, separadas por guion bajo o espacio. */
    public static List<String> tokens(String path) {
        List<String> out = new ArrayList<>();
        for (String part : path.toLowerCase(Locale.ROOT).split("[_\\s]+")) {
            if (!part.isEmpty()) {
                out.add(part);
            }
        }
        return out;
    }

    /** True si alguna parte del nombre es una palabra de arma. */
    public static boolean looksLikeWeapon(String path) {
        for (String token : tokens(path)) {
            if (WEAPON_TOKENS.contains(token)) {
                return true;
            }
        }
        return false;
    }

    /**
     * True si el nombre corresponde a algo que no debe listarse:
     * variantes de inventario y huevos de spawn (incluidos los ataques de jefe, que salen como huevos).
     */
    public static boolean isExcludedName(String path) {
        List<String> parts = tokens(path);
        for (String part : parts) {
            if (VARIANT_TOKENS.contains(part)) {
                return true;
            }
        }
        return parts.contains("spawn") && parts.contains("egg");
    }

    /**
     * Pieza del ítem dentro de su categoría. Nulo para SHIELD, CURIO y MUSIC, que no tienen sub-filtros.
     * Si no reconoce la palabra, cae en la pieza comodín "otros" de su categoría.
     */
    public static GearPiece pieceOf(GearCategory category, String path) {
        if (GearPiece.otherFor(category) == null) {
            return null;
        }
        for (String token : tokens(path)) {
            GearPiece piece = PIECE_TOKENS.get(token);
            if (piece != null && piece.category() == category) {
                return piece;
            }
        }
        return GearPiece.otherFor(category);
    }

    /**
     * Set del ítem. Los discos no tienen material: van todos en una sola sección por mod.
     * Para el resto, el material preferido (el del mod) manda; si no existe, se toma del nombre.
     */
    public static GearSet resolve(GearCategory category, String path, String preferredMaterial) {
        if (category == GearCategory.MUSIC) {
            return new GearSet(category, null);
        }
        String material = cleanMaterial(preferredMaterial);
        if (material == null) {
            material = materialFromName(category, path);
        }
        return new GearSet(category, material);
    }

    private static String materialFromName(GearCategory category, String path) {
        List<String> rest = new ArrayList<>();
        boolean pieceRemoved = false;
        for (String token : tokens(path)) {
            GearPiece piece = PIECE_TOKENS.get(token);
            if (!pieceRemoved && piece != null && piece.category() == category) {
                pieceRemoved = true;
                continue;
            }
            if (STOPWORDS.contains(token)) {
                continue;
            }
            rest.add(token);
        }
        return rest.isEmpty() ? null : String.join("_", rest);
    }

    static String cleanMaterial(String raw) {
        if (raw == null) {
            return null;
        }
        String cleaned = raw.trim().toLowerCase(Locale.ROOT).replace(':', '_').replace(' ', '_');
        return cleaned.isEmpty() ? null : cleaned;
    }
}
