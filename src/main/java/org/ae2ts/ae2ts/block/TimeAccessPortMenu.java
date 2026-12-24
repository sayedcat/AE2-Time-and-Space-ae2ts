package org.ae2ts.ae2ts.block;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

public final class TimeAccessPortMenu extends AbstractContainerMenu {
    public static final int WIDTH = 194, HEIGHT = 238;
    public static final int SLOT_X = 9, INVENTORY_Y = 153, HOTBAR_Y = 215, PITCH = 20;
    private final AccessPortBlockEntity port;
    private final ContainerData data;
    private final net.minecraft.world.Container modules;
    private int selectedCore, buildResult, unitResult;
    private int[] unitCounts = new int[3];
    private int instantUnits, instantStatus;
    private TimeCubeCapacity.Snapshot capacity = TimeCubeCapacity.Snapshot.EMPTY;

    public TimeAccessPortMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(id, inventory, findPort(inventory, buffer));
    }
    private static AccessPortBlockEntity findPort(Inventory inventory, RegistryFriendlyByteBuf buffer) {
        var entity = inventory.player.level().getBlockEntity(buffer.readBlockPos());
        return entity instanceof AccessPortBlockEntity port ? port : null;
    }
    public TimeAccessPortMenu(int id, Inventory inventory, AccessPortBlockEntity port) {
        super(AccessPortRegistration.MENU.get(), id);
        this.port = port;
        // Menu slot packets own the client inventory. BE visual updates intentionally omit modules.
        this.modules=port==null||inventory.player.level().isClientSide?new net.minecraft.world.SimpleContainer(4):port.modules;
        refreshCapacity();
        data = inventory.player.level().isClientSide ? new SimpleContainerData(15) : new ContainerData() {
            public int get(int index) {
                return switch(index) {
                    case 0 -> port != null && port.shellBuilt() ? 1 : 0;
                    case 1 -> selectedCore;
                    case 2 -> RecursiveTimeEntropyBlueprint.core(port)+1;
                    case 3 -> buildResult;
                    case 4 -> port==null?0:port.installed(0);
                    case 5 -> port==null?0:port.installed(1);
                    case 6 -> capacity.entropyComplete() ? 1 : 0;
                    case 7 -> unitCounts[0];
                    case 8 -> unitCounts[1];
                    case 9 -> unitCounts[2];
                    case 10 -> unitResult;
                    case 11 -> port != null && port.cubeAnimationFormed() ? 1 : 0;
                    case 12 -> instantUnits;
                    case 13 -> instantStatus;
                    case 14 -> port != null && port.switchedOn() ? 1 : 0;
                    default -> 0;
                };
            }
            public void set(int index, int value) { }
            public int getCount() { return 15; }
        };
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, 9 + row * 9 + col, SLOT_X + col * PITCH, INVENTORY_Y + row * PITCH));
        for (int col = 0; col < 9; col++)
            addSlot(new Slot(inventory, col, SLOT_X + col * PITCH, HOTBAR_Y));
        for(int i=0;i<4;i++){final int type=i;addSlot(new Slot(modules,i,12+i*43,94){
            @Override public boolean mayPlace(ItemStack stack){return !modulesLocked() && getMaxStackSize(stack)>0 && stack.is(TimeArrayModules.item(type));}
            @Override public boolean mayPickup(Player player){return !modulesLocked();}
            @Override public int getMaxStackSize(){if(type==3)return 50;int used=0;for(int j=0;j<3;j++)if(j!=type)used+=modules.getItem(j).getCount();return Math.max(0,Math.min(type==2?4:26,26-used));}
            @Override public int getMaxStackSize(ItemStack stack){return Math.min(stack.getMaxStackSize(),getMaxStackSize());}
        });}
        addDataSlots(data);
    }
    public boolean modulesLocked(){return port!=null&&port.getLevel()!=null&&!port.getLevel().isClientSide?port.switchedOn():data.get(14)!=0;}
    @Override public void clicked(int slot,int button,ClickType type,Player player){
        if(modulesLocked()&&slot>=36&&slot<40)return;
        super.clicked(slot,button,type,player);
    }
    @Override public boolean canTakeItemForPickAll(ItemStack stack,Slot slot){return !(modulesLocked()&&slot.container==modules)&&super.canTakeItemForPickAll(stack,slot);}
    public boolean shellBuilt() { return data.get(0) != 0; }
    public boolean cubeFormed() { return data.get(11) != 0; }
    public int selectedCore() { return data.get(1); }
    public int recognizedCore() { return data.get(2)-1; }
    public int buildResult() { return data.get(3); }
    public int memoryUnits() { return data.get(4); }
    public int parallelUnits() { return data.get(5); }
    public int unitCount(int type){return type>=0&&type<3?data.get(7+type):0;}
    public int unitResult(){return data.get(10);}
    public int instantUnits(){return data.get(12);}
    public int instantStatus(){return data.get(13);}
    public int coreMultiplier() { return TimeCubeCapacity.multiplier(recognizedCore()); }
    private TimeCubeCapacity.Snapshot syncedCapacity() {
        return new TimeCubeCapacity.Snapshot(recognizedCore(), memoryUnits(), parallelUnits(), shellBuilt() && data.get(6) != 0);
    }
    public boolean euler() { return syncedCapacity().euler(); }
    public boolean capacityAvailable() { return syncedCapacity().available(); }
    public long memoryCapacityBytes() { return syncedCapacity().memoryBytes(); }
    public long parallelism() { return syncedCapacity().parallelism(); }
    private void refreshCapacity() {
        if (port != null && port.getLevel() != null && !port.getLevel().isClientSide)
        {
            capacity = port.cubeCapacity();
            unitCounts = new int[3];
            var level=port.getLevel();
            instantUnits=0;
            instantStatus=3; // Capacity and unit placement rules are pending.
        }
    }
    @Override public void broadcastChanges() {
        refreshCapacity();
        super.broadcastChanges();
    }
    @Override public boolean clickMenuButton(Player player,int id) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) || !stillValid(player)) return false;
        if(id>=20&&id<24){selectedCore=id-20;buildResult=0;broadcastChanges();return true;}
        if(id==24){buildResult=TimeCoreAssembly.placeRear(serverPlayer,port,selectedCore);broadcastChanges();return true;}
        if(id==10){port.setSwitchedOn(!port.switchedOn());broadcastChanges();return true;}
        return id==3 && !port.switchedOn() && TimeShellDismantle.dismantle(serverPlayer,port);
    }
    @Override public boolean stillValid(Player player) {
        return port != null && !port.isRemoved() && port.getBlockState().is(AccessPortRegistration.TIME_CUBE.block().get())
                && player.level() == port.getLevel() && player.level().getBlockEntity(port.getBlockPos()) == port
                && player.distanceToSqr(port.getBlockPos().getCenter()) <= 64
                ;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if(index>=36&&modulesLocked())return ItemStack.EMPTY;
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        boolean moved;
        if(index>=36)moved=moveItemStackTo(stack,0,36,true);
        else {
            int module=-1;
            for(int i=0;i<4;i++)if(stack.is(TimeArrayModules.item(i))){module=i;break;}
            // A rejected or full module stays in place instead of bouncing between backpack and hotbar.
            moved=module>=0?!modulesLocked()&&moveItemStackTo(stack,36+module,37+module,false)
                    :index<27?moveItemStackTo(stack,27,36,false):moveItemStackTo(stack,0,27,false);
        }
        if(!moved)return ItemStack.EMPTY;
        // Native QUICK_MOVE retries while this returns a nonempty stack. A zero-capacity
        // empty module slot can report a successful zero-item split; never retry no progress.
        if (stack.getCount()==original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
