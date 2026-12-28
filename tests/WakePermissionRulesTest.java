package com.operit.powerfix;

public final class WakePermissionRulesTest {
    public static void main(String[] args) {
        if (!WakePermissionRules.command("com.example.assistant").equals("cmd appops get --user 0 com.example.assistant 10020; echo POWERFIX_POPUP; cmd appops get --user 0 com.example.assistant 10021"))
            throw new AssertionError("assistant-only read-only check");
        String output="MIUIOP(10020): allow; rejectTime=1s ago\r\nPOWERFIX_POPUP\r\nMIUIOP(10021): ignore";
        if(!Boolean.TRUE.equals(WakePermissionRules.value(output,10020))
                || !Boolean.FALSE.equals(WakePermissionRules.value(output,10021))
                || WakePermissionRules.value(output,10022)!=null
                || WakePermissionRules.value("MIUIOP(10021): allow",10021)!=null
                || WakePermissionRules.value("POWERFIX_POPUP\nMIUIOP(10021): default",10021)!=null
                || WakePermissionRules.value("POWERFIX_POPUP\nPOWERFIX_POPUP\nMIUIOP(10021): allow",10021)!=null
                || WakePermissionRules.value("MIUIOP(10021): allow\nPOWERFIX_POPUP",10021)!=null
                || WakePermissionRules.value(null,10020)!=null
                || WakePermissionRules.xiaoOff("custom")!=null
                || WakePermissionRules.xiaoOff(null)!=null
                || !Boolean.FALSE.equals(WakePermissionRules.xiaoOff("launch_voice_assistant"))
                || !Boolean.TRUE.equals(WakePermissionRules.xiaoOff("launch_google_search"))
                || !Boolean.TRUE.equals(WakePermissionRules.xiaoOff("none"))) throw new AssertionError();
        System.out.println("Wake permission routing and unknown-state checks passed");
    }
}
