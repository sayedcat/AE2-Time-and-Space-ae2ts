package org.ae2ts.ae2ts.lens;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

public final class WaveCenterEntity extends PrismBlockEntity {
    static final int BANDS = PrismSpectrum.WHITE + 1;
    static final int AUTO = Integer.MAX_VALUE;
    private final int[] spectrum = new int[3 * BANDS];
    private final PrismSpectrum.Hit[] incident = new PrismSpectrum.Hit[6];
    private Direction inputFace;
    private int color = -1, limit = AUTO;
    private int total, emitted;
    private boolean formed, loop;

    public WaveCenterEntity(BlockPos pos,BlockState state) {
        super(LensRegistration.WAVE_ENTITY.get(),pos,state);
    }

    public boolean formed() { return formed; }
    public boolean loop() { return loop; }
    public int color() { return color; }
    public int limit() { return limit; }
    public int total() { return total; }
    public int emitted() { return emitted; }
    public int strength(int channel,int band) { return spectrum[channel*BANDS+band]; }

    public Direction inputFace() { return inputFace; }
    public int incidentBand(int face) { return incident[face]==null ? -1 : incident[face].color(); }
    public int incidentStrength(int face) { return incident[face]==null ? 0 : incident[face].strength(); }

    void reset() {
        Arrays.fill(incident,null);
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

    // Only the selected side is an optical dependency. Other sides may arrive later
    // in the same pass and are recorded for the menu once all sources have run.
    void recordInputs(List<PrismSpectrum.Hit> hits) {
        for (var hit : hits) {
            int i = hit.face().get3DDataValue();
            var previous = incident[i];
            if (previous==null || hit.strength()>previous.strength()
                    || (hit.strength()==previous.strength() && hit.color()<previous.color())) {
                incident[i] = hit;
            }
        }
    }

    SpectrumNetwork.Combined convert(List<PrismSpectrum.Hit> hits,boolean cyclic) {
        recordInputs(hits);
        loop = cyclic;
        total = inputFace==null ? 0 : incidentStrength(inputFace.get3DDataValue());
        emitted = cyclic || color<0 ? 0 : total/2;
        return emitted==0 ? null : new SpectrumNetwork.Combined(color,emitted);
    }

    private Direction onlyInput() {
        Direction found = null;
        for (var hit : incident) {
            if (hit==null) continue;
            if (found!=null) return null;
            found = hit.face();
        }
        return found;
    }

    boolean configure(int id) {
        if (!formed && id>=WaveCenterMenu.FACE && id<WaveCenterMenu.FACE+6) {
            var face = Direction.from3DDataValue(id-WaveCenterMenu.FACE);
            inputFace = face==inputFace ? null : face;
        } else if (!formed && id>WaveCenterMenu.OFF) {
            return false;
        } else switch (id) {
            case 0,1,2,3,4 -> {
                color = id;
                if (!formed && inputFace==null) inputFace = onlyInput();
            }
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
        SpectrumNetwork.dirty(level);
        setChanged();
        return true;
    }

    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries) {
        super.saveAdditional(tag,registries);
        if (inputFace!=null) tag.putInt("WaveInputFace",inputFace.get3DDataValue());
        tag.putInt("WaveColor",color);
        tag.putInt("WaveLimit",limit);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries) {
        super.loadAdditional(tag,registries);
        int face = tag.getInt("WaveInputFace");
        inputFace = tag.contains("WaveInputFace",CompoundTag.TAG_INT) && face>=0 && face<6
                ? Direction.from3DDataValue(face) : null;
        int selected = tag.getInt("WaveColor");
        color = tag.contains("WaveColor",CompoundTag.TAG_INT) && selected>=0 && selected<PrismSpectrum.WHITE ? selected : -1;
        limit = tag.contains("WaveLimit",CompoundTag.TAG_INT) ? Math.max(0,tag.getInt("WaveLimit")) : AUTO;
        reset();
        SpectrumNetwork.dirty(level);
    }
}
