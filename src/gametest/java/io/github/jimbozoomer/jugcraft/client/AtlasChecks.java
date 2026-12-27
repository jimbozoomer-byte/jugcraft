package io.github.jimbozoomer.jugcraft.client;

import java.util.ArrayList;
import java.util.HashSet;

/** Checks the actual server and resource-pack graph assembled in a fresh client world. */
public final class AtlasChecks {
    public static void verify(GuideAtlas atlas) {
        int nodes=0, edges=0;
        var groups=new HashSet<String>();
        var faults=new ArrayList<String>();
        for(var tree:atlas.catalog()) {
            tree.layout();
            groups.add(tree.group);
            nodes+=tree.nodes.size();
            var previous=new ArrayList<GuideAtlas.Node>();
            for(var n:tree.nodes.values()) {
                String key=tree.id+" / "+n.id;
                if(n.name.isBlank() || n.icon.isEmpty()) faults.add("Missing label or item "+key);
                for(var other:previous) {
                    double distance=Math.hypot(n.x-other.x,n.y-other.y);
                    if(distance<n.radius()+other.radius()) faults.add("Overlapping nodes "+key+" and "+other.id+" ("+distance+")");
                }
                previous.add(n);
                for(String parent:n.links) if(!tree.nodes.containsKey(parent) || parent.equals(n.id))
                    faults.add("Invalid link "+key+" -> "+parent);
                edges+=n.parents.size();
            }
            System.out.println("GUIDE "+tree.group+" / "+tree.id+" "+tree.nodes.size());
        }
        System.out.println("GUIDE total "+groups.size()+" groups, "+atlas.catalog().size()+" trees, "+nodes+" nodes, "+edges+" links");
        if(!faults.isEmpty()) throw new AssertionError(faults.toString());
    }
}
