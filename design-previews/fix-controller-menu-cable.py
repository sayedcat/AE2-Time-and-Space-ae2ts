from pathlib import Path
p=Path('src/main/java/org/ae2ts/ae2ts/terminal/TerminalFlowLocation.java');s=p.read_text();s=s.replace('''        return item!=Items.AIR&&(icon.isEmpty()||BuiltInRegistries.ITEM.getKey(item).toString().equals(icon));''','''        if(side==null&&!icon.isEmpty()&&!BuiltInRegistries.ITEM.getKey(item).toString().equals(icon)){
            var host=PartHelper.getPartHost(level,pos);var cable=host==null?null:host.getPart(null);
            if(cable!=null)item=cable.getPartItem().asItem();
        }
        return item!=Items.AIR&&(icon.isEmpty()||BuiltInRegistries.ITEM.getKey(item).toString().equals(icon));''');p.write_text(s)
p=Path('build/spacetime-controller-test.gradle');s=p.read_text().replace("'**/SpacetimeControllerGameTests.java'","'**/SpacetimeControllerGameTests.java','**/GameTestPlayers.java'");p.write_text(s)
p=Path('src/test/java/org/ae2ts/ae2ts/SpacetimeControllerGameTests.java');s=p.read_text();i=s.rfind('}');s=s[:i]+'''
 @GameTest(template="empty",timeoutTicks=110)
 public static void deviceMenuIncludesCableCentreAndAttachedParts(GameTestHelper h){
  h.setBlock(1,1,1,Ae2ts.SPACETIME_CONTROLLER.get());h.setBlock(1,2,1,AEBlocks.CREATIVE_ENERGY_CELL.block());
  var pos=h.absolutePos(new BlockPos(2,1,1));
  PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
  PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,AEParts.TERMINAL.get());
  h.setBlock(3,1,1,AEBlocks.DRIVE.block());
  h.runAtTickTime(50,()->{
   var player=GameTestPlayers.create(h);player.setPos(h.absolutePos(new BlockPos(1,1,1)).getCenter());
   var be=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,1));
   var menu=new org.ae2ts.ae2ts.controller.ControllerDevicesMenu(1,player.getInventory(),be);player.containerMenu=menu;menu.broadcastChanges();
   var rows=menu.entries();h.assertTrue(rows.size()>=5,"Real menu lists controller, power, cable, attached terminal and drive: "+rows);
   var cable=rows.stream().filter(r->r.icon().contains("glass_cable")).findFirst().orElseThrow();
   h.assertTrue(cable.side()==-1,"Centre cable has no attachment side");
   h.assertTrue(new org.ae2ts.ae2ts.terminal.TerminalFlowLocation(h.getLevel().dimension().location(),pos,null).matches(h.getLevel(),cable.icon()),"Centre cable locator validates real part item");
   h.assertTrue(rows.stream().anyMatch(r->r.side()==Direction.NORTH.get3DDataValue()),"Attached terminal retains its actual face");
   player.closeContainer();player.getServer().getPlayerList().remove(player);h.succeed();
  });
 }
'''+s[i:];p.write_text(s)
