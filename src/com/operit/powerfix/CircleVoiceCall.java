package com.operit.powerfix;

import android.os.Bundle;
import java.lang.reflect.Method;

/** Invoke the bound voiceinteraction proxy, never its settings component-name string. */
final class CircleVoiceCall {
    static boolean show(Method method,Object boundService,Bundle arguments) throws Exception {
        Object result=method.getParameterTypes().length==4
                ? method.invoke(boundService,null,arguments,7,"PowerFix")
                : method.invoke(boundService,null,arguments,7);
        return Boolean.TRUE.equals(result);
    }
}
