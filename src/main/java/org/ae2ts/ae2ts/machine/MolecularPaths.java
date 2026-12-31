package org.ae2ts.ae2ts.machine;

import java.util.*;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.ae2ts.ae2ts.block.UnificationControllerEntity;
import org.ae2ts.ae2ts.hollow.MolecularRecipe;

/** A directory page carries at most ten summaries. A recipe page carries one complete recipe. */
public final class MolecularPaths {
    public static final int ROWS = 5;
    public record Query(int pending, int chosen, ResourceLocation item, int index) {
        public static Query directory(int pending, int chosen) { return new Query(pending, chosen, null, 0); }
        public static Query recipe(ResourceLocation item, int index) { return new Query(0, 0, item, index); }

        void write(FriendlyByteBuf b) {
            b.writeVarInt(pending);
            b.writeVarInt(chosen);
            b.writeNullable(item, FriendlyByteBuf::writeResourceLocation);
            b.writeVarInt(index);
        }
        static Query read(FriendlyByteBuf b) {
            return new Query(b.readVarInt(), b.readVarInt(), b.readNullable(FriendlyByteBuf::readResourceLocation), b.readVarInt());
        }
    }

    public record Entry(ResourceLocation item, int count, GenericStack preview, int otherMaterials) {}
    public record Group(int page, int total, List<Entry> entries) {
        public Group { entries = List.copyOf(entries); }
        public int pages() { return Math.max(1, (total + ROWS - 1) / ROWS); }
        private static Group of(List<Entry> all, int requested) {
            int page = Math.clamp(requested, 0, Math.max(0, all.size() - 1) / ROWS);
            int start = page * ROWS;
            return new Group(page, all.size(), all.subList(start, Math.min(start + ROWS, all.size())));
        }
        private void write(RegistryFriendlyByteBuf b) {
            b.writeVarInt(page);
            b.writeVarInt(total);
            b.writeVarInt(entries.size());
            for (var e : entries) {
                b.writeResourceLocation(e.item);
                b.writeVarInt(e.count);
                b.writeBoolean(e.preview != null);
                if (e.preview != null) {
                    GenericStack.STREAM_CODEC.encode(b, e.preview);
                    b.writeVarInt(e.otherMaterials);
                }
            }
        }
        private static Group read(RegistryFriendlyByteBuf b) {
            int page = b.readVarInt(), total = b.readVarInt(), count = b.readVarInt();
            if (count < 0 || count > ROWS) throw new IllegalArgumentException("Invalid path directory size");
            var items = new ArrayList<Entry>(count);
            for (int i=0; i<count; i++) {
                var item = b.readResourceLocation();
                int options = b.readVarInt();
                var preview = b.readBoolean() ? GenericStack.STREAM_CODEC.decode(b) : null;
                items.add(new Entry(item, options, preview, preview == null ? 0 : b.readVarInt()));
            }
            return new Group(page, total, items);
        }
    }

    public sealed interface Page permits Directory, Detail {
        void write(RegistryFriendlyByteBuf b);
        static Page read(RegistryFriendlyByteBuf b) {
            if (!b.readBoolean()) return new Directory(Group.read(b), Group.read(b));
            var item = b.readResourceLocation();
            int index = b.readVarInt(), total = b.readVarInt();
            boolean chosen = b.readBoolean(), locked = b.readBoolean();
            var type = b.readResourceLocation();
            var recipe = new MolecularRecipe(b.readResourceLocation(), b.readVarInt(), MegastructureStatusNetwork.readStacks(b));
            return new Detail(item, index, total, chosen, locked, type, recipe);
        }
    }

    public record Directory(Group pending, Group chosen) implements Page {
        public void write(RegistryFriendlyByteBuf b) {
            b.writeBoolean(false);
            pending.write(b);
            chosen.write(b);
        }
    }
    public record Detail(ResourceLocation item, int index, int total, boolean chosen, boolean locked,
                         ResourceLocation type, MolecularRecipe recipe) implements Page {
        public void write(RegistryFriendlyByteBuf b) {
            b.writeBoolean(true);
            b.writeResourceLocation(item);
            b.writeVarInt(index);
            b.writeVarInt(total);
            b.writeBoolean(chosen);
            b.writeBoolean(locked);
            b.writeResourceLocation(type);
            b.writeResourceLocation(recipe.id());
            b.writeVarInt(recipe.required());
            MegastructureStatusNetwork.writeStacks(b, recipe.materials());
        }
    }

    public static Page snapshot(UnificationControllerEntity host, Query query) {
        if (query == null) return null;
        var state = host.unweaver();
        var items = state.pathItems();
        if (query.item != null && items.contains(query.item)) {
            var options = state.recipes(query.item);
            if (!options.isEmpty()) {
                var selected = state.selected(query.item, options);
                int index = query.index < 0 && selected != null ? options.indexOf(selected)
                        : Math.clamp(query.index, 0, options.size()-1);
                var option = options.get(index);
                var type = host.getLevel().getRecipeManager().byKey(option.id())
                        // The three batch machines share a serializer, but have separate recipe categories.
                        .map(h -> h.value() instanceof BatchRecipe batch
                                ? ResourceLocation.fromNamespaceAndPath("ae2ts", "batch_" + batch.machine())
                                : BuiltInRegistries.RECIPE_TYPE.getKey(h.value().getType()))
                        .orElse(option.id());
                return new Detail(query.item, index, options.size(), option.equals(selected),
                        state.locked(query.item), type, option);
            }
        }
        var pending = new ArrayList<Entry>();
        var chosen = new ArrayList<Entry>();
        for (var id : items) {
            var options = state.recipes(id);
            if (options.isEmpty()) continue;
            var selected = state.selected(id, options);
            if (selected == null) pending.add(new Entry(id, options.size(), null, 0));
            else chosen.add(new Entry(id, options.size(), selected.materials().getFirst(), selected.materials().size()-1));
        }
        return new Directory(Group.of(pending, query.pending), Group.of(chosen, query.chosen));
    }

    private MolecularPaths() {}
}
