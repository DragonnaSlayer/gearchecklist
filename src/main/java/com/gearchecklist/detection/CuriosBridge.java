package com.gearchecklist.detection;

import com.gearchecklist.GearChecklist;
import com.gearchecklist.util.ItemIds;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

/**
 * Integración opcional con Curios por reflexión: no hay dependencia de compilación.
 * Si Curios no está instalado, o su API no coincide, este puente devuelve vacío
 * y el resto del mod sigue funcionando.
 */
public final class CuriosBridge {

    private static final String MOD_ID = "curios";
    private static final String API_CLASS = "top.theillusivec4.curios.api.CuriosApi";
    private static final String CAPABILITY_CLASS = "top.theillusivec4.curios.api.CuriosCapability";

    private static boolean warned;

    private CuriosBridge() {
    }

    public static boolean isLoaded() {
        return ModList.get() != null && ModList.get().isLoaded(MOD_ID);
    }

    /** Ids de los ítems que el jugador tiene equipados en slots de Curios. */
    public static Set<String> equippedIds(Player player) {
        Set<String> ids = new HashSet<>();
        if (!isLoaded()) {
            return ids;
        }
        try {
            Object helper = helper();
            Method getEquipped = helper.getClass().getMethod("getEquippedCurios", LivingEntity.class);
            getEquipped.setAccessible(true);
            Object handler = getEquipped.invoke(helper, player);
            if (handler instanceof IItemHandler items) {
                for (int slot = 0; slot < items.getSlots(); slot++) {
                    ItemStack stack = items.getStackInSlot(slot);
                    if (!stack.isEmpty()) {
                        ItemIds.of(stack.getItem()).ifPresent(ids::add);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            warnOnce(e);
        }
        return ids;
    }

    /** True si el ítem puede equiparse en Curios. */
    public static boolean isCurio(Item item) {
        if (!isLoaded()) {
            return false;
        }
        try {
            if (hasCurioCapability(item)) {
                return true;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            warnOnce(e);
        }
        return hasCurioTag(item);
    }

    private static boolean hasCurioCapability(Item item) throws ReflectiveOperationException {
        Field field = Class.forName(CAPABILITY_CLASS).getField("ITEM");
        Capability<?> capability = (Capability<?>) field.get(null);
        return new ItemStack(item).getCapability(capability).isPresent();
    }

    /** Los ítems de Curios también se identifican por etiquetas del espacio "curios". */
    private static boolean hasCurioTag(Item item) {
        try {
            return item.builtInRegistryHolder()
                    .tags()
                    .anyMatch(tag -> MOD_ID.equals(tag.location().getNamespace()));
        } catch (RuntimeException e) {
            warnOnce(e);
            return false;
        }
    }

    private static Object helper() throws ReflectiveOperationException {
        Method getHelper = Class.forName(API_CLASS).getMethod("getCuriosHelper");
        return getHelper.invoke(null);
    }

    private static void warnOnce(Exception e) {
        if (!warned) {
            warned = true;
            GearChecklist.LOGGER.warn("Curios no respondió como se esperaba; sus ítems no se detectarán", e);
        }
    }
}
