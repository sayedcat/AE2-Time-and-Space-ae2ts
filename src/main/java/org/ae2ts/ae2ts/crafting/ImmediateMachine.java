package org.ae2ts.ae2ts.crafting;

import java.util.ArrayList;
import java.util.List;
import appeng.api.inventories.InternalInventory;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.blockentity.misc.ChargerBlockEntity;
import appeng.recipes.handlers.InscriberProcessType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity;
import org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity;

final class ImmediateMachine {
    final BlockEntity block;
    final Object chamber;
    final List<Slot> inputs;
    final List<Slot> outputs;
    final String recipeKind;
    final Runnable reset;
    ImmediateWirelessOverflow overflow;
    appeng.helpers.patternprovider.PatternProviderLogic provider;

    private ImmediateMachine(BlockEntity block, Object chamber, List<Slot> inputs, List<Slot> outputs,
            String recipeKind, Runnable reset) {
        this.block = block; this.chamber = chamber; this.inputs = inputs; this.outputs = outputs;
        this.recipeKind = recipeKind; this.reset = reset;
    }

    static List<ImmediateMachine> find(BlockEntity block) {
        if (block == null || block.isRemoved()) return List.of();
        String id = BuiltInRegistries.BLOCK.getKey(block.getBlockState().getBlock()).toString();
        var result = new ArrayList<ImmediateMachine>();
        if(block instanceof net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity furnace){
            var raw=(net.minecraft.world.Container)furnace;
            result.add(new ImmediateMachine(block,block,List.of(Slot.container(raw,0)),List.of(Slot.container(raw,2)),"minecraft:smelting",()->{}));
        }else if (block instanceof TimeInjectorBlockEntity machine) {
            result.add(handler(block, machine.inventory(), "ae2ts:time_injection", machine::resetImmediateProcessing));
        } else if (block instanceof TimeEngraverBlockEntity machine) {
            result.add(handler(block, machine.inventory(), "ae2ts:time_engraving", machine::resetImmediateProcessing));
        } else if (block instanceof ChargerBlockEntity machine) {
            result.add(new ImmediateMachine(block, block, List.of(Slot.internal(machine.getInternalInventory(), 0)),
                    List.of(), "ae2:charger", () -> MachineReflection.set(block, "working", false)));
        } else if (block instanceof InscriberBlockEntity machine) {
            result.add(inscriber(block, block, machine.getInternalInventory(), () -> {
                MachineReflection.set(block, "processingTime", 0);
                MachineReflection.set(block, "finalStep", 0);
                MachineReflection.set(block, "cachedTask", null);
                machine.setSmash(false);
                machine.markForUpdate();
            }));
        } else if (id.equals("extendedae:ex_inscriber")) {
            for (Object thread : (Object[]) MachineReflection.get(block, "threads")) {
                var inventory = (InternalInventory) MachineReflection.call(thread, "getInternalInventory");
                result.add(inscriber(block, thread, inventory, () -> {
                    MachineReflection.set(thread, "processingTime", 0);
                    MachineReflection.set(thread, "finalStep", 0);
                    MachineReflection.set(thread, "cachedTask", null);
                    MachineReflection.call(thread, "setSmash", false);
                }));
            }
        } else if (id.equals("ae2:molecular_assembler") || id.equals("ae2lt:pigmee_molecular_assembler")) {
            var inventory = (InternalInventory) MachineReflection.call(block, "getInternalInventory");
            result.add(assembler(block, block, inventory, () -> {
                if (id.startsWith("ae2lt:")) MachineReflection.call(block, "clearAutomaticJob");
                else {
                    MachineReflection.set(block, "forcePlan", false);
                    MachineReflection.set(block, "myPlan", null);
                    MachineReflection.set(block, "myPattern", ItemStack.EMPTY);
                    MachineReflection.set(block, "pushDirection", null);
                    MachineReflection.call(block, "updateSleepiness");
                }
                MachineReflection.set(block, "progress", 0d);
            }));
        } else if (id.equals("extendedae:ex_molecular_assembler")) {
            for (Object thread : (Object[]) MachineReflection.get(block, "threads")) {
                result.add(assembler(block, thread,
                        (InternalInventory) MachineReflection.call(thread, "getInternalInventory"), () -> {
                            MachineReflection.call(thread, "stop");
                            MachineReflection.set(thread, "output", ItemStack.EMPTY);
                        }));
            }
        } else {
            String kind = switch (id) {
                case "extendedae:crystal_assembler" -> "extendedae:crystal_assembler";
                case "extendedae:circuit_cutter" -> "extendedae:circuit_cutter";
                case "advanced_ae:reaction_chamber" -> "advanced_ae:reaction";
                case "ae2cs:crystal_aggregator" -> "ae2cs:crystal_aggregator_recipe_serializer";
                case "ae2lt:overload_processing_factory" -> "ae2lt:overload_processing";
                default -> null;
            };
            if (kind == null) return List.of();
            if (id.equals("ae2lt:overload_processing_factory")) {
                // The processing inventory excludes the matrix and upgrade inventories.
                var inv = (IItemHandlerModifiable) MachineReflection.call(block, "getInventory");
                var in = new ArrayList<Slot>(); var out = new ArrayList<Slot>();
                int inputSlots = ((Number) MachineReflection.get(inv, "INPUT_SLOT_COUNT")).intValue();
                int outputSlots = ((Number) MachineReflection.get(inv, "OUTPUT_SLOT_COUNT")).intValue();
                int outputStart = ((Number) MachineReflection.get(inv, "SLOT_OUTPUT_0")).intValue();
                for (int i = 0; i < inputSlots; i++) in.add(Slot.handler(inv, i));
                for (int i = outputStart; i < outputStart + outputSlots; i++) out.add(Slot.handler(inv, i));
                result.add(new ImmediateMachine(block, block, in, out, kind,
                        () -> MachineReflection.call(block, "abortProcessing")));
            } else {
                String inMethod = id.startsWith("ae2cs:") ? "getInputInv" : "getInput";
                String outMethod = id.startsWith("ae2cs:") ? "getOutputInv" : "getOutput";
                var in = (InternalInventory) MachineReflection.call(block, inMethod);
                var out = (InternalInventory) MachineReflection.call(block, outMethod);
                result.add(new ImmediateMachine(block, block, slots(in, 0, in.size()), slots(out, 0, out.size()), kind, () -> {
                    if (id.startsWith("extendedae:")) {
                        MachineReflection.call(block, "setProgress", 0);
                        MachineReflection.call(block, "setWorking", false);
                    } else if (id.startsWith("advanced_ae:")) {
                        MachineReflection.set(block, "processingTime", 0);
                        MachineReflection.set(block, "cachedTask", null);
                        MachineReflection.call(block, "setWorking", false);
                    } else {
                        MachineReflection.set(block, "recipeProgress", 0);
                        MachineReflection.set(block, "activeRecipe", null);
                        MachineReflection.set(block, "needRefreshRecipeState", true);
                    }
                }));
            }
        }
        return result;
    }

    private static ImmediateMachine handler(BlockEntity block, IItemHandlerModifiable inv, String kind, Runnable reset) {
        var inputs=new ArrayList<Slot>();
        int count=block instanceof TimeInjectorBlockEntity?TimeInjectorBlockEntity.INPUT_SLOTS:org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity.INPUT_SLOTS;
        for(int i=0;i<count;i++)inputs.add(Slot.handler(inv,i==0?0:i+5));
        return new ImmediateMachine(block, block, inputs, List.of(Slot.handler(inv, 1)), kind, reset);
    }

    private static ImmediateMachine inscriber(BlockEntity block, Object chamber, InternalInventory inv, Runnable reset) {
        var in = new ArrayList<Slot>();
        // Classify installed templates independently of getTask(): a partial PRESS
        // delivery has no recipe yet, but its top/bottom materials are still real inputs.
        for (int slot=0;slot<2;slot++) {
            var stack=inv.getStackInSlot(slot);boolean template=appeng.core.definitions.AEItems.NAME_PRESS.is(stack);
            if (!stack.isEmpty() && !template)
                for (var holder : appeng.blockentity.misc.InscriberRecipes.getRecipes(block.getLevel())) {
                    var recipe=holder.value();
                    if (recipe.getProcessType()==InscriberProcessType.INSCRIBE
                            && (recipe.getTopOptional().test(stack)||recipe.getBottomOptional().test(stack))) {
                        template=true;break;
                    }
                }
            if (!template) in.add(Slot.internal(inv,slot));
        }
        in.add(Slot.internal(inv, 2));
        return new ImmediateMachine(block, chamber, in, List.of(Slot.internal(inv, 3)), "ae2:inscriber", reset);
    }

    private static ImmediateMachine assembler(BlockEntity block, Object chamber, InternalInventory inv, Runnable reset) {
        return new ImmediateMachine(block, chamber, slots(inv, 0, 9), slots(inv, 9, 10), "minecraft:crafting", reset);
    }

    private static List<Slot> slots(InternalInventory inv, int from, int to) {
        var result = new ArrayList<Slot>();
        for (int i = from; i < to; i++) result.add(Slot.internal(inv, i));
        return result;
    }

    KeyCounter inputContents() {
        var result = block instanceof ChargerBlockEntity && chargerHasOutput() ? new KeyCounter() : contents(inputs);
        if (overflow != null) result.addAll(overflow.contents());
        return result;
    }
    KeyCounter outputContents() {
        return block instanceof ChargerBlockEntity ? (chargerHasOutput() ? contents(inputs) : new KeyCounter()) : contents(outputs);
    }
    private boolean chargerHasOutput() {
        var stack = inputs.getFirst().get();
        return !stack.isEmpty() && appeng.blockentity.misc.ChargerRecipes.findRecipe(block.getLevel(), stack) == null;
    }
    private static KeyCounter contents(List<Slot> slots) {
        var result = new KeyCounter();
        for (var slot : slots) {
            var stack = slot.get();
            if (!stack.isEmpty()) result.add(AEItemKey.of(stack), stack.getCount());
        }
        return result;
    }

    void clearWork() {
        // Optional addon internals may change between versions. Keep a full rollback snapshot before clearing anything.
        var saved = block.saveWithoutMetadata(block.getLevel().registryAccess());
        var savedProvider = overflow == null ? null : overflow.host().saveWithoutMetadata(block.getLevel().registryAccess());
        try {
            inputs.forEach(slot -> slot.set(ItemStack.EMPTY));
            outputs.forEach(slot -> slot.set(ItemStack.EMPTY));
            reset.run();
            if (overflow != null) overflow.clear();
            if(!inputContents().isEmpty()||!outputContents().isEmpty())
                throw new IllegalStateException("Machine retained items during immediate recall");
            block.setChanged();
        } catch (RuntimeException unsupported) {
            block.loadWithComponents(saved, block.getLevel().registryAccess());
            if (savedProvider != null) overflow.host().loadWithComponents(savedProvider,block.getLevel().registryAccess());
            throw unsupported;
        }
    }

    private interface Slot {
        ItemStack get();
        void set(ItemStack stack);
        static Slot container(net.minecraft.world.Container inventory,int slot){
            return new Slot(){public ItemStack get(){return inventory.getItem(slot);}public void set(ItemStack stack){inventory.setItem(slot,stack);}};
        }
        static Slot internal(InternalInventory inv, int slot) {
            return new Slot() {
                public ItemStack get() { return inv.getStackInSlot(slot); }
                public void set(ItemStack stack) { inv.setItemDirect(slot, stack); }
            };
        }
        static Slot handler(IItemHandlerModifiable inv, int slot) {
            return new Slot() {
                public ItemStack get() { return inv.getStackInSlot(slot); }
                public void set(ItemStack stack) { inv.setStackInSlot(slot, stack); }
            };
        }
    }
}
