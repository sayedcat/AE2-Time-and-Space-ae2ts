from pathlib import Path
import json
from PIL import Image
r=Path('src/main/resources');d=r/'assets/ae2ts/textures/block/spacetime_controller_connected'
for p in list(d.glob('*.png')):
 im=Image.open(p);im.crop((0,0,16,16)).save(d/(p.stem+'_offline.png'))
p=r/'assets/ae2ts/models/block/spacetime_controller.json';m=json.loads(p.read_text());off=json.loads(p.read_text());off['textures']={k:v+'_offline' for k,v in m['textures'].items()};(p.parent/'spacetime_controller_offline.json').write_text(json.dumps(off,indent=2))
p=r/'assets/ae2ts/blockstates/spacetime_controller.json';p.write_text(json.dumps({'multipart':[{'when':{'state':'online'},'apply':{'model':'ae2ts:block/spacetime_controller'}},{'when':{'state':['offline','conflicted']},'apply':{'model':'ae2ts:block/spacetime_controller_offline'}}]},indent=2).replace('[\n          "offline",\n          "conflicted"\n        ]','"offline|conflicted"'))
# Set explicit OR condition in vanilla blockstate format.
p.write_text(json.dumps({'multipart':[{'when':{'state':'online'},'apply':{'model':'ae2ts:block/spacetime_controller'}},{'when':{'OR':[{'state':'offline'},{'state':'conflicted'}]},'apply':{'model':'ae2ts:block/spacetime_controller_offline'}}]},indent=2))
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/ExactStatusMenuMixin.java');s=p.read_text();s=s.replace('    // A full update after', '''    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="broadcastChanges",at=@At(value="INVOKE",target="Lappeng/menu/me/crafting/CraftingCPUMenu;sendPacketToClient(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"),require=0)
    private void ae2ts$singleStatus(CraftingCPUMenu menu,net.minecraft.network.protocol.common.custom.CustomPacketPayload packet,Operation<Void> original){
        var cpu=((SelectedCraftingCpu)this).ae2ts$getSelectedCraftingCpu();
        var job=cpu==null?null:ExactCpuJob.get(cpu);
        if(packet instanceof CraftingStatusPacket&&job!=null&&!job.recovering)return;
        original.call(menu,packet);
    }
    // A full update after''');p.write_text(s)
