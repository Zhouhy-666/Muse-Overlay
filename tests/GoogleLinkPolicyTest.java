package com.operit.powerfix;
public final class GoogleLinkPolicyTest {
    private static void check(boolean trueValue){if(!trueValue)throw new AssertionError();}
    public static void main(String[] args){
        if(args.length==1){System.out.print("recover".equals(args[0])?GoogleLinkPolicy.recoverCommand():GoogleLinkPolicy.checkCommand());return;}
        check(GoogleLinkPolicy.parse("DEAD").equals(GoogleLinkPolicy.State.DEAD));
        check(GoogleLinkPolicy.parse("DEAD\nHEALTHY").equals(GoogleLinkPolicy.State.UNKNOWN));
        check(GoogleLinkPolicy.parse(null).equals(GoogleLinkPolicy.State.UNKNOWN));
        check(GoogleLinkPolicy.automatic(true,true,false,1,-1));
        check(!GoogleLinkPolicy.automatic(false,true,false,1,-1));
        check(!GoogleLinkPolicy.automatic(true,false,false,1,-1));
        check(!GoogleLinkPolicy.automatic(true,true,true,1,-1));
        check(!GoogleLinkPolicy.automatic(true,true,false,100,101));
        check(!GoogleLinkPolicy.automatic(true,true,false,119999,0));
        check(GoogleLinkPolicy.automatic(true,true,false,120000,0));
        check(!GoogleLinkPolicy.checkCommand().contains("force-stop"));
        check(GoogleLinkPolicy.recoverCommand().indexOf("s=$(probe)")<GoogleLinkPolicy.recoverCommand().indexOf("am force-stop"));
        System.out.println("Google link: closed states, fail-closed output, opt-in/cooldown, read-only and rechecked explicit restart passed");
    }
}
