package com.tnc.tnc.tribe;

/** Flood fill four-connected surface cells. Count adjacent stems as a single trunk. */
final class ForestSurvey {
    static final int SIDE=128, SIZE=SIDE*SIDE, CENTER=64*SIDE+64;
    static boolean enough(boolean[] forest,boolean[] roots) {
        if(!forest[CENTER])return false;
        int[] queue=new int[SIZE];
        boolean[] connected=new boolean[SIZE];
        int area=fill(CENTER,forest,null,connected,queue);
        if(area<10000)return false;
        int trees=0;
        boolean[] counted=new boolean[SIZE];
        for(int i=0;i<SIZE;i++)if(connected[i]&&roots[i]&&!counted[i]){
            fill(i,roots,connected,counted,queue);
            if(++trees>=160)return true;
        }
        return false;
    }
    private static final int[] DIR={-1,1,-SIDE,SIDE};
    private static int fill(int seed,boolean[] land,boolean[] allowed,boolean[] seen,int[] queue) {
        int n=1;queue[0]=seed;seen[seed]=true;
        for(int i=0;i<n;i++){
            int p=queue[i];
            for(int d:DIR){
                int q=p+d;
                if(q<0||q>=SIZE||d==-1&&p%SIDE==0||d==1&&p%SIDE==SIDE-1)continue;
                if(!seen[q]&&land[q]&&(allowed==null||allowed[q])){
                    queue[n++]=q;seen[q]=true;
                }
            }
        }
        return n;
    }
}
