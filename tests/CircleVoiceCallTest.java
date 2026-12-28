package com.operit.powerfix;

import android.os.IBinder;
import android.os.Bundle;
import java.lang.reflect.Method;

public final class CircleVoiceCallTest {
    public static final class Proxy {
        int calls;
        boolean answer=true;
        public boolean showSessionFromSession(IBinder token,Bundle arguments,int flags){
            if(token!=null || arguments!=null || flags!=7)throw new AssertionError("legacy signature");
            calls++;return answer;
        }
        public boolean showSessionFromSession(IBinder token,Bundle arguments,int flags,String caller){
            if(token!=null || arguments!=null || flags!=7 || !"PowerFix".equals(caller))
                throw new AssertionError("current signature");
            calls++;return answer;
        }
    }
    public static void main(String[] args) throws Exception{
        Proxy proxy=new Proxy();
        Method legacy=Proxy.class.getMethod("showSessionFromSession",IBinder.class,Bundle.class,int.class);
        Method current=Proxy.class.getMethod("showSessionFromSession",IBinder.class,Bundle.class,int.class,String.class);
        if(!CircleVoiceCall.show(legacy,proxy,null) || !CircleVoiceCall.show(current,proxy,null) || proxy.calls!=2)
            throw new AssertionError("correct receiver");
        proxy.answer=false;
        if(CircleVoiceCall.show(legacy,proxy,null) || CircleVoiceCall.show(current,proxy,null) || proxy.calls!=4)
            throw new AssertionError("failure propagated");
        for(Method m:new Method[]{legacy,current}){
            try{CircleVoiceCall.show(m,CircleRoute.GOOGLE_VIS,null);throw new AssertionError("component string receiver accepted");}
            catch(IllegalArgumentException expected){}
        }
        System.out.println("Circle voice reflection: 3/4-argument receiver and return tests passed");
    }
}
