package com.operit.powerfix;

public final class AssistantRouteTest {
    static int checks;
    static void check(boolean ok) {
        if (!ok) throw new AssertionError("route " + checks);
        checks++;
    }
    public static void main(String[] args) {
        String agent="org.example.agent";
        String service=agent+"/.Voice";
        check(AssistantRoute.canRedirect(agent));
        check(AssistantRoute.canRedirect(CircleRoute.GOOGLE));
        check(!AssistantRoute.canRedirect("com.miui.voiceassist"));
        check(!AssistantRoute.canRedirect("com.xiaomi.voiceassistant"));
        check(AssistantRoute.ready(true,false,true,false));
        check(AssistantRoute.ready(false,true,false,true));
        check(!AssistantRoute.ready(false,true,false,false));
        check(!AssistantRoute.ready(true,false,false,true));
        check(!AssistantRoute.ready(false,false,true,false));
        check(AssistantRoute.shouldRepair(service,service,true));
        check(!AssistantRoute.shouldRepair(service,CircleRoute.GOOGLE_VIS,true));
        check(!AssistantRoute.shouldRepair(service,service,false));
        check(!AssistantRoute.shouldRepair(null,null,true));
        for (String bad:new String[]{null,"","null","--user","org.example;id","org.a\nx","a.b/c","a..b"}) {
            try { WakePermissionRules.command(bad); throw new AssertionError(bad); }
            catch(IllegalArgumentException ok) { checks++; }
        }
        String cmd=WakePermissionRules.command(agent);
        check(cmd.contains(agent+" 10020") && cmd.contains(agent+" 10021") && !cmd.contains(CircleRoute.GOOGLE));
        CircleRoute standAlone=new CircleRoute(35,CircleRoute.GOOGLE,"entry","enabled","legacy");
        check(standAlone.permits(service,service));
        check(standAlone.permits("null","null"));
        for (CircleRoute legacy:new CircleRoute[]{
                new CircleRoute(34,CircleRoute.GOOGLE,"entry","enabled","legacy"),
                new CircleRoute(37,agent,"entry","enabled","legacy"),
                new CircleRoute(37,CircleRoute.GOOGLE,"entry","enabled",""),
                new CircleRoute(37,CircleRoute.GOOGLE,"entry","enabled","entry")}) {
            check(!legacy.permits(service,service));
            check(!legacy.permits(service,CircleRoute.GOOGLE_VIS));
            check(!legacy.permits(CircleRoute.GOOGLE_VIS,service));
            check(legacy.permits(CircleRoute.GOOGLE_VIS,CircleRoute.GOOGLE_VIS) == !legacy.otherProvider);
        }
        System.out.println(checks+" assistant selection, permissions and isolated circle route checks passed");
    }
}
