package org.ae2ts.ae2ts.lens;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.ae2ts.ae2ts.block.SpatialAccess;

public final class WaveCenterMenu extends AbstractContainerMenu {
    public static final int OFF=5, MAX=6, MINUS=7, PLUS=8, MINUS_TEN=9, PLUS_TEN=10, FACE=11, SLIDER=20;
    private static final int FACES = 5 + 3*WaveCenterEntity.BANDS;
    private static final int COUNT = 2 * (FACES + 1 + 6*2);
    private final WaveCenterEntity host;
    private final ContainerData data;

    public WaveCenterMenu(int id,WaveCenterEntity host) {
        super(LensRegistration.WAVE_MENU.get(),id);
        this.host = host;
        data = host == null ? new SimpleContainerData(COUNT) : new ContainerData() {
            @Override public int get(int slot) {
                int index=slot/2;
                int value = switch (index) {
                    case 0 -> host.formed() ? (host.loop() ? 2 : 1) : (host.loop() ? 3 : 0);
                    case 1 -> host.color()+1;
                    case 2 -> host.limit();
                    case 3 -> host.total();
                    case 4 -> host.emitted();
                    case FACES -> host.inputFace()==null ? 0 : host.inputFace().get3DDataValue()+1;
                    default -> index>FACES ? ((index-FACES)%2==1
                            ? host.incidentBand((index-FACES-1)/2)+1 : host.incidentStrength((index-FACES-1)/2))
                            : host.strength((index-5)/WaveCenterEntity.BANDS,(index-5)%WaveCenterEntity.BANDS);
                };
                return (value >>> (16*(slot%2))) & 0xffff;
            }
            @Override public void set(int slot,int value) {}
            @Override public int getCount() { return COUNT; }
        };
        addDataSlots(data);
    }

    private int value(int i) { return (data.get(2*i)&0xffff) | (data.get(2*i+1)<<16); }
    public int status() { return value(0); }
    public boolean single() { return status()==0 || status()==3; }
    public Direction inputFace() { return value(FACES)==0 ? null : Direction.from3DDataValue(value(FACES)-1); }
    public int incidentBand(Direction face) { return value(FACES+1+2*face.get3DDataValue())-1; }
    public int incidentStrength(Direction face) { return value(FACES+2+2*face.get3DDataValue()); }
    public int color() { return value(1)-1; }
    public int limit() { return value(2); }
    public int total() { return value(3); }
    public int emitted() { return value(4); }
    public int strength(int channel,int band) { return value(5+channel*WaveCenterEntity.BANDS+band); }

    @Override public boolean clickMenuButton(Player player,int id) {
        if (!(player instanceof ServerPlayer) || !stillValid(player)) return false;
        SpectrumNetwork.refresh(player.level());
        if (!host.configure(id)) return false;
        broadcastChanges();
        return true;
    }
    @Override public boolean stillValid(Player player) {
        return host != null && !host.isRemoved() && player.level()==host.getLevel()
                && player.distanceToSqr(host.getBlockPos().getCenter())<=64
                && player.level().hasChunkAt(host.getBlockPos())
                && player.level().getBlockEntity(host.getBlockPos())==host
                && SpatialAccess.mayEdit(player,host.getBlockPos());
    }
    @Override public ItemStack quickMoveStack(Player player,int index) { return ItemStack.EMPTY; }
}
