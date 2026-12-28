package com.operit.powerfix;

/** Closed diagnostic states only, never expose dumpsys details or accept command input. */
final class GoogleLinkPolicy {
    static final String PKG="com.google.android.googlequicksearchbox";
    static final String COMPONENT=PKG+"/com.google.android.voiceinteraction.GsaVoiceInteractionService";
    static final long COOLDOWN_MS=120_000;
    enum State { HEALTHY, DEAD, WAITING, NOT_GOOGLE, UNKNOWN, RESTART_REQUESTED }
    static State parse(String raw){
        if(raw==null)return State.UNKNOWN;
        try{return State.valueOf(raw.trim());}catch(IllegalArgumentException bad){return State.UNKNOWN;}
    }
    static boolean automatic(boolean opted,boolean eligible,boolean busy,long now,long last){
        return opted&&eligible&&!busy&&(last<0||now>=last&&now-last>=COOLDOWN_MS);
    }
    // Use exact top-level fields; never treat nested session mService as the interactor.
    // Absent/ambiguous fields and unrecognized binder descriptions stay UNKNOWN.
    static String probe(){
        return "probe() { "
            +"[ \"$(am get-current-user 2>/dev/null)\" = 0 ] || { echo NOT_GOOGLE; return; }; "
            +"[ \"$(settings --user 0 get secure assistant 2>/dev/null)\" = '"+COMPONENT+"' ] && "
            +"[ \"$(settings --user 0 get secure voice_interaction_service 2>/dev/null)\" = '"+COMPONENT+"' ] || { echo NOT_GOOGLE; return; }; "
            +"v=$(dumpsys voiceinteraction 2>/dev/null | awk '"
            +"$0 == \"  mComponent="+COMPONENT+"\" { c++ } "
            +"/^  mComponent=/ { n++ } "
            +"/^  mBound=/ { b++; if($0 == \"  mBound=true mService=null\") d++; "
            +"else if($0 ~ /^  mBound=true mService=android[.]service[.]voice[.]IVoiceInteractionService[$]Stub[$]Proxy@[^[:space:]]+$/) h++ } "
            +"END { if(c==1 && n==1 && b==1 && d==1) print \"NULL\"; else if(c==1 && n==1 && b==1 && h==1) print \"HEALTHY\"; else print \"UNKNOWN\" }'); "
            +"if [ \"$v\" = NULL ]; then "
            +"if dumpsys activity services '"+PKG+"' 2>/dev/null | awk '"
            +"/ConnectionRecord[{]/ && / u0 / && / DEAD / && index($0,\" "+COMPONENT+":\") { found=1 } END { exit !found }'; "
            +"then echo DEAD; else echo WAITING; fi; else echo \"$v\"; fi; }; ";
    }
    static String checkCommand(){return probe()+"probe";}
    // Fixed package/intent, preflight launch before stopping anything, and recheck actual
    // interactor immediately before the single explicit owner-requested stop.
    static String recoverCommand(){
        return probe()
            +"p=$(cmd package resolve-activity --brief --user 0 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p '"+PKG+"' 2>/dev/null | tail -n 1); "
            +"case \"$p\" in '"+PKG+"/'*) ;; *) echo UNKNOWN; exit 0 ;; esac; "
            +"s=$(probe); if [ \"$s\" != DEAD ]; then echo \"$s\"; exit 0; fi; "
            +"am force-stop --user 0 '"+PKG+"' >/dev/null 2>&1 && "
            +"am start --user 0 -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -p '"+PKG+"' >/dev/null 2>&1 && "
            +"echo RESTART_REQUESTED || echo UNKNOWN";
    }
    private GoogleLinkPolicy(){}
}
