package local.musebridge;
import android.app.*;
import android.os.*;
import android.view.*;
import android.util.Log;
public class Invoke extends Activity {
 boolean sent,paused;
 final Handler handler=new Handler(Looper.getMainLooper());
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  overridePendingTransition(0,0);
  getWindow().setWindowAnimations(0);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
  handler.postDelayed(this::finishAndRemoveTask,3200);
 }
 @Override protected void onNewIntent(android.content.Intent i){
  super.onNewIntent(i);
  setIntent(i);
  Log.i("MuseBridge","onNewIntent retry");
  paused=false;
  sent=false;
  handler.removeCallbacksAndMessages(null);
  handler.postDelayed(this::finishAndRemoveTask,3200);
  getWindow().getDecorView().postOnAnimation(()->request(0));
 }
 @Override public void onWindowFocusChanged(boolean focus){
  super.onWindowFocusChanged(focus);
  if(!focus || sent)return;
  sent=true;
  getWindow().getDecorView().postOnAnimation(()->request(0));
 }
 private void request(int attempt){
  if(isFinishing() || paused || !getSystemService(PowerManager.class).isInteractive() || !hasWindowFocus() || getSystemService(KeyguardManager.class).isKeyguardLocked())return;
  boolean accepted=false;
  try{accepted=showAssist(new Bundle()); Log.i("MuseBridge","showAssist="+accepted+" attempt="+attempt);}
  catch(RuntimeException e){Log.w("MuseBridge","assist",e);}
  if(attempt==0 && !accepted)handler.postDelayed(()->request(1),1150);
 }
 @Override protected void onPause(){
  super.onPause(); paused=true;
  handler.postDelayed(this::finishAndRemoveTask,550);
 }
 @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
