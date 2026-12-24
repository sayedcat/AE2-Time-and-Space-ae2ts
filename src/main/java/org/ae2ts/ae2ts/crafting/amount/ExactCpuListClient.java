package org.ae2ts.ae2ts.crafting.amount;

public final class ExactCpuListClient {
    private ExactCpuListClient(){}
    private static Object menu;
    private static java.util.Map<Integer,ExactCpuListNetwork.Entry> entries=java.util.Map.of();
    public static void receive(ExactCpuListNetwork.Update update){
        var player=net.minecraft.client.Minecraft.getInstance().player;
        if(player!=null&&player.containerMenu.containerId==update.container()) {menu=player.containerMenu;entries=update.entries();}
    }
    public static ExactCpuListNetwork.Entry get(Object current,int serial){return menu==current?entries.get(serial):null;}
}
