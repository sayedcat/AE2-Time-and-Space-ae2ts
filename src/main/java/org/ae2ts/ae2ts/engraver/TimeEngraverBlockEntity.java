package org.ae2ts.ae2ts.engraver;

import appeng.api.networking.*;
import appeng.api.util.AECableType;
import appeng.core.definitions.AEItems;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.*;
import java.util.EnumSet;

public final class TimeEngraverBlockEntity extends BlockEntity implements MenuProvider, IInWorldGridNodeHost, org.ae2ts.ae2ts.machine.TimeMachineStatus {
    public static final int BATCH_LIMIT = 1, BASE_PROCESSING_TICKS = 160, INPUT_CAPACITY = 16384, OUTPUT_CAPACITY = 16384;
    public static final int INPUT_SLOTS = 6, INVENTORY_SLOTS = 11;
    // Keep the original input/output/card indices stable for existing worlds.
    public static int inputSlot(int index) { return index == 0 ? 0 : index + 5; }
    public static boolean isInputSlot(int slot) { return slot == 0 || slot >= 6 && slot < INVENTORY_SLOTS; }
    public static final double TASK_ENERGY_FE = 16_000_000;
    private final IManagedGridNode node = GridHelper.createManagedNode(this, new IGridNodeListener<TimeEngraverBlockEntity>() {
        @Override public void onSaveChanges(TimeEngraverBlockEntity owner, IGridNode gridNode) { owner.setChanged(); }
    }).setInWorldNode(true).setFlags().setIdlePowerUsage(0).setExposedOnSides(EnumSet.allOf(Direction.class));
    private final org.ae2ts.ae2ts.machine.MachineEnergyBuffer energyBuffer =
            new org.ae2ts.ae2ts.machine.MachineEnergyBuffer((int) TASK_ENERGY_FE, this::setChanged);
    public org.ae2ts.ae2ts.machine.MachineEnergyBuffer energyBuffer() { return energyBuffer; }
    public void attachBatchCredit(ItemStack stack){batchWork.attachCredit(this,stack);}
    private boolean batchMode;
    private final org.ae2ts.ae2ts.machine.TierLocalWork batchWork=new org.ae2ts.ae2ts.machine.TierLocalWork();
    private int progress, duration, batchSize, status, completionFlash;
    private boolean autoOutput;
    private int outputMask; // Output faces must be selected manually.
    private ResourceLocation recipeId;
    private ItemStack batchInput = ItemStack.EMPTY;
    private int batchSlot;
    private boolean completing;
    private long visualBatch;
    private int visualProgress,visualDuration,visualSpeed=1,visualStatus=-1,visualCards=-1;
    private long visualSentTick=Long.MIN_VALUE,clientVisualTick,visualSentBatch=-1;
    private double clientVisualPhase;
    private boolean clientVisualWorking;
    public int animationCards(){return org.ae2ts.ae2ts.upgrade.HyperspacetimeCard.localInstalled(inventory,2)?4:Integer.numberOfTrailingZeros(speedMultiplier());}
    public double animationSeconds(float partial){
        if(level==null)return clientVisualPhase*6;
        double elapsed=clientVisualWorking?Math.clamp(level.getGameTime()-clientVisualTick+partial,0,4):0;
        return Math.clamp(clientVisualPhase+elapsed*visualSpeed/Math.max(1,visualDuration),0,1)*6;
    }
    public boolean animationVisible(){return clientVisualWorking||visualProgress>0;}
    public int visualCardCount(){return visualCards<0?0:visualCards;}

    private final ItemStackHandler inventory = new ItemStackHandler(INVENTORY_SLOTS) {
        @Override public int getSlotLimit(int slot) { return isInputSlot(slot) ? INPUT_CAPACITY : slot == 1 ? OUTPUT_CAPACITY : 1; }
        @Override protected int getStackLimit(int slot, ItemStack stack) { return isInputSlot(slot) || slot == 1 ? getSlotLimit(slot) : super.getStackLimit(slot, stack); }
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return super.extractItem(slot,Math.min(amount,getStackInSlot(slot).getMaxStackSize()),simulate);}
        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return isInputSlot(slot) ? !stack.isEmpty() : slot >= 2 && slot < 6 && org.ae2ts.ae2ts.upgrade.HyperspacetimeCard.localAccepts(this,slot,2,stack);
        }
        @Override protected void onContentsChanged(int slot) {
            if (slot == batchSlot && !completing && (!ItemStack.isSameItemSameComponents(getStackInSlot(slot), batchInput)
                    || getStackInSlot(slot).getCount() < batchSize)) resetBatch();
            setChanged();
        }
        @Override public CompoundTag serializeNBT(HolderLookup.Provider registries) {
            // Keep inventory persistence consistent with AE2TS machines.
            var tag = new CompoundTag();
            tag.putInt("LayoutVersion", 3);
            var items = new ListTag();
            for (int slot = 0; slot < getSlots(); slot++) {
                var stack = getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    var entry = new CompoundTag();
                    entry.putInt("Slot", slot);
                    entry.putInt("StoredCount", stack.getCount());
                    entry.put("Stack", stack.copyWithCount(1).save(registries));
                    items.add(entry);
                }
            }
            tag.put("StoredItems", items);
            return tag;
        }
        @Override public void deserializeNBT(HolderLookup.Provider registries, CompoundTag tag) {
            setSize(INVENTORY_SLOTS);
            if (tag.contains("StoredItems", Tag.TAG_LIST)) {
                var items = tag.getList("StoredItems", Tag.TAG_COMPOUND);
                for (int i = 0; i < items.size(); i++) {
                    var entry = items.getCompound(i);
                    int slot = entry.getInt("Slot");
                    if (slot >= 0 && slot < INVENTORY_SLOTS) {
                        var stack = ItemStack.parseOptional(registries, entry.getCompound("Stack"));
                        if (slot == 2 && tag.getInt("LayoutVersion") < 2 && stack.is(AEItems.SPEED_CARD.asItem())) {
                            for (int card = 0; card < Math.clamp(entry.getInt("StoredCount"), 0, 4); card++) stacks.set(2 + card, stack.copyWithCount(1));
                            continue;
                        }
                        int stored=Math.max(0,entry.getInt("StoredCount"));
                        if(stored>getSlotLimit(slot))batchWork.overflow(stack.copyWithCount(stored-getSlotLimit(slot)),slot==1);
                        stack.setCount(Math.min(stored,getSlotLimit(slot)));
                        stacks.set(slot, stack);
                    }
                }
            } else {
                // Accept the standard item-handler list format as well.
                var items = tag.getList("Items", Tag.TAG_COMPOUND);
                for (int i = 0; i < items.size(); i++) {
                    var entry = items.getCompound(i);
                    int slot = entry.getInt("Slot");
                    if (slot >= 0 && slot < INVENTORY_SLOTS) stacks.set(slot, ItemStack.parseOptional(registries, entry));
                }
            }
        }
    };
    public final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return switch (index) {
            case 0 -> progress; case 1 -> duration; case 2 -> batchSize; case 3 -> status;
            case 4 -> autoOutput ? 1 : 0; case 5 -> outputMask; case 6 -> completionFlash;
            case 7 -> energyBuffer.getEnergyStored() & 0xFFFF;
            case 8 -> energyBuffer.getEnergyStored() >>> 16;
            case 9 -> energyBuffer.getMaxEnergyStored() & 0xFFFF;
            case 10 -> energyBuffer.getMaxEnergyStored() >>> 16;
            default -> 0;
        }; }
        @Override public void set(int index, int value) { switch (index) {
            case 0 -> progress = value; case 1 -> duration = value; case 2 -> batchSize = value; case 3 -> status = value;
            case 4 -> autoOutput = value != 0; case 5 -> outputMask = value & 63; case 6 -> completionFlash = value;
        } }
        @Override public int getCount() { return 11; }
    };
    public TimeEngraverBlockEntity(BlockPos pos, BlockState state) {
        super(TimeEngraverRegistration.ENTITY.get(), pos, state);
        updateConnectionSides(state);
    }
    private void updateConnectionSides(BlockState state) {
        var sides = EnumSet.allOf(Direction.class);
        sides.remove(state.getValue(TimeEngraverBlock.FACING));
        node.setExposedOnSides(sides);
    }
    @Override public void setBlockState(BlockState state) {
        var previous = getBlockState();
        super.setBlockState(state);
        if (node != null && previous.getValue(TimeEngraverBlock.FACING) != state.getValue(TimeEngraverBlock.FACING))
            updateConnectionSides(state);
    }
    public ItemStackHandler inventory() { return inventory; }
    public IItemHandler automation() { return automation(null); }
    public IItemHandler automation(Direction side) {
        return new IItemHandler() {
            private int actual(int slot) {
                if (slot < 0 || slot >= getSlots()) throw new IndexOutOfBoundsException(slot);
                return slot < 2 ? slot : slot + 4;
            }
            @Override public int getSlots() { return INPUT_SLOTS + 1; }
            @Override public ItemStack getStackInSlot(int slot) { return inventory.getStackInSlot(actual(slot)); }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return isInputSlot(actual(slot)) ? inventory.insertItem(actual(slot), stack, simulate) : stack; }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot == 1 && (side == null || allowsOutput(side)) ? inventory.extractItem(1, amount, simulate) : ItemStack.EMPTY;
            }
            @Override public int getSlotLimit(int slot) { return inventory.getSlotLimit(actual(slot)); }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return isInputSlot(actual(slot)) && inventory.isItemValid(actual(slot), stack); }
        };
    }
    public IManagedGridNode mainNode() { return node; }
    public int speedMultiplier() {
        if(org.ae2ts.ae2ts.upgrade.HyperspacetimeCard.localInstalled(inventory,2))return Integer.MAX_VALUE;
        int cards = 0;
        for (int slot = 2; slot < 6; slot++) if (inventory.getStackInSlot(slot).is(AEItems.SPEED_CARD.asItem())) cards++;
        return 1 << cards;
    }
    public boolean autoOutput() { return autoOutput; }
    public int outputMask() { return outputMask; }
    public void toggleAutoOutput() { autoOutput = !autoOutput; setChanged(); }
    public void toggleOutputSide(int side) { if (side >= 0 && side < 6) { outputMask ^= 1 << side; setChanged(); } }
    public Direction relativeDirection(int side) {
        var front = getBlockState().getValue(TimeEngraverBlock.FACING);
        return switch (side) { case 0 -> front; case 1 -> front.getOpposite(); case 2 -> front.getCounterClockWise();
            case 3 -> front.getClockWise(); case 4 -> Direction.UP; default -> Direction.DOWN; };
    }
    private boolean allowsOutput(Direction direction) {
        for (int side = 0; side < 6; side++) if (relativeDirection(side) == direction) return (outputMask & (1 << side)) != 0;
        return false;
    }
    private void pushOutput() {
        if (!autoOutput || inventory.getStackInSlot(1).isEmpty()) return;
        for (int side = 0; side < 6; side++) {
            if ((outputMask & (1 << side)) == 0) continue;
            var direction = relativeDirection(side);
            var target = worldPosition.relative(direction);
            if (!level.hasChunkAt(target)) continue;
            var handler = level.getCapability(Capabilities.ItemHandler.BLOCK, target, direction.getOpposite());
            if (handler == null) continue;
            var output = inventory.getStackInSlot(1);
            int offered = Math.min(output.getCount(), output.getMaxStackSize());
            var remainder = ItemHandlerHelper.insertItemStacked(handler, output.copyWithCount(offered), false);
            int moved = offered - remainder.getCount();
            if (moved > 0) inventory.setStackInSlot(1, output.copyWithCount(output.getCount() - moved));
            if (inventory.getStackInSlot(1).isEmpty()) break;
        }
    }
    @Override public IGridNode getGridNode(Direction side) {
        var front=getBlockState().getValue(TimeEngraverBlock.FACING);
        return side==front ? null : node.getNode();
    }
    @Override public AECableType getCableConnectionType(Direction side) {
        var front=getBlockState().getValue(TimeEngraverBlock.FACING);
        return side==front ? AECableType.NONE : AECableType.COVERED;
    }
    private net.minecraft.world.item.crafting.RecipeHolder<TimeEngravingRecipe> findRecipe(ItemStack input) {
        return level == null || input.isEmpty() ? null : level.getRecipeManager()
                .getRecipeFor(TimeEngraverRegistration.RECIPE_TYPE.get(), new SingleRecipeInput(input), level).orElse(null);
    }
    private void resetBatch() { progress = 0; duration = 0; batchSize = 0; recipeId = null; batchInput = ItemStack.EMPTY; batchSlot = 0; }
    private int selectInput() {
        int fallback = -1;
        var output = inventory.getStackInSlot(1);
        for (int i = 0; i < INPUT_SLOTS; i++) {
            int slot = inputSlot(i);
            var input = inventory.getStackInSlot(slot);
            var holder = findRecipe(input);
            if (holder == null || input.getCount() > INPUT_CAPACITY) continue;
            if (fallback < 0) fallback = slot;
            var result = holder.value().result();
            long amount = (long) result.getCount() * Math.min(BATCH_LIMIT, input.getCount());
            if ((output.isEmpty() || ItemStack.isSameItemSameComponents(output, result))
                    && amount + output.getCount() <= OUTPUT_CAPACITY) return slot;
        }
        return fallback;
    }
    public void resetImmediateProcessing() { batchWork.resetProgress();batchMode=false;resetBatch(); status = 0; completionFlash = 0; updateLit(); setChanged(); }
    public static void tick(Level level, BlockPos pos, BlockState state, TimeEngraverBlockEntity machine) { machine.work(); }
    private void work() {
        if (level == null || level.isClientSide) return;
        if (!node.isReady()) { node.setVisualRepresentation(TimeEngraverRegistration.ITEM.get()); node.create(level, worldPosition); }
        energyBuffer.charge(node);
        pushOutput();
        if (completionFlash > 0) completionFlash--;
        status = 0;
        completing=true;
        boolean multi;
        try {multi=batchWork.tick(this,"engraver",inventory,java.util.stream.IntStream.range(0,INPUT_SLOTS).map(TimeEngraverBlockEntity::inputSlot).toArray(),1,OUTPUT_CAPACITY,energyBuffer,node,speedMultiplier());}
        finally {completing=false;}
        if(multi){
            if(!batchMode||duration>0&&batchWork.duration()==0&&batchWork.status()==1)visualBatch++;
            batchMode=true;recipeId=null;
            progress=batchWork.progress();duration=batchWork.duration();status=batchWork.status();batchSize=1;
            updateLit();syncAnimation();return;
        }
        if(batchMode){resetBatch();batchMode=false;}
        if (duration <= 0) {
            int selected = selectInput();
            if (selected < 0) { resetBatch(); updateLit(); syncAnimation(); return; }
            batchSlot = selected;
        }
        var input = inventory.getStackInSlot(batchSlot);
        var holder = findRecipe(input);
        if (holder == null || input.getCount() > INPUT_CAPACITY) { resetBatch(); updateLit(); syncAnimation(); return; }
        var recipe = holder.value();
        if (!holder.id().equals(recipeId) || duration != recipe.ticks() || batchSize < 1 || batchSize > input.getCount()
                || !ItemStack.isSameItemSameComponents(input, batchInput)) {
            int selected = batchSlot;
            resetBatch(); batchSlot = selected; recipeId = holder.id(); duration = recipe.ticks();
            visualBatch++;
            batchSize = Math.min(BATCH_LIMIT, input.getCount()); batchInput = input.copyWithCount(1);
        }
        var produced = recipe.result().copyWithCount(recipe.result().getCount() * batchSize);
        var output = inventory.getStackInSlot(1);
        int capacity = OUTPUT_CAPACITY;
        if ((!output.isEmpty() && !ItemStack.isSameItemSameComponents(output, produced)) || output.getCount() + produced.getCount() > capacity) status = 3;
        else {
            int step = Math.min(speedMultiplier(), duration - progress);
            double energy = TASK_ENERGY_FE * step / duration;
            if (energyBuffer.consume(energy)) {
                status = 1; progress += step;
                visualProgress=progress;visualDuration=duration;
                org.ae2ts.ae2ts.vector.work.WorkTimeCollection.progressed(this, step);
                if (progress >= duration) {
                    completing = true;
                    int remaining = input.getCount() - batchSize;
                    inventory.setStackInSlot(batchSlot, remaining == 0 ? ItemStack.EMPTY : input.copyWithCount(remaining));
                    inventory.setStackInSlot(1, produced.copyWithCount(output.getCount() + produced.getCount()));
                    completing = false; resetBatch(); status = 0; completionFlash = 6;
                    pushOutput();
                }
                setChanged();
            } else status = 2;
        }
        updateLit();
        syncAnimation();
    }
    private void syncAnimation(){
        if(level==null||level.isClientSide)return;
        int cards=animationCards();
        boolean clearing=duration==0&&completionFlash==0&&visualProgress>0;
        if(duration>0){visualProgress=progress;visualDuration=duration;}
        else if(completionFlash==0){visualProgress=0;visualDuration=0;}
        if(clearing||visualSentBatch!=visualBatch||visualStatus!=status||visualCards!=cards||visualSentTick==Long.MIN_VALUE||level.getGameTime()-visualSentTick>=4&&status==1){
            visualStatus=status;visualCards=cards;visualSpeed=speedMultiplier();visualSentTick=level.getGameTime();visualSentBatch=visualBatch;
            level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),2);
        }
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){
        var tag=new CompoundTag();tag.putInt("VisualProgress",duration>0?progress:visualProgress);
        tag.putInt("VisualDuration",duration>0?duration:visualDuration);tag.putInt("VisualSpeed",speedMultiplier());
        tag.putInt("VisualCards",animationCards());tag.putBoolean("VisualWorking",status==1);tag.putLong("VisualBatch",visualBatch);return tag;
    }
    @Override public void handleUpdateTag(CompoundTag tag,HolderLookup.Provider registries){
        visualProgress=Math.max(0,tag.getInt("VisualProgress"));visualDuration=Math.max(0,tag.getInt("VisualDuration"));
        visualSpeed=Math.clamp(tag.getInt("VisualSpeed"),1,16);visualCards=Math.clamp(tag.getInt("VisualCards"),0,4);
        clientVisualWorking=tag.getBoolean("VisualWorking");visualBatch=tag.getLong("VisualBatch");
        clientVisualPhase=Math.clamp((double)visualProgress/Math.max(1,visualDuration),0,1);clientVisualTick=level==null?0:level.getGameTime();
    }
    @Override public void onDataPacket(net.minecraft.network.Connection connection,net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet,HolderLookup.Provider registries){handleUpdateTag(packet.getTag(),registries);}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    private void updateLit() {
        if (getBlockState().getValue(TimeEngraverBlock.LIT) != (status == 1))
            level.setBlock(worldPosition, getBlockState().setValue(TimeEngraverBlock.LIT, status == 1), 3);
    }
    @Override public void setRemoved() { node.destroy(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { node.destroy(); super.onChunkUnloaded(); }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("inventory", inventory.serializeNBT(registries));
        tag.putInt("progress", progress); tag.putInt("duration", duration); tag.putInt("batchSize", batchSize);
        tag.putInt("batchSlot", batchSlot);
        tag.put("batchInput", batchInput.copyWithCount(batchInput.isEmpty() ? 0 : 1).saveOptional(registries));
        tag.putBoolean("autoOutput", autoOutput); tag.putInt("outputMask", outputMask); tag.putInt("completionFlash", completionFlash);
        if (recipeId != null) tag.putString("recipe", recipeId.toString());
        batchWork.save(tag,registries);
        energyBuffer.save(tag);
        node.saveToNBT(tag);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        batchWork.load(tag,registries);
        inventory.deserializeNBT(registries, tag.getCompound("inventory"));
        progress = Math.max(0, tag.getInt("progress")); duration = tag.getInt("duration"); batchSize = tag.getInt("batchSize");
        batchSlot = tag.getInt("batchSlot");
        batchInput = ItemStack.parseOptional(registries, tag.getCompound("batchInput"));
        recipeId = ResourceLocation.tryParse(tag.getString("recipe"));
        autoOutput = tag.getBoolean("autoOutput"); outputMask = tag.getInt("outputMask") & 63;
        completionFlash = Math.clamp(tag.getInt("completionFlash"), 0, 6);
        if (!isInputSlot(batchSlot) || duration < 1 || progress >= duration || batchSize < 1 || batchSize > BATCH_LIMIT) resetBatch();
        energyBuffer.load(tag);
        if (!node.isReady()) node.loadFromNBT(tag);
    }
    @Override public Component getDisplayName() { return Component.translatable("block.ae2ts.time_engraver"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) { return new TimeEngraverMenu(id, playerInventory, this); }
}
