package cn.blockforge.generated.gocdeploygocdeploygocd;

/** Strike age in ticks. The visual prelude does not move the server's work or isolation deadlines. */
public final class SeaTimeline {
    public static final int FREEZE=174,ISOLATE=206,WORK=216;
    public static final int DURATION=92,RETIRE=160;
    public static boolean sync(int age){return age==FREEZE||age==ISOLATE;}
    public static int initialAge(int age){
        // A late joiner has no trustworthy pre-strike frame.
        return age>=ISOLATE?DURATION:Math.max(0,age-FREEZE);
    }
    // Hold the blackout until the camera and local render queues settle.
    public static final int DARK=100, CONTROL=140, END=190;
    public static int advance(int exit, boolean settled){
        if(exit==DARK && !settled)return DARK;
        return Math.min(END,exit+1);
    }
    private SeaTimeline(){}
}
