package com.operit.powerfix;

import android.app.KeyguardManager;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;

/** Optional event-triggered read-only check. No timers, input capture, automatic repair, or persisted diagnostic data. */
final class GoogleLinkCheck {
    static final String OPT_IN="google_link_check_on_unlock";
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static long last=-1;
    private static long checkedAt=-1;
    private static GoogleLinkPolicy.State state=GoogleLinkPolicy.State.UNKNOWN;
    private static WirelessAdbSetup active;
    private static boolean auto;
    static boolean opted(Context c){return Maintenance.preferences(c).getBoolean(OPT_IN,false);}
    static void enable(Context c,boolean enabled){
        Maintenance.preferences(c).edit().putBoolean(OPT_IN,enabled).apply();
        if(!enabled)cancelAuto();
    }
    static boolean selected(Context c){
        try{return PowerFixSettings.googleIsSelected(c)&&PowerFixSettings.serviceMatchesAssistant(c);}
        catch(RuntimeException unavailable){return false;}
    }
    static boolean eligible(Context c){
        try{return Build.VERSION.SDK_INT>=30 && PowerFixSettings.canChooseDefault(c)
            && selected(c)
            && AdbIdentity.saved(c)&&!PairingPanel.wirelessOff(c)
            && c.getSystemService(PowerManager.class).isInteractive()
            && !c.getSystemService(KeyguardManager.class).isKeyguardLocked();}
        catch(RuntimeException unavailable){return false;}
    }
    static boolean busy(){return active!=null;}
    static GoogleLinkPolicy.State latest(){
        long now=SystemClock.elapsedRealtime();
        return checkedAt<0||now<checkedAt||now-checkedAt>GoogleLinkPolicy.COOLDOWN_MS?GoogleLinkPolicy.State.UNKNOWN:state;
    }
    static void onUnlock(Context c){
        if(GoogleLinkPolicy.automatic(opted(c),eligible(c),busy()||PairingSetup.get(c).running()||RelayRestore.busy(),SystemClock.elapsedRealtime(),last))
            start(c,false,true,null);
    }
    static void cancelAuto(){if(auto&&active!=null){active.cancel();active=null;auto=false;}}
    static void cancelManualCheck(){if(!auto&&active!=null){active.cancel();active=null;}}
    static boolean start(Context c,boolean recover,boolean automatic,Runnable finished){
        if(busy()||PairingSetup.get(c).running()||RelayRestore.busy()||!eligible(c))return false;
        if(recover&&automatic)return false;
        Context app=c.getApplicationContext();
        WirelessAdbSetup reader=new WirelessAdbSetup(false,true);
        active=reader;auto=automatic;last=SystemClock.elapsedRealtime();
        // A new or cancelled observation may not present a stale DEAD/healthy result.
        state=GoogleLinkPolicy.State.UNKNOWN;checkedAt=-1;
        new Thread(()->{
            GoogleLinkPolicy.State checked=GoogleLinkPolicy.State.UNKNOWN;
            try{checked=reader.googleLink(app,recover);}catch(Exception ignored){}
            final GoogleLinkPolicy.State result=checked;
            MAIN.post(()->{
                if(active!=reader)return;
                active=null;auto=false;
                state=result;checkedAt=SystemClock.elapsedRealtime();
                if(finished!=null)finished.run();
            });
        },"PowerFixGoogleLink").start();return true;
    }
    private GoogleLinkCheck(){}
}
