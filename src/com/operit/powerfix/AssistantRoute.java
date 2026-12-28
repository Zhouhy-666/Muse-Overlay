package com.operit.powerfix;

/** No package chosen here is ever written into the Android assistant role. */
final class AssistantRoute {
    static boolean validPackage(String pkg) {
        return pkg != null && pkg.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+");
    }

    static boolean xiaoAi(String pkg) {
        return "com.miui.voiceassist".equals(pkg) || "com.xiaomi.voiceassistant".equals(pkg);
    }

    static boolean canRedirect(String pkg) {
        return validPackage(pkg) && !xiaoAi(pkg);
    }

    // An ACTION_ASSIST activity is a valid default, never a VoiceInteractionService.
    static boolean ready(boolean service, boolean activity, boolean sameService, boolean emptyService) {
        return service ? sameService : activity && emptyService;
    }

    static boolean shouldRepair(String selected, String rechecked, boolean enabledService) {
        return enabledService && selected != null && selected.equals(rechecked);
    }

    private AssistantRoute() {}
}
