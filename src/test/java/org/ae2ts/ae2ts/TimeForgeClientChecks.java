package org.ae2ts.ae2ts;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.compat.faa.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.nio.file.*;

@mezz.jei.api.JeiPlugin @EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class TimeForgeClientChecks implements mezz.jei.api.IModPlugin {
    private static mezz.jei.api.runtime.IJeiRuntime jei;
    @Override public net.minecraft.resources.ResourceLocation getPluginUid(){return net.minecraft.resources.ResourceLocation.parse("ae2ts:time_forge_checks");}
    @Override public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime){jei=runtime;}
    private static boolean done,opened;private static int stage,frames;private static long deadline,changed;
    private static java.util.concurrent.CompletableFuture<Void> work;private static final StringBuilder report=new StringBuilder();
    private static final BlockPos P=new BlockPos(300,190,0);
    private static appeng.parts.encoding.PatternEncodingTerminalPart terminal;
    private static int jadeTier=1;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);report.append("PASS ").append(message).append('\n');}
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> action){var mc=Minecraft.getInstance();var id=mc.player.getUUID();work=new java.util.concurrent.CompletableFuture<>();mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception{
        var mc=Minecraft.getInstance();if(done||!Boolean.getBoolean("ae2ts.timeForgeChecks")||mc.getOverlay()!=null)return;
        try{
            mc.options.pauseOnLostFocus=false;
            if(!opened){opened=true;deadline=System.nanoTime()+240_000_000_000L;org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1280,800);org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),10,10);mc.createWorldOpenFlows().openWorld("FlowScreenCheck",mc::stop);return;}
            if(System.nanoTime()>deadline)throw new AssertionError("Timeout stage "+stage);if(mc.level==null||mc.player==null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;changed=System.nanoTime();}
            if(++frames<30||System.nanoTime()-changed<1_000_000_000L)return;
            if(stage==0){server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.connection.teleport(300.5,191,5.5,180,0);
                try(var input=Minecraft.getInstance().getResourceManager().getResource(net.minecraft.resources.ResourceLocation.parse("ae2ts:lang/zh_cn.json")).orElseThrow().open()){
                    var language=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input,java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
                    check(language.get("gui.ae2ts.time_forge.tier").getAsString().equals("目标配方未达到锻炉等级"),"Chinese tier diagnostic exactly matches requested text");
                }catch(java.io.IOException e){throw new RuntimeException(e);}
                for(int i=0;i<2;i++){
                    var pos=P.east(i*16);var host=TimeForgeGameTests.altar(p.serverLevel(),pos,3);host.ae2ts$timeForge().infiltrated=true;host.ae2ts$timeForge().install((i==0?ConjugatePatternProviderRegistration.ITEM:ConjugatePatternProviderRegistration.EXTENDED_ITEM).toStack(),p);
                    TimeForgeGameTests.compactPedestals(host);
                    host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeForge().capacity()-1,TimeForgeGameTests.pattern(p.level()));host.getLogic().updatePatterns();
                    p.serverLevel().setBlockAndUpdate(pos.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                }
            });stage=1;return;}
            if(stage==1||stage==3){boolean extended=stage==3;server(p->{p.closeContainer();p.connection.teleport(extended?316.5:300.5,191,5.5,180,0);var host=(TimeForgeHost)p.serverLevel().getBlockEntity(extended?P.east(16):P);p.openMenu((net.minecraft.world.MenuProvider)host);});stage++;return;}
            if(stage==2||stage==4){
                if(!(mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen)||!(screen.getMenu() instanceof TimeForgeMenuAccess access))return;
                var menu=screen.getMenu();check(menu.getClass().getName().equals("com.stal111.forbidden_arcanus.common.inventory.HephaestusForgeMenu"),"Original FAA menu retained stage "+stage);
                check(mc.screen.getClass().getName().equals("com.stal111.forbidden_arcanus.client.gui.screen.HephaestusForgeScreen"),"Original native screen retained stage "+stage);
                check(access.ae2ts$forgeTier()==(stage==2?1:2),"Embedded tier synced stage "+stage);
                check(menu.slots.size()==45,"Native forge keeps only original slots");
                var entry=screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button btn&&btn.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable("gui.ae2ts.time_forge.patterns").getString())).findFirst().orElseThrow();
                var button=(net.minecraft.client.gui.components.Button)entry;
                check(button.visible&&button.getX()==screen.getGuiLeft()-26&&button.getY()==screen.getGuiTop()+67,"Pattern button joins native left tab");
                screenshot(stage==2?"time-forge-base.png":"time-forge-extended.png");
                check(screen.mouseClicked(button.getX()+12,button.getY()+12,0),"Actual entry click handled");
                stage=stage==2?20:40;frames=0;changed=System.nanoTime();return;
            }
            if(stage==20||stage==40){
                if(!(mc.screen instanceof TimeForgePatternScreen screen))return;
                var menu=(TimeForgePatternMenu)screen.getMenu();
                check(menu.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN).stream().filter(s->s.isActive()).count()==36,"Exactly 36 visible patterns in separate AE screen");
                check(menu.getSlots(appeng.menu.SlotSemantics.STORAGE).size()==9,"Nine native provider return slots");
                check(screen.children().stream().filter(w->w instanceof appeng.client.gui.widgets.SettingToggleButton).count()>=2,"Native blocking and crafting lock controls retained");
                if(stage==20){
                    check(!menu.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN).get(35).getItem().isEmpty(),"Base last pattern sync");
                    screenshot("time-forge-patterns.png");
                    server(p->{var host=(TimeForgeHost)p.serverLevel().getBlockEntity(P);TimeForgeAccess.main(host,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,2));
                        var manager=TimeForgeAccess.call(host,"getEssenceManager");TimeForgeAccess.call(manager,"setBlood",11);TimeForgeAccess.call(manager,"setSouls",12);TimeForgeAccess.call(manager,"setExperience",13);TimeForgeAccess.call(manager,"setAureal",14);
                    });
                    // Use the real setting button packet, then verify server/client state and return.
                    var toggle=screen.children().stream().filter(w->w instanceof appeng.client.gui.widgets.ServerSettingToggleButton<?> btn&&btn.getSetting()==appeng.api.config.Settings.BLOCKING_MODE).findFirst().orElseThrow();
                    ((net.minecraft.client.gui.components.Button)toggle).onPress();stage=21;frames=0;changed=System.nanoTime();return;
                }
                menu.selectPage(1);stage=5;changed=System.nanoTime();frames=0;return;
            }
            if(stage==21){
                var menu=(TimeForgePatternMenu)mc.player.containerMenu;if(menu.getBlockingMode()!=appeng.api.config.YesNo.YES)return;
                check(true,"Actual blocking button synchronizes enabled setting");screenshot("time-forge-blocking.png");
                var screen=(TimeForgePatternScreen)mc.screen;
                var back=(net.minecraft.client.gui.components.Button)screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().equals(net.minecraft.network.chat.Component.translatable("gui.ae2ts.time_forge.return_network").getString())).findFirst().orElseThrow();
                check(screen.mouseClicked(back.getX()+7,back.getY()+7,0),"Actual return network button click handled");stage=22;frames=0;changed=System.nanoTime();return;
            }
            if(stage==22){if(!(mc.player.containerMenu instanceof TimeForgePatternMenu m)||m.returnStatus.isEmpty())return;
                check(m.returnStatus.equals("returned"),"Return network action acknowledged while staying in provider screen");
                check(m.getSlots(appeng.menu.SlotSemantics.STORAGE).stream().filter(s->s.hasItem()).count()==5,"Actual client return slots show item and four essences");
                screenshot("time-forge-return-network.png");
                server(p->{var host=(TimeForgeHost)p.serverLevel().getBlockEntity(P);
                    check(TimeForgeAccess.main(host).isEmpty(),"Real UI action emptied native center");
                    check(TimeForgeGameTests.returned(host,appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND))==2,"Real UI action returned two diamonds");
                    for(int i=0;i<4;i++){var key=EssenceKey.VALUES.get(i);check(TimeForgeGameTests.returned(host,key)==11+i&&TimeForgeAccess.essence(TimeForgeAccess.call(host,"getEssences"),key)==0,"Real UI action conserved "+key.name());}
                });stage=3;return;}
            if(stage==5){var screen=(TimeForgePatternScreen)mc.screen;var menu=(TimeForgePatternMenu)screen.getMenu();if(menu.page!=1)return;
                var patterns=menu.getSlots(appeng.menu.SlotSemantics.ENCODED_PATTERN);
                check(patterns.get(71).isActive()&&!patterns.get(71).getItem().isEmpty(),"Extended last pattern on second page sync");check(!patterns.getFirst().isActive(),"First page inactive on both sides");screenshot("time-forge-extended-patterns.png");
                server(p->{var menuServer=(TimeForgePatternMenu)p.containerMenu;check(menuServer.page==1,"Server validates page change");
                    var host=(TimeForgeHost)p.serverLevel().getBlockEntity(P.east(16));var pat=host.getLogic().getAvailablePatterns().getFirst();var inputs=org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pat);var plan=TimeForgeAccess.plan(host,pat,inputs);
                    check(host.getLogic().pushPattern(pat,inputs),"Native client world starts actual ritual: plan="+plan.status()+", online="+host.getActionableNode().isActive()+", active="+TimeForgeAccess.active(host));
                });stage=6;return;
            }
            if(stage==6){server(p->{var host=(TimeForgeHost)p.serverLevel().getBlockEntity(P.east(16));check(TimeForgeAccess.active(host),"Real client world native ritual active");p.closeContainer();});stage=7;return;}
            if(stage==7){var host=(TimeForgeHost)mc.level.getBlockEntity(P.east(16));if(host==null)return;check(host.ae2ts$timeForge().installed()&&host.ae2ts$timeForge().infiltrated,"Original client BE syncs installed state");
                check(TimeForgeAccess.pedestals(host).stream().filter(p->(boolean)TimeForgeAccess.call(p,"hasStack")).count()==4,"Four delivered pedestal ingredients actually synchronize to client");screenshot("time-forge-ritual.png");
                server(p->{var l=p.serverLevel();var cable=P.west(2);appeng.api.parts.PartHelper.setPart(l,cable,null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));terminal=appeng.api.parts.PartHelper.setPart(l,cable,net.minecraft.core.Direction.SOUTH,null,appeng.core.definitions.AEParts.PATTERN_ENCODING_TERMINAL.get());l.setBlockAndUpdate(cable.above(),appeng.core.definitions.AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                    terminal.getLogic().setMode(appeng.parts.encoding.EncodingMode.PROCESSING);terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());
                });stage=8;return;
            }
            if(stage==8){server(p->{p.closeContainer();check(appeng.menu.MenuOpener.open(appeng.menu.me.items.PatternEncodingTermMenu.TYPE,p,appeng.menu.locator.MenuLocators.forPart(terminal)),"Open actual AE pattern encoding terminal");});stage=9;return;}
            if(stage==9){if(!(mc.screen instanceof appeng.client.gui.me.items.PatternEncodingTermScreen screen)||jei==null)return;
                transfer(screen.getMenu());stage=10;frames=0;changed=System.nanoTime();return;
            }
            if(stage==10){server(p->{var menu=(appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu;check(terminal.getLogic().getEncodedInputInv().getStack(0)!=null,"Real JEI transfer delivered native ritual input slots");var previews=new appeng.api.stacks.KeyCounter();for(var slot:menu.getProcessingInputSlots()){var g=appeng.api.stacks.GenericStack.fromItemStack(slot.getItem());if(g!=null)previews.add(g.what(),g.amount());}
                check(previews.get(EssenceKey.BLOOD)==1000&&previews.get(EssenceKey.SOULS)==1&&previews.get(EssenceKey.AUREAL)==82,"Essences visible in actual terminal before encoding: "+java.util.Arrays.toString(java.util.stream.StreamSupport.stream(previews.spliterator(),false).map(e->e.getKey()+"="+e.getLongValue()).toArray())+", raw="+terminal.getLogic().getEncodedInputInv().keySet());menu.encode();
                var encoded=terminal.getLogic().getEncodedPatternInv().getStackInSlot(0);check(!encoded.isEmpty(),"Actual terminal consumes blank pattern and encodes");var pattern=appeng.api.crafting.PatternDetailsHelper.decodePattern(encoded,p.level());var counters=org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern);var all=new appeng.api.stacks.KeyCounter();for(var c:counters)all.addAll(c);
                check(all.get(EssenceKey.BLOOD)==1000&&all.get(EssenceKey.SOULS)==1&&all.get(EssenceKey.AUREAL)==82,"Actual JEI ritual pattern includes native abstract essence costs");
                check(all.get(appeng.api.stacks.AEItemKey.of(net.minecraft.world.item.Items.DIAMOND))==1,"JEI encoding keeps real central ingredient");
            });stage=11;return;}
            if(stage==11){screenshot("time-forge-jei-pattern.png");server(p->{terminal.getLogic().getEncodedPatternInv().setItemDirect(0,net.minecraft.world.item.ItemStack.EMPTY);terminal.getLogic().getBlankPatternInv().setItemDirect(0,appeng.core.definitions.AEItems.BLANK_PATTERN.stack());});stage=12;return;}
            if(stage==12){transferUpgrade(((appeng.client.gui.me.items.PatternEncodingTermScreen)mc.screen).getMenu());stage=13;frames=0;changed=System.nanoTime();return;}
            if(stage==13){
                var menu=(appeng.menu.me.items.PatternEncodingTermMenu)mc.player.containerMenu;var counts=new appeng.api.stacks.KeyCounter();for(var slot:menu.getProcessingInputSlots()){var g=appeng.api.stacks.GenericStack.fromItemStack(slot.getItem());if(g!=null)counts.add(g.what(),g.amount());}
                check(counts.get(EssenceKey.BLOOD)==6000&&counts.get(EssenceKey.SOULS)==10&&counts.get(EssenceKey.AUREAL)==500,"Upgrade JEI input preview shows exact essence quantities");
                check(counts.keySet().stream().noneMatch(k->TimeForgeAccess.forgeItemTier(k)>0),"Upgrade JEI input excludes lower forge");
                check(appeng.api.stacks.GenericStack.fromItemStack(menu.getProcessingOutputSlots()[0].getItem()).what()==ForgeUpgradeKey.of(2),"Upgrade preview says in-place upgrade");
                for(int tier=2;tier<=5;tier++)check(ForgeUpgradeKey.of(tier).getDisplayName().getString().equals(net.minecraft.network.chat.Component.translatable("block.ae2ts.time_forge_tier_"+tier).getString()),"Terminal upgrade entry named by target forge tier "+tier);
                var slot=menu.getProcessingOutputSlots()[0];var screen=(appeng.client.gui.me.items.PatternEncodingTermScreen)mc.screen;
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),(screen.getGuiLeft()+slot.x+8)*mc.getWindow().getGuiScale(),(screen.getGuiTop()+slot.y+8)*mc.getWindow().getGuiScale());
                stage=23;frames=0;changed=System.nanoTime();return;
            }
            if(stage==23){
                var screen=(appeng.client.gui.me.items.PatternEncodingTermScreen)mc.screen;var slot=((appeng.menu.me.items.PatternEncodingTermMenu)screen.getMenu()).getProcessingOutputSlots()[0];
                var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());screen.render(graphics,screen.getGuiLeft()+slot.x+8,screen.getGuiTop()+slot.y+8,0);graphics.flush();
                var hit=jei.getScreenHelper().getClickableIngredientUnderMouse(screen,screen.getGuiLeft()+slot.x+8,screen.getGuiTop()+slot.y+8)
                        .filter(c->c.getIngredient() instanceof net.minecraft.world.item.ItemStack stack&&stack.is(ForgeUpgradeKey.of(2).icon().getItem())).findFirst().orElseThrow();
                check(true,"Real JEI hover resolves upgrade operation to native tier-2 forge item");
                screenshot("time-forge-upgrade-preview.png");
                jei.getRecipesGui().show(jei.getJeiHelpers().getFocusFactory().createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT,mezz.jei.api.constants.VanillaTypes.ITEM_STACK,ForgeUpgradeKey.of(2).icon()));stage=24;return;
            }
            if(stage==24){
                check(mc.screen.getClass().getName().contains("RecipesGui"),"Native upgrade recipe opens through JEI from terminal output");screenshot("time-forge-upgrade-jei.png");
                mc.setScreen(jei.getRecipesGui().getParentScreen().orElseThrow());
                server(p->{((appeng.menu.me.items.PatternEncodingTermMenu)p.containerMenu).encode();var stack=terminal.getLogic().getEncodedPatternInv().getStackInSlot(0);check(appeng.api.crafting.PatternDetailsHelper.decodePattern(stack,p.level()).getPrimaryOutput().what()==ForgeUpgradeKey.of(2),"Actual encoded upgrade uses operation output");});stage=14;return;
            }
            if(stage==14){screenshot("time-forge-upgrade-encoded.png");server(p->{
                var encoded=terminal.getLogic().getEncodedPatternInv().getStackInSlot(0).copy();p.closeContainer();
                var host=(TimeForgeHost)p.serverLevel().getBlockEntity(P);p.serverLevel().setBlockAndUpdate(P,TimeForgeGameTests.block("hephaestus_forge_tier_1").withPropertiesOf(p.serverLevel().getBlockState(P)));
                host.getLogic().getPatternInv().clear();host.getLogic().getPatternInv().setItemDirect(0,encoded);host.getLogic().updatePatterns();
                var pattern=host.getLogic().getAvailablePatterns().getFirst();check(host.getLogic().pushPattern(pattern,org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern)),"Actual JEI-encoded upgrade dispatches to native forge with installed JS");
                p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(300.5,194,6.5,180,35);
            });stage=17;return;}
            if(stage==17){var host=(TimeForgeHost)mc.level.getBlockEntity(P);if(host==null)return;
                check(TimeForgeAccess.pedestals(host).stream().filter(p->(boolean)TimeForgeAccess.call(p,"hasStack")).count()==8,"All eight upgrade materials visible on actual client pedestals");screenshot("time-forge-upgrade-delivered.png");stage=18;return;
            }
            if(stage==18){var host=(TimeForgeHost)mc.level.getBlockEntity(P);if(host==null||TimeForgeAccess.tier(host)!=2)return;
                server(p->{var actual=(TimeForgeHost)p.serverLevel().getBlockEntity(P);check(TimeForgeAccess.tier(actual)==2&&!actual.ae2ts$timeForge().task&&!TimeForgeAccess.active(actual),"JS upgrade truly completes in-place and clears task");check(!actual.getLogic().getPatternInv().getStackInSlot(0).isEmpty(),"Completed JS upgrade preserves embedded pattern");});stage=15;return;
            }
            if(stage==15){server(p->{p.closeContainer();p.serverLevel().setBlockAndUpdate(P,TimeForgeGameTests.block("hephaestus_forge_tier_"+jadeTier).withPropertiesOf(p.serverLevel().getBlockState(P)));p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(300.5,191,3.5,180,35);});stage=16;return;}
            if(stage==16){
                if(!(snownee.jade.impl.ObjectDataCenter.get() instanceof snownee.jade.api.BlockAccessor a)||!a.getPosition().equals(P))return;
                var data=snownee.jade.impl.ObjectDataCenter.getServerData();String expected="block.ae2ts.time_forge_tier_"+jadeTier;
                if(data==null||!expected.equals(data.getString("ae2ts:time_forge_name")))return;
                check(!net.minecraft.network.chat.Component.translatable(expected).getString().equals(expected),"Actual aimed Jade server data and localized level "+jadeTier);
                check(data.getString("ae2ts:time_forge_status").isEmpty(),"Idle Jade hides recipe diagnostics at tier "+jadeTier);
                screenshot("time-forge-jade-tier-"+jadeTier+".png");if(++jadeTier<=5){stage=15;return;}done=true;finish();
            }
        }catch(Throwable e){e.printStackTrace();report.append("FAILED stage ").append(stage).append(' ').append(e).append('\n');done=true;finish();}
    }
    @SuppressWarnings({"rawtypes","unchecked"}) private static void transfer(AbstractContainerMenu menu){
        var manager=jei.getRecipeManager();var category=(mezz.jei.api.recipe.category.IRecipeCategory)manager.createRecipeCategoryLookup().get().filter(c->c.getClass().getName().equals("com.stal111.forbidden_arcanus.common.integration.hephaestus_forge.SmithingCategory")).findFirst().orElseThrow();
        var recipe=manager.createRecipeLookup(category.getRecipeType()).get().filter(r->{try{var result=TimeForgeAccess.call(r,"result");var stack=(net.minecraft.world.item.ItemStack)TimeForgeAccess.call(result,"getResultItem",new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("forbidden_arcanus:eternal_stella");}catch(Exception e){return false;}}).findFirst().orElseThrow();
        var layout=(mezz.jei.api.gui.IRecipeLayoutDrawable)manager.createRecipeLayoutDrawable(category,recipe,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        var handler=(mezz.jei.api.recipe.transfer.IRecipeTransferHandler)jei.getRecipeTransferManager().getRecipeTransferHandler(menu,category).orElseThrow();
        check(handler.transferRecipe(menu,recipe,layout.getRecipeSlotsView(),Minecraft.getInstance().player,false,true)==null,"Real JEI native ritual transfer handler succeeds");
    }
    @SuppressWarnings({"rawtypes","unchecked"}) private static void transferUpgrade(AbstractContainerMenu menu){
        var manager=jei.getRecipeManager();var category=(mezz.jei.api.recipe.category.IRecipeCategory)manager.createRecipeCategoryLookup().get().filter(c->c.getClass().getName().contains("Upgrade")).findFirst().orElseThrow();
        var recipe=manager.createRecipeLookup(category.getRecipeType()).get().filter(r->{try{return TimeForgeAccess.upgradeTier(r)==2;}catch(Exception e){return false;}}).findFirst().orElseThrow();
        var layout=(mezz.jei.api.gui.IRecipeLayoutDrawable)manager.createRecipeLayoutDrawable(category,recipe,jei.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElseThrow();
        var handler=(mezz.jei.api.recipe.transfer.IRecipeTransferHandler)jei.getRecipeTransferManager().getRecipeTransferHandler(menu,category).orElseThrow();
        check(handler.transferRecipe(menu,recipe,layout.getRecipeSlotsView(),Minecraft.getInstance().player,false,true)==null,"Real JEI native upgrade transfer succeeds");
    }
    private static void screenshot(String name)throws Exception{try(var im=net.minecraft.client.Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){im.writeToFile(Path.of(name));}}
    private static void finish()throws Exception{Files.writeString(Path.of("time-forge-results.txt"),report.toString());if(!report.toString().contains("FAILED")&&Boolean.getBoolean("ae2ts.polishAnimation"))TimeCubeAnimationClientSmoke.startInCurrentWorld();else Minecraft.getInstance().stop();}
}

