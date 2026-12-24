from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/crafting/amount/TimePlanning.java');s=p.read_text();needle='    public static boolean bypass()';i=s.index(needle);s=s[:i]+'''    /** Both recursive arrays and installed, online brain-interface CPUs opt into time planning. */
    public static boolean available(IGrid grid){
        if(grid==null)return false;
        if(org.ae2ts.ae2ts.block.TimeArrayCraftingCpu.presentOn(grid))return true;
        for(var cpu:grid.getCraftingService().getCpus())
            if(cpu instanceof org.ae2ts.ae2ts.BrainCpuBridge bridge&&bridge.ae2ts$getHost()!=null
                    &&bridge.ae2ts$getHost().node()!=null&&bridge.ae2ts$getHost().node().isActive())return true;
        return false;
    }
'''+s[i:];p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/TimeArrayCraftingServiceMixin.java');s=p.read_text().replace('!TimeArrayCraftingCpu.presentOn(grid)','!org.ae2ts.ae2ts.crafting.amount.TimePlanning.available(grid)');p.write_text(s)
p=Path('src/main/java/org/ae2ts/ae2ts/mixin/ExactOrderConfirmationMixin.java');s=p.read_text(encoding='utf-8').replace('org.ae2ts.ae2ts.block.TimeArrayCraftingCpu.presentOn(node.getGrid())','TimePlanning.available(node.getGrid())');p.write_text(s,encoding='utf-8')
