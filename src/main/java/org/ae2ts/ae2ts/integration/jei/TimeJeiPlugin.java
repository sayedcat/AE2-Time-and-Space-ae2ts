package org.ae2ts.ae2ts.integration.jei;

import appeng.client.gui.AEBaseScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGlobalGuiHandler;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.ae2ts.ae2ts.substance.*;
import java.util.List;
import java.util.Optional;

@JeiPlugin
public final class TimeJeiPlugin implements IModPlugin {
    public static final IIngredientType<TimeKey> TYPE = () -> TimeKey.class;
    public static final Helper HELPER = new Helper();
    public static final Renderer RENDERER = new Renderer();
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath("ae2ts", "time_substance"); }
    @Override public void registerIngredients(IModIngredientRegistration registration) {
        registerAeConverter();
        registration.register(TYPE, List.of(), HELPER, RENDERER, TimeKey.MAP_CODEC.codec());
    }
    private static void registerAeConverter() {
        if (!net.neoforged.fml.ModList.get().isLoaded("ae2jeiintegration")) return;
        try {
            var api = Class.forName("tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter");
            var registry = Class.forName("tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters");
            var converter = java.lang.reflect.Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api}, (proxy, method, args) -> switch (method.getName()) {
                case "getIngredientType" -> TYPE;
                case "getIngredientFromStack" -> args[0] instanceof appeng.api.stacks.GenericStack stack && stack.what() == TimeKey.INSTANCE ? TimeKey.INSTANCE : null;
                // A display/filter icon has no quantity. A stock request needs one full B, not 0 or 1 mB.
                case "getStackFromIngredient" -> args[0] == TimeKey.INSTANCE ? new appeng.api.stacks.GenericStack(TimeKey.INSTANCE, 1000) : null;
                case "toString" -> "AE2TS time ingredient converter";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> throw new UnsupportedOperationException(method.getName());
            });
            registry.getMethod("register", api).invoke(null, converter);
        } catch (ReflectiveOperationException exception) {
            org.slf4j.LoggerFactory.getLogger(TimeJeiPlugin.class).error("Unable to register AE/JEI time ingredient converter", exception);
        }
    }
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGlobalGuiHandler(new HoverHandler());
    }
    public static final class Helper implements IIngredientHelper<TimeKey> {
        @Override public IIngredientType<TimeKey> getIngredientType() { return TYPE; }
        @Override public String getDisplayName(TimeKey key) { return key.getDisplayName().getString(); }
        @Override public String getUniqueId(TimeKey key, UidContext context) { return TimeKey.ID.toString(); }
        @Override public Object getUid(TimeKey key, UidContext context) { return TimeKey.ID; }
        @Override public ResourceLocation getResourceLocation(TimeKey key) { return TimeKey.ID; }
        @Override public ItemStack getCheatItemStack(TimeKey key) { return ItemStack.EMPTY; }
        @Override public TimeKey copyIngredient(TimeKey key) { return key; }
        @Override public String getErrorInfo(TimeKey key) { return key == null ? "null time" : TimeKey.ID.toString(); }
    }
    public static final class Renderer implements IIngredientRenderer<TimeKey> {
        @Override public void render(GuiGraphics graphics, TimeKey key) {
            TimeSubstanceClient.INSTANCE.drawInGui(Minecraft.getInstance(), graphics, 0, 0, key);
        }
        @Override public List<Component> getTooltip(TimeKey key, TooltipFlag flag) {
            return List.of(key.getDisplayName());
        }
    }
    public static final class HoverHandler implements IGlobalGuiHandler {
        @Override public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(
                IClickableIngredientFactory factory, double mouseX, double mouseY) {
            var screen = Minecraft.getInstance().screen;
            if (screen instanceof TimeDisplay time) {
                Rect2i bounds = time.timeBounds();
                if (bounds != null && bounds.contains((int) mouseX, (int) mouseY))
                    return factory.createBuilder(TYPE, TimeKey.INSTANCE).buildWithArea(bounds);
            }
            if (screen instanceof AEBaseScreen<?> ae) {
                var hit = ae.getStackUnderMouse(mouseX, mouseY);
                if (hit != null && hit.stack().what() == TimeKey.INSTANCE)
                    return factory.createBuilder(TYPE, TimeKey.INSTANCE).buildWithArea(hit.bounds());
            }
            return Optional.empty();
        }
    }
}
