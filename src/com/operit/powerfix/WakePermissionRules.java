package com.operit.powerfix;

/** Only interpret recognized HyperOS app-op replies. Other formats remain unknown. */
final class WakePermissionRules {
    static String command(String pkg) {
        if (!AssistantRoute.validPackage(pkg)) throw new IllegalArgumentException("No assistant");
        return "cmd appops get --user 0 " + pkg + " 10020; echo POWERFIX_POPUP; "
                + "cmd appops get --user 0 " + pkg + " 10021";
    }
    static Boolean value(String raw, int op) {
        if (raw==null || (op!=10020 && op!=10021)) return null;
        String[] groups=raw.split("(?m)^POWERFIX_POPUP\\r?$",-1);
        if(groups.length!=2) return null;
        String prefix="MIUIOP("+op+"): ";
        for(String line:groups[op==10021?1:0].split("\\r?\\n")) {
            line=line.trim();
            if(!line.startsWith(prefix)) continue;
            String mode=line.substring(prefix.length()).split(";",2)[0].trim();
            if("allow".equals(mode)) return true;
            if("ignore".equals(mode) || "deny".equals(mode) || "errored".equals(mode)) return false;
        }
        return null;
    }
    static Boolean xiaoOff(String mode) {
        if(XiaomiDevice.relayShortcutReady(mode)) return true;
        if("launch_voice_assistant".equals(mode)) return false;
        return null;
    }
    private WakePermissionRules() {}
}
