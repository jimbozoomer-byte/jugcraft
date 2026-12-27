package io.github.jimbozoomer.jugcraft.client;

import io.github.jimbozoomer.jugcraft.client.GuideAtlas.Node;
import java.util.*;

/** Give each branch a lane, reserving space for all descendants before placing a junction.
 * Secondary inbound links remain visible but never place a shared milestone twice. */
final class AtlasLayout {
    private final Set<Node> seen = new HashSet<>();
    private int lane;

    static void arrange(List<Node> nodes) {
        AtlasLayout layout=new AtlasLayout();
        List<Node> roots=nodes.stream().filter(n->n.parents.isEmpty()).toList();
        if(roots.size()==1 && roots.getFirst().children.size()==nodes.size()-1) {
            // One topic with a fan of independent lessons.
            Node hub=roots.getFirst();
            hub.position(0,0);
            int count=hub.children.size();
            int r=Math.max(63,(int)Math.ceil(48*count/(2*Math.PI)));
            for(int i=0;i<count;i++) {
                double a=-Math.PI/2 + 2*Math.PI*i/count;
                hub.children.get(i).position((int)Math.round(r*Math.cos(a)),(int)Math.round(r*Math.sin(a)));
            }
            return;
        }
        if(roots.size()==1 && nodes.size()>6 && nodes.stream().allMatch(n->n.children.size()<=1)) {
            int cols=Math.max(4,(int)Math.ceil(Math.sqrt(nodes.size()*1.35)));
            Node n=roots.getFirst();
            for(int i=0;n!=null && layout.seen.add(n);i++) {
                int row=i/cols, col=(row%2==0) ? i%cols : cols-1-i%cols;
                n.position(col*54,row*54);
                n=n.children.isEmpty()? null : n.children.getFirst();
            }
            if(layout.seen.size()==nodes.size()) return;
            layout.lane=nodes.size()/cols+2;
        }
        for(Node n:roots) layout.branch(n,0);
        for(Node n:nodes) if(!layout.seen.contains(n)) layout.branch(n,0);
    }

    private void branch(Node n,int depth) {
        if(!seen.add(n)) return;
        int first=lane;
        for(Node child:n.children)
            if(child.parents.getFirst()==n) branch(child,depth+1);
        if(first==lane) lane++;
        n.position(depth*57,(first+lane-1)*24);
    }
}
