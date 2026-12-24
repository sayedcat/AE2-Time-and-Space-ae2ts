from pathlib import Path
p=Path('src/test/java/org/ae2ts/ae2ts/SpacetimeControllerGameTests.java');s=p.read_text();needle='   var rows=menu.entries();h.assertTrue(rows.size()>=5,';s=s.replace(needle,'''   menu.sample();h.assertTrue(menu.sampleSeconds==30,"Manual sample starts a 600 tick session");
   h.assertTrue(org.ae2ts.ae2ts.controller.DeviceTickSamples.remaining(be.getMainNode().getGrid(),h.getLevel().getGameTime()+600)==0,"Manual sampling expires after 600 ticks");
   var rows=menu.entries();h.assertTrue(rows.size()>=5,''');needle='    h.assertTrue(!a.fallback(),"Adjacent legal controllers remain controllers");';s=s.replace(needle,needle+'''
    var identities=org.ae2ts.ae2ts.controller.DeviceStructureGroups.identities(a.getMainNode().getGrid().getNodes());
    var adjacent=(SpacetimeControllerEntity)h.getBlockEntity(new BlockPos(1,1,2));
    h.assertTrue(identities.get(a.getGridNode())==identities.get(adjacent.getGridNode()),"Connected controllers form one displayed device");
''');p.write_text(s)
