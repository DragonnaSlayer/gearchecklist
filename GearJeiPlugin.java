package com.gearchecklist.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;

/** Plugin de JEI. JEI lo descubre por la anotación; si JEI no está instalado, nunca se carga. */
@JeiPlugin
public final class GearJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = new ResourceLocation("gearchecklist", "jei");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        JeiState.setRuntime(jeiRuntime);
    }

    @Override
    public void onRuntimeUnavailable() {
        JeiState.setRuntime(null);
    }
}
