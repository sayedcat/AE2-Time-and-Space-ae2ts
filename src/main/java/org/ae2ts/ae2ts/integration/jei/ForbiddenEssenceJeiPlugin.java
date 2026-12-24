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
import org.ae2ts.ae2ts.compat.faa.*;
import java.util.List;
import java.util.Optional;

@JeiPlugin
public final class ForbiddenEssenceJeiPlugin implements IModPlugin {
    public static final IIngredientType<EssenceKey> TYPE = () -> EssenceKey.class;
    public static final Helper HELPER = new Helper();
    public static final Renderer RENDERER = new Renderer();
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath("ae2ts", "forbidden_essence"); }
    @Override public void registerIngredients(IModIngredientRegistration registration) {
        registerAeConverter();
        // Only advertise the optional integration when the source mod is installed.
        registration.register(TYPE, net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus") ? EssenceKey.VALUES : List.of(), HELPER, RENDERER, EssenceKey.CODEC.codec());
    }
    private static void registerAeConverter() {
        if (!net.neoforged.fml.ModList.get().isLoaded("ae2jeiintegration")) return;
        try {
            var api = Class.forName("tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter");
            var registry = Class.forName("tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters");
            var converter = java.lang.reflect.Proxy.newProxyInstance(api.getClassLoader(), new Class<?>[]{api}, (proxy, method, args) -> switch (method.getName()) {
                case "getIngredientType" -> TYPE;
                case "getIngredientFromStack" -> args[0] instanceof appeng.api.stacks.GenericStack stack && stack.what() instanceof EssenceKey key ? key : null;
                case "getStackFromIngredient" -> args[0] instanceof EssenceKey key ? new appeng.api.stacks.GenericStack(key, 1) : null;
                case "toString" -> "AE2TS forbidden essence ingredient converter";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> throw new UnsupportedOperationException(method.getName());
            });
            registry.getMethod("register", api).invoke(null, converter);
        } catch (ReflectiveOperationException exception) {
            org.slf4j.LoggerFactory.getLogger(ForbiddenEssenceJeiPlugin.class).error("Unable to register AE/JEI forbidden essence ingredient converter", exception);
        }
    }
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGlobalGuiHandler(new HoverHandler());
    }
    public static final class Helper implements IIngredientHelper<EssenceKey> {
        @Override public IIngredientType<EssenceKey> getIngredientType() { return TYPE; }
        @Override public String getDisplayName(EssenceKey key) { return key.getDisplayName().getString(); }
        @Override public String getUniqueId(EssenceKey key, UidContext context) { return key.getId().toString(); }
        @Override public Object getUid(EssenceKey key, UidContext context) { return key.getId(); }
        @Override public ResourceLocation getResourceLocation(EssenceKey key) { return key.getId(); }
        @Override public ItemStack getCheatItemStack(EssenceKey key) { return ItemStack.EMPTY; }
        @Override public EssenceKey copyIngredient(EssenceKey key) { return key; }
        @Override public String getErrorInfo(EssenceKey key) { return key == null ? "null essence" : key.getId().toString(); }
    }
    public static final class Renderer implements IIngredientRenderer<EssenceKey> {
        @Override public void render(GuiGraphics graphics, EssenceKey key) {
            ForbiddenEssenceClient.INSTANCE.drawInGui(Minecraft.getInstance(), graphics, 0, 0, key);
        }
        @Override public List<Component> getTooltip(EssenceKey key, TooltipFlag flag) {
            return List.of(key.getDisplayName());
        }
    }
    public static final class HoverHandler implements IGlobalGuiHandler {
        @Override public java.util.Collection<Rect2i> getGuiExtraAreas(){
            var screen=Minecraft.getInstance().screen;
            if(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> container
                    &&container.getMenu() instanceof TimeForgeMenuAccess forge&&forge.ae2ts$forgeTier()>0)
                return List.of(new Rect2i(container.getGuiLeft()-26,container.getGuiTop(),227,166));
            return List.of();
        }
        @Override public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(
                IClickableIngredientFactory factory, double mouseX, double mouseY) {
            var screen = Minecraft.getInstance().screen;
            if (screen instanceof AEBaseScreen<?> ae) {
                var hit = ae.getStackUnderMouse(mouseX, mouseY);
                // The operation keeps its AE identity; recipe browsing uses the native tier item.
                if(hit!=null&&hit.stack().what() instanceof ForgeUpgradeKey key)
                    return factory.createBuilder(mezz.jei.api.constants.VanillaTypes.ITEM_STACK,key.icon()).buildWithArea(hit.bounds());
                if (hit != null && hit.stack().what() instanceof EssenceKey key)
                    return factory.createBuilder(TYPE, key).buildWithArea(hit.bounds());
            }
            return Optional.empty();
        }
    }
}

