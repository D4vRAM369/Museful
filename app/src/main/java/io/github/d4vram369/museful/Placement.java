package io.github.d4vram369.museful;
/** Pure geometry so unknown or overlapping targets can be rejected without a device. */
final class Placement {
    static boolean valid(int[] a,int[] b,int[] chat,int width,int height,float density){
        if(!inside(a,width,height,density)||!inside(b,width,height,density)||!inside(chat,width,height,density))return false;
        return !overlap(a,b)&&!overlap(a,chat)&&!overlap(b,chat)&&a[1]<b[1]&&b[3]<=chat[1];
    }
    private static boolean inside(int[] r,int width,int height,float d){
        return r!=null&&r.length==4&&r[0]>=0&&r[1]>=0&&r[2]<=width&&r[3]<=height
            &&r[2]-r[0]>=24*d&&r[3]-r[1]>=24*d&&r[2]-r[0]<=80*d&&r[3]-r[1]<=80*d;
    }
    private static boolean overlap(int[] a,int[] b){return a[0]<b[2]&&b[0]<a[2]&&a[1]<b[3]&&b[1]<a[3];}
}
