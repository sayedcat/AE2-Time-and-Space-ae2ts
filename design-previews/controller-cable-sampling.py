from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/controller/DeviceTickSamples.java');s=p.read_text().replace(' public static int remaining(',''' public static boolean sampled(appeng.api.networking.IGrid grid){return MANUAL.containsKey(grid);}
 public static void cableWork(appeng.api.networking.IGrid grid,long nanos){
  var cables=new ArrayList<IGridNode>();for(var n:grid.getNodes())if(n.getOwner() instanceof appeng.parts.networking.CablePart&&enabled(n))cables.add(n);
  if(cables.isEmpty())return;long share=nanos/cables.size(),extra=nanos%cables.size();for(var n:cables)record(n,share+(extra-->0?1:0));
 }
 public static int remaining(''');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/ControllerCableCostMixin.java');p.write_text('''package org.ae2ts.ae2ts.mixin;
@org.spongepowered.asm.mixin.Mixin(appeng.me.service.PathingService.class)
public abstract class ControllerCableCostMixin {
 @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private appeng.me.Grid grid;
 @com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod(method="onServerEndTick")
 private void sample(com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original){
  if(!org.ae2ts.ae2ts.controller.DeviceTickSamples.sampled(grid)){original.call();return;}
  long start=System.nanoTime();try{original.call();}finally{org.ae2ts.ae2ts.controller.DeviceTickSamples.cableWork(grid,System.nanoTime()-start);}
 }
}
''')
p=Path('src/main/resources/ae2ts.mixins.json');s=p.read_text().replace('"mixins": [','"mixins": [\n    "ControllerCableCostMixin",');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesMenu.java');s=p.read_text().replace('@GuiSync(3) public int sampleSeconds;','@GuiSync(3) public int sampleSeconds;@GuiSync(4) public boolean sampled;');s=s.replace('sampleSeconds=DeviceTickSamples.remaining(grid,now);','sampleSeconds=DeviceTickSamples.remaining(grid,now);sampled=DeviceTickSamples.sampled(grid);');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/controller/ControllerDevicesScreen.java');s=p.read_text(encoding='utf-8').replace('r.nanos()<0?"未采样"','r.nanos()<0?(menu.sampled?"设备未工作":"未采样")').replace('menu.sample();return true;','menu.sample();clickSound();return true;').replace('else return super.mouseClicked(mx,my,b);return true;','else return super.mouseClicked(mx,my,b);clickSound();return true;').replace('AE调度耗时 / 50ms刻预算；手动采样保留30s均值','AE调度 / 50ms预算；线缆为网络寻路分摊估算');i=s.index(' @Override public void render(');s=s[:i]+''' private void clickSound(){net.minecraft.client.Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1f));}
'''+s[i:];p.write_text(s,encoding='utf-8')
