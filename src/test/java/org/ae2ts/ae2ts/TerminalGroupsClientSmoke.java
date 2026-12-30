package org.ae2ts.ae2ts;

import appeng.api.config.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.client.gui.me.common.*;
import appeng.client.gui.widgets.ISortSource;
import appeng.core.definitions.*;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.common.*;
import appeng.parts.reporting.ItemTerminalPart;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.ae2ts.ae2ts.terminal.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Exercises real transformed Repo + actual terminal packets, GUI gestures and exact extraction. */
@EventBusSubscriber(modid=Ae2ts.MOD_ID,value=Dist.CLIENT)
public final class TerminalGroupsClientSmoke {
    private static boolean started,done;
    private static int stage,frames;
    private static long deadline;
    private static long lastStep;
    private static boolean clearedFixturePartitions;
    private static CompletableFuture<Void> work;
    private static ItemTerminalPart terminal;
    private static final BlockPos POS=new BlockPos(120,190,0);
    private static final StringBuilder report=new StringBuilder();
    private static void check(boolean ok,String text){if(!ok)throw new AssertionError(text);report.append("PASS ").append(text).append('\n');}
    private static AEItemKey sword(Item item,int damage){var stack=new ItemStack(item);stack.setDamageValue(damage);return AEItemKey.of(stack);}
    private static GridInventoryEntry entry(long id,AEKey key,long amount){return new GridInventoryEntry(id,key,amount,0,false);}
    private static final class Sort implements ISortSource {
        SortOrder by=SortOrder.NAME;SortDir dir=SortDir.ASCENDING;ViewItems display=ViewItems.ALL;
        public SortOrder getSortBy(){return by;}public SortDir getSortDir(){return dir;}
        public ViewItems getSortDisplay(){return display;}public Set<AEKeyType> getSortKeyTypes(){return Set.of(AEKeyType.items(),AEKeyType.fluids());}
    }
    private static void repoChecks() {
        if(Boolean.getBoolean("ae2ts.terminalPartitionsSmoke"))TerminalPartitions.get().reset();
        PinnedKeys.clearPinnedKeys();var sort=new Sort();var repo=new Repo(()->0,sort);
        var entries=new ArrayList<GridInventoryEntry>();
        for(int i=0;i<1000;i++)entries.add(entry(i,sword(Items.NETHERITE_SWORD,i+1),1));
        for(int i=0;i<9;i++)entries.add(entry(1000+i,sword(Items.WOODEN_SWORD,i+1),1));
        entries.add(entry(2000,AEItemKey.of(Items.IRON_INGOT),42));
        entries.add(entry(2001,AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),1000));
        long before=System.nanoTime();repo.handleUpdate(true,entries);
        report.append("1000 sword variants + 9 wooden variants initial grouping ms=").append((System.nanoTime()-before)/1e6).append('\n');
        check(repo.size()==4,"1009 sword data variants collapse before sorting into two headers; iron/fluid remain separate");
        check(repo.getAllEntries().size()==1011,"All real keys retained for recipes and exact actions");
        var header=(TerminalGroups.Header)java.util.stream.IntStream.range(0,repo.size()).mapToObj(repo::get).filter(e->e instanceof TerminalGroups.Header h&&h.item==Items.NETHERITE_SWORD).findFirst().orElseThrow();
        check(header.getStoredAmount()==1000&&header.variants==1000&&((AEItemKey)header.getWhat()).getReadOnlyStack().getDamageValue()==0,"Plain undamaged proxy with exact total");
        ((GroupedTerminalRepo)repo).ae2ts$toggleGroup(header);check(repo.size()==1004,"Expanded header remains available to collapse + 1000 real child entries");
        check(java.util.stream.IntStream.range(0,repo.size()).mapToObj(repo::get).anyMatch(e->e==entries.get(500)),"Expanded entries preserve original serial, key and identity");
        ((GroupedTerminalRepo)repo).ae2ts$toggleGroup(header);check(repo.size()==4,"Second toggle folds variants");
        repo.handleUpdate(false,List.of(new GridInventoryEntry(3,null,0,0,false)));
        check(repo.getAllEntries().size()==1010,"Incremental serial-only removal retains real repository consistency");
        repo.setPaused(true);repo.handleUpdate(false,List.of(new GridInventoryEntry(4,null,5,0,false)));repo.updateView();repo.updateView();
        check(repo.size()==4,"Shift-frozen update does not append every hidden variant");repo.setPaused(false);
        sort.by=SortOrder.AMOUNT;sort.dir=SortDir.DESCENDING;repo.updateView();
        check(repo.get(0) instanceof TerminalGroups.Header h&&h.getStoredAmount()==1003,"Amount sorting uses saturated aggregate");
        // Named components and arbitrary data remain searchable through the exact AE entry.
        var named=new ItemStack(Items.WOODEN_SWORD);named.set(DataComponents.CUSTOM_NAME,Component.literal("UniqueProbe"));
        repo.handleUpdate(false,List.of(entry(3000,AEItemKey.of(named),1)));
        repo.setSearchString("UniqueProbe");repo.updateView();check(repo.size()==1&&repo.get(0).getSerial()==3000,"Variant-specific name search finds exact child");
        repo.setSearchString("");repo.updateView();
        var pinned=entries.get(2).getWhat();PinnedKeys.pinKey(pinned,PinnedKeys.PinReason.CRAFTING);repo.updateView();
        check(repo.hasPinnedRow()&&repo.get(0).getWhat().equals(pinned),"Pinned crafting variant keeps exact identity");PinnedKeys.clearPinnedKeys();
        repo.clear();repo.handleUpdate(true,List.of(entry(1,sword(Items.WOODEN_SWORD,1),Long.MAX_VALUE),entry(2,sword(Items.WOODEN_SWORD,2),5)));
        check(repo.get(0).getStoredAmount()==Long.MAX_VALUE,"Aggregate overflow saturates safely");
        sort.display=ViewItems.CRAFTABLE;repo.updateView();check(repo.size()==0,"Craftable-only filter does not publish fake craftable proxies");
        sort.display=ViewItems.ALL;repo.handleUpdate(true,List.of(entry(1,sword(Items.WOODEN_SWORD,5),1),
                new GridInventoryEntry(99,AEItemKey.of(Items.WOODEN_SWORD),0,0,true),entry(2,sword(Items.WOODEN_SWORD,6),1)));
        check(repo.get(0) instanceof TerminalGroups.Header,"Real craftable and stored variants can share a presentation group");
        ((GroupedTerminalRepo)repo).ae2ts$toggleGroup(repo.get(0));check(repo.isCraftable(AEItemKey.of(Items.WOODEN_SWORD)),"Real crafting lookup survives folding");
        check(repo.get(1).getSerial()==1&&repo.get(2).getSerial()==2&&repo.get(3).getSerial()==99,
                "Descending children put zero-stock craftables after stored variants");
        sort.dir=SortDir.ASCENDING;repo.updateView();
        check(repo.get(1).getSerial()==99,"Ascending children put zero stock first");
        sort.by=SortOrder.NAME;sort.dir=SortDir.DESCENDING;repo.updateView();
        check(repo.get(1).isCraftable()&&repo.get(1).getSerial()==99,"Craftable variant is the first child even when its server serial is highest");
        check(repo.get(2).getSerial()==1&&repo.get(3).getSerial()==2,"Noncraftable variants keep stable serial order after craftable child");
        sort.dir=SortDir.ASCENDING;repo.updateView();check(repo.get(1).isCraftable(),"Craftable child stays first regardless of terminal sort direction");
        amountChecks();
        repo.clear();repo.handleUpdate(true,List.of(entry(1,AEItemKey.of(Items.IRON_INGOT),3)));check(repo.size()==1,"Full resync removes stale headers");
        // Arbitrary energy-like data and genuine enchantment components, without assuming a mod's NBT schema.
        var a=new ItemStack(Items.WOODEN_SWORD);var b=new ItemStack(Items.WOODEN_SWORD);
        var tagA=new net.minecraft.nbt.CompoundTag();tagA.putLong("energy",10);
        var tagB=new net.minecraft.nbt.CompoundTag();tagB.putLong("energy",1000000);
        a.set(DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tagA));
        b.set(DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tagB));
        var aKey=AEItemKey.of(a);var bKey=AEItemKey.of(b);
        repo.handleUpdate(true,List.of(entry(10,aKey,2),entry(11,bKey,3)));
        check(repo.get(0) instanceof TerminalGroups.Header h&&h.variants==2&&h.getStoredAmount()==5,"Different energy/custom NBT groups by item only");
        if(repo.get(0) instanceof TerminalGroups.Header h&&h.expanded)((GroupedTerminalRepo)repo).ae2ts$toggleGroup(h);
        var filter=appeng.util.prioritylist.IPartitionList.builder();filter.add(aKey);repo.setPartitionList(filter.build());
        check(repo.size()==1&&repo.get(0).getWhat().equals(aKey),"View-cell exact filter applied to real data before grouping");
        repo.setPartitionList(null);repo.setPaused(true);repo.handleUpdate(false,List.of(new GridInventoryEntry(10,null,0,0,false),new GridInventoryEntry(11,null,0,0,false)));repo.updateView();
        check(repo.get(0) instanceof TerminalGroups.Header h&&h.variants==0,"Removed frozen header remains inert and never exposes a synthetic actionable serial");repo.setPaused(false);
        check(repo.size()==0,"Unfreezing clears removed group");
    }
    private static void amountChecks(){
        var sort=new Sort();
        var repo=new Repo(()->0,sort);
        sort.by=SortOrder.AMOUNT;sort.dir=SortDir.DESCENDING;
        var data=List.of(
                new GridInventoryEntry(1,AEItemKey.of(Items.GOLD_INGOT),Integer.MAX_VALUE,0,true),
                entry(2,AEItemKey.of(Items.IRON_INGOT),Long.MAX_VALUE-1),
                new GridInventoryEntry(3,AEItemKey.of(Items.GLASS),0,0,true),
                entry(4,AEItemKey.of(Items.DIAMOND),Long.MAX_VALUE),
                entry(5,AEItemKey.of(Items.STONE),Integer.MAX_VALUE),
                entry(6,AEFluidKey.of(net.minecraft.world.level.material.Fluids.WATER),1500),
                entry(7,AEItemKey.of(Items.COBBLESTONE),2),
                entry(8,sword(Items.WOODEN_SWORD,2),1),
                new GridInventoryEntry(9,AEItemKey.of(Items.WOODEN_SWORD),0,0,true));
        repo.handleUpdate(true,data);
        check(repo.size()==8&&repo.get(0).getSerial()==4&&repo.get(1).getSerial()==2
                &&repo.get(2).getSerial()==1&&repo.get(3).getSerial()==5,
                "9.22E and MAX-1 precede 2.1G craftables, craftability breaks equal quantities only");
        check(repo.get(4).getSerial()==7&&repo.get(5).getSerial()==6&&repo.get(6) instanceof TerminalGroups.Header
                &&repo.get(6).getStoredAmount()==1&&repo.get(7).getSerial()==3,
                "2 items > 1.5 buckets > 1 grouped item > craft-only");
        sort.dir=SortDir.ASCENDING;repo.updateView();
        check(repo.get(0).getSerial()==3&&repo.get(1) instanceof TerminalGroups.Header
                &&repo.get(2).getSerial()==6&&repo.get(3).getSerial()==7&&repo.get(4).getSerial()==1
                &&repo.get(5).getSerial()==5&&repo.get(6).getSerial()==2&&repo.get(7).getSerial()==4,
                "Ascending amounts are global, with craftable ties first");
        sort.dir=SortDir.DESCENDING;repo.setPaused(true);
        repo.handleUpdate(false,List.of(new GridInventoryEntry(3,null,Long.MAX_VALUE,0,true)));
        check(repo.get(0).getSerial()==3&&repo.get(7).getSerial()==4,"Shift freezes occupied slots");
        repo.setPaused(false);
        check(repo.get(0).getSerial()==3&&repo.get(1).getSerial()==4&&repo.get(2).getSerial()==2,
                "Release reorders live updates by quantity, then craftability");
        for(var by:List.of(SortOrder.NAME,SortOrder.MOD)){
            sort.by=by;repo.updateView();
            for(int i=0;i<3;i++)check(repo.get(i).isCraftable()||repo.get(i) instanceof TerminalGroups.Header h&&h.containsCraftable,
                    "Craftables stay on top in "+by+" mode");
        }
    }
    private static void server(java.util.function.Consumer<ServerPlayer> action){
        var mc=Minecraft.getInstance();var uuid=mc.player.getUUID();work=new CompletableFuture<>();
        mc.getSingleplayerServer().execute(()->{try{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(uuid));work.complete(null);}catch(Throwable e){work.completeExceptionally(e);}});
    }
    private static Repo repo(MEStorageScreen<?> screen)throws Exception {var f=MEStorageScreen.class.getDeclaredField("repo");f.setAccessible(true);return (Repo)f.get(screen);}
    private static RepoSlot header(MEStorageScreen<?> screen,Item item){return screen.getMenu().slots.stream().filter(s->s instanceof RepoSlot r&&r.getEntry() instanceof TerminalGroups.Header h&&h.item==item).map(s->(RepoSlot)s).findFirst().orElseThrow();}
    private static void triangle(MEStorageScreen<?> screen,RepoSlot slot){check(screen.mouseClicked(screen.getGuiLeft()+slot.x+13,screen.getGuiTop()+slot.y+13,0),"Actual triangle click handled");check(screen.mouseReleased(screen.getGuiLeft()+slot.x+13,screen.getGuiTop()+slot.y+13,0),"Triangle mouse release consumed without touching newly exposed child");}
    private static void capture(String name)throws Exception {var mc=Minecraft.getInstance();try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(Path.of(name));}}
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event)throws Exception {
        if(done||!Boolean.getBoolean("ae2ts.terminalGroupsSmoke"))return;
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;
        try {
            if(!started&&mc.getOverlay()==null&&mc.screen!=null){started=true;org.lwjgl.glfw.GLFW.glfwRestoreWindow(mc.getWindow().getWindow());org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1600,1100);mc.options.guiScale().set(2);mc.resizeDisplay();deadline=System.nanoTime()+240_000_000_000L;repoChecks();mc.createWorldOpenFlows().openWorld("ArraySubmissionSmoke",mc::stop);}
            if(started&&System.nanoTime()>deadline)throw new AssertionError("Timeout stage="+stage);
            if(mc.player==null||mc.level==null||mc.getOverlay()!=null)return;
            if(work!=null){if(!work.isDone())return;work.join();work=null;frames=0;}
            if(++frames<45||System.nanoTime()-lastStep<500_000_000L)return;
            lastStep=System.nanoTime();
            if(stage==0) {
                if(mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen)mc.setScreen(null);if(mc.screen!=null)return;
                server(p->{p.closeContainer();p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setNoGravity(true);p.getAbilities().mayfly=true;p.getAbilities().flying=true;p.onUpdateAbilities();p.connection.teleport(122.5,191,3.5,180,10);
                    for(int slot:new int[]{34,35}){
                        var stack=AEItems.WIRELESS_CRAFTING_TERMINAL.stack();p.getInventory().setItem(slot,stack);var locator=MenuLocators.forInventorySlot(slot);
                        var host=new appeng.helpers.WirelessCraftingTerminalMenuHost<>((appeng.items.tools.powered.WirelessCraftingTerminalItem)stack.getItem(),p,locator,(player,menu)->{});
                        var menu=new appeng.menu.me.items.WirelessCraftingTermMenu(90+slot,p.getInventory(),host);menu.setLocator(locator);
                    }
                    var one=p.getInventory().getItem(34).get(DataComponents.CUSTOM_DATA).copyTag().getUUID("ae2ts:partition_terminal");
                    var two=p.getInventory().getItem(35).get(DataComponents.CUSTOM_DATA).copyTag().getUUID("ae2ts:partition_terminal");
                    check(!one.equals(two),"Server assigns different stable identities to two actual wireless terminal stacks");
                    var moved=p.getInventory().getItem(34);p.getInventory().setItem(33,moved);p.getInventory().setItem(34,ItemStack.EMPTY);
                    var movedLocator=MenuLocators.forInventorySlot(33);var movedHost=new appeng.helpers.WirelessCraftingTerminalMenuHost<>((appeng.items.tools.powered.WirelessCraftingTerminalItem)moved.getItem(),p,movedLocator,(player,menu)->{});
                    var movedMenu=new appeng.menu.me.items.WirelessCraftingTermMenu(126,p.getInventory(),movedHost);movedMenu.setLocator(movedLocator);
                    check(moved.get(DataComponents.CUSTOM_DATA).copyTag().getUUID("ae2ts:partition_terminal").equals(one),"Wireless terminal identity survives moving to a different inventory slot");
                    var level=p.serverLevel();level.setBlockAndUpdate(POS,AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
                    level.setBlockAndUpdate(POS.east(),AEBlocks.DRIVE.block().defaultBlockState());level.setBlockAndUpdate(POS.east(2),AEBlocks.DRIVE.block().defaultBlockState());
                    PartHelper.setPart(level,POS.east(3),null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
                    terminal=PartHelper.setPart(level,POS.east(3),Direction.SOUTH,null,AEParts.TERMINAL.get());
                    var first=((DriveBlockEntity)level.getBlockEntity(POS.east())).getInternalInventory();var second=((DriveBlockEntity)level.getBlockEntity(POS.east(2))).getInternalInventory();
                    for(int i=0;i<10;i++){first.setItemDirect(i,ItemStack.EMPTY);second.setItemDirect(i,ItemStack.EMPTY);}
                    for(int cell=0;cell<17;cell++) {
                        var stack=AEItems.ITEM_CELL_256K.stack();var inv=StorageCells.getCellInventory(stack,null);
                        for(int k=cell*63;k<Math.min(1009,(cell+1)*63);k++) {
                            var key=k<1000?sword(Items.NETHERITE_SWORD,k+1):sword(Items.WOODEN_SWORD,k-999);
                            if(inv.insert(key,1,Actionable.MODULATE,IActionSource.empty())!=1)throw new AssertionError("Cell rejected variant "+k);
                        }
                        (cell<10?first:second).setItemDirect(cell%10,stack);
                    }
                });stage=1;return;
            }
            if(stage==1){server(p->check(MenuOpener.open(MEStorageMenu.TYPE,p,MenuLocators.forPart(terminal)),"Real network terminal opened"));stage=2;return;}
            if(!(mc.screen instanceof MEStorageScreen<?> screen))return;
            var repo=repo(screen);
            if(stage==2&&!clearedFixturePartitions){clearedFixturePartitions=true;TerminalPartitionClient.preferences(screen).reset();((GroupedTerminalRepo)repo).ae2ts$refreshPartitions();return;}
            if(stage==2) {
                if(Boolean.getBoolean("ae2ts.ecoPinSmoke")) ecoPinChecks(screen);
                if(repo.getAllEntries().size()<1009)return;
                check(repo.size()==2,"Actual network packets: 1000 netherite + 9 wooden variants occupy two rows");
                capture("terminal-groups-collapsed.png");triangle(screen,header(screen,Items.NETHERITE_SWORD));stage=3;return;
            }
            if(stage==3) {
                check(repo.size()==1002,"Actual expansion exposes all 1000 netherite variants with retained group header");
                capture("terminal-groups-expanded.png");triangle(screen,header(screen,Items.NETHERITE_SWORD));stage=4;return;
            }
            if(stage==4) {
                check(repo.size()==2,"Actual second triangle click collapses again");
                check(screen.getMenu().getCarried().isEmpty(),"Header gestures do not extract or fabricate ordinary sword");
                triangle(screen,header(screen,Items.WOODEN_SWORD));stage=5;return;
            }
            if(stage==5) {
                var child=screen.getMenu().slots.stream().filter(s->s instanceof RepoSlot r&&r.getEntry()!=null&&!(r.getEntry() instanceof TerminalGroups.Header)&&r.getEntry().getWhat() instanceof AEItemKey k&&k.getItem()==Items.WOODEN_SWORD).map(s->(RepoSlot)s).findFirst().orElseThrow();
                int damage=((AEItemKey)child.getEntry().getWhat()).getReadOnlyStack().getDamageValue();
                report.append("Extracted damage expectation=").append(damage).append(" serial=").append(child.getEntry().getSerial()).append('\n');
                expectedDamage=damage;
                // Vanilla release actions use the last rendered hovered slot, just as a real mouse move does.
                var graphics=new net.minecraft.client.gui.GuiGraphics(mc,mc.renderBuffers().bufferSource());
                screen.render(graphics,screen.getGuiLeft()+child.x+4,screen.getGuiTop()+child.y+4,0);graphics.flush();
                screen.mouseClicked(screen.getGuiLeft()+child.x+4,screen.getGuiTop()+child.y+4,0);screen.mouseReleased(screen.getGuiLeft()+child.x+4,screen.getGuiTop()+child.y+4,0);stage=6;return;
            }
            if(stage==6) {
                report.append("Carried=").append(screen.getMenu().getCarried()).append(" damage=").append(screen.getMenu().getCarried().getDamageValue()).append('\n');
                capture("terminal-groups-extraction-debug.png");
                check(screen.getMenu().getCarried().is(Items.WOODEN_SWORD)&&screen.getMenu().getCarried().getDamageValue()==expectedDamage,"Actual server extraction preserves selected variant damage");
                server(p->{var stock=terminal.getInventory().getAvailableStacks();check(stock.get(sword(Items.WOODEN_SWORD,expectedDamage))==0,"Only selected real key removed from network");check(stock.size()==1008,"Other 1008 original variants remain intact");});stage=7;return;
            }
            if(stage==7) {
                capture("terminal-groups-selected.png");
                // Real enchantments from the loaded world's registry plus a second charge variant.
                var enchanted=new ItemStack(Items.DIAMOND_SWORD);
                enchanted.enchant(mc.level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS),5);
                var plain=new ItemStack(Items.DIAMOND_SWORD);var test=new Repo(()->0,new Sort());
                var key=AEItemKey.of(enchanted);test.handleUpdate(true,List.of(entry(1,key,1),entry(2,AEItemKey.of(plain),1)));
                check(test.get(0) instanceof TerminalGroups.Header,"Genuine enchantment differences fold into plain item icon");
                ((GroupedTerminalRepo)test).ae2ts$toggleGroup(test.get(0));
                check(test.getAllEntries().stream().anyMatch(e->e.getWhat().equals(key)&&((AEItemKey)e.getWhat()).getReadOnlyStack().isEnchanted()),"Actual enchantment data retained exactly after expansion");
                if(Boolean.getBoolean("ae2ts.terminalPartitionsSmoke")){
                    // A real JEI ghost drag requires an empty carried stack. Preserve the extracted sword in inventory.
                    server(p->{p.getInventory().placeItemBackInInventory(p.containerMenu.getCarried());p.containerMenu.setCarried(ItemStack.EMPTY);p.containerMenu.broadcastChanges();});
                    stage=8;return;
                }
                Files.writeString(Path.of("terminal-groups-client-result.txt"),report.toString());done=true;mc.stop();
            }
            if(stage==8&&TerminalPartitionsClientChecks.run(screen,repo,TerminalGroupsClientSmoke::check)){
                Files.writeString(Path.of("terminal-groups-client-result.txt"),report.toString());done=true;mc.stop();
            }
        }catch(Throwable e){e.printStackTrace();Files.writeString(Path.of("terminal-groups-client-result.txt"),report+"FAILED stage="+stage+" "+e);done=true;mc.stop();}
    }
    private static boolean ecoChecked;
    private static void ecoPinChecks(MEStorageScreen<?> screen) throws Exception {
        if(ecoChecked)return;
        var host=Class.forName("cn.dancingsnow.neoecoae.api.me.menu.ECONetworkIdHost");
        long id=(long)host.getMethod("neoecoae$getNetworkId").invoke(screen.getMenu());
        if(id<=0)throw new AssertionError("Actual ECO menu must have synchronized network id");
        var jobs=Class.forName("cn.dancingsnow.neoecoae.client.gui.crafting.ECONetworkPinnedJobs");
        var bind=jobs.getMethod("bindJobNetwork",UUID.class,long.class);
        var status=jobs.getMethod("handleJobStatus",UUID.class,AEKey.class,appeng.core.network.clientbound.CraftingJobStatusPacket.Status.class);
        var clear=jobs.getMethod("clear");clear.invoke(null);PinnedKeys.clearPinnedKeys();
        var key=sword(Items.NETHERITE_SWORD,3);var other=sword(Items.WOODEN_SWORD,3);
        var job=UUID.randomUUID();bind.invoke(null,job,id);
        status.invoke(null,job,key,appeng.core.network.clientbound.CraftingJobStatusPacket.Status.STARTED);
        var foreign=UUID.randomUUID();bind.invoke(null,foreign,id+1);
        status.invoke(null,foreign,other,appeng.core.network.clientbound.CraftingJobStatusPacket.Status.STARTED);
        check(!PinnedKeys.isPinned(key),"ECO crafting output is stored only in network pins");
        var repo=repo(screen);repo.updateView();
        check(repo.getPinnedEntries().stream().anyMatch(e->key.equals(e.getWhat())),"Real transformed grouped Repo displays current ECO network crafting pin");
        check(repo.getPinnedEntries().stream().noneMatch(e->other.equals(e.getWhat())),"Other network crafting pin stays isolated");
        status.invoke(null,job,key,appeng.core.network.clientbound.CraftingJobStatusPacket.Status.FINISHED);
        repo.updateView();check(repo.getPinnedEntries().stream().anyMatch(e->key.equals(e.getWhat())),"Finished ECO output remains pinned");
        PinnedKeys.pinKey(other,PinnedKeys.PinReason.CRAFTING);repo.updateView();
        check(repo.getPinnedEntries().size()==2,"Native and ECO pins coexist and sort without missing pin info");
        PinnedKeys.clearPinnedKeys();clear.invoke(null);repo.updateView();ecoChecked=true;
        check(!repo.hasPinnedRow(),"Clearing both pin stores restores grouped terminal");
    }
    private static int expectedDamage;
}
