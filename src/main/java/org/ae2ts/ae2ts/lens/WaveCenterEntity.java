package org.ae2ts.ae2ts.lens;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class WaveCenterEntity extends BlockEntity {
    static final int BANDS = PrismSpectrum.WHITE + 1;
    static final int AUTO = Integer.MAX_VALUE;
    private final int[] spectrum = new int[3 * BANDS];
    private int color = -1, limit = AUTO;
    private int total, emitted;
    private boolean formed, loop;

    public WaveCenterEntity(BlockPos pos,BlockState state) {
        super(LensRegistration.WAVE_ENTITY.get(),pos,state);
    }

    @Override public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) SpectrumNetwork.add(level,worldPosition);
    }

    private void detach() {
        if (level != null && !level.isClientSide) SpectrumNetwork.remove(level,worldPosition);
    }
    @Override public void setRemoved() { detach(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { detach(); super.onChunkUnloaded(); }

    public boolean formed() { return formed; }
    public boolean loop() { return loop; }
    public int color() { return color; }
    public int limit() { return limit; }
    public int total() { return total; }
    public int emitted() { return emitted; }
    public int strength(int channel,int band) { return spectrum[channel*BANDS+band]; }

    void reset() {
        Arrays.fill(spectrum,0);
        formed = loop = false;
        total = emitted = 0;
    }

    // Evaluated once, after all incoming paths have been resolved in this pass.
    // A cyclic component can still show its independent sources, but may never emit.
    SpectrumNetwork.Combined measure(WaveCenterStructure.Ports ports,
            Map<BlockPos,List<PrismSpectrum.Hit>> inputs, boolean cyclic) {
        formed = true;
        loop = cyclic;
        for (int i=0; i<3; i++) {
            for (var hit : inputs.get(ports.inputs().get(i))) {
                int index = i*BANDS + hit.color();
                spectrum[index] = (int)Math.min(Integer.MAX_VALUE,(long)spectrum[index]+hit.strength());
                total = (int)Math.min(Integer.MAX_VALUE,(long)total+hit.strength());
            }
        }
        emitted = cyclic || color < 0 ? 0 : Math.min(total,limit);
        return emitted == 0 ? null : new SpectrumNetwork.Combined(color,emitted);
    }

    boolean configure(int id) {
        switch (id) {
            case 0,1,2,3,4 -> color = id;
            case WaveCenterMenu.OFF -> color = -1;
            case WaveCenterMenu.MAX -> limit = AUTO;
            case WaveCenterMenu.MINUS,WaveCenterMenu.PLUS,WaveCenterMenu.MINUS_TEN,WaveCenterMenu.PLUS_TEN -> {
                int delta = switch (id) {
                    case WaveCenterMenu.MINUS -> -1;
                    case WaveCenterMenu.PLUS -> 1;
                    case WaveCenterMenu.MINUS_TEN -> -10;
                    default -> 10;
                };
                limit = Math.clamp((long)Math.min(total,limit) + delta,0,total);
            }
            default -> {
                int percent = id-WaveCenterMenu.SLIDER;
                if (percent<0 || percent>100) return false;
                limit = (int)(((long)total*percent+50)/100);
            }
        }
        setChanged();
        return true;
    }

    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries) {
        super.saveAdditional(tag,registries);
        tag.putInt("WaveColor",color);
        tag.putInt("WaveLimit",limit);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries) {
        super.loadAdditional(tag,registries);
        int selected = tag.getInt("WaveColor");
        color = tag.contains("WaveColor",CompoundTag.TAG_INT) && selected>=0 && selected<PrismSpectrum.WHITE ? selected : -1;
        limit = tag.contains("WaveLimit",CompoundTag.TAG_INT) ? Math.max(0,tag.getInt("WaveLimit")) : AUTO;
        reset();
    }
}
