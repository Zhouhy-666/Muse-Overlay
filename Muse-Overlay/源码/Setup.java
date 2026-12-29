package local.musebridge;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
public class Setup extends Activity {
 static final String CMD="adb shell sh /data/local/tmp/muse-overlay.sh start";
 static final int INK=0xff132f34,TEAL=0xff006b60,PAPER=0xfff3f7f6;
 LinearLayout root;
 int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 GradientDrawable bg(int color){
  GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(16));return g;
 }
 TextView text(String s,int size,int color,int top,boolean bold){
  TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);
  v.setLineSpacing(dp(3),1);if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);
  root.addView(v,lp);return v;
 }
 void button(String s,int fill,int color,View.OnClickListener click){
  Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(16);b.setTextColor(color);
  b.setBackground(bg(fill));b.setOnClickListener(click);
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(50));lp.topMargin=dp(12);root.addView(b,lp);
 }
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  ScrollView page=new ScrollView(this);page.setBackgroundColor(PAPER);
  root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(24),dp(24),dp(24),dp(32));page.addView(root);
  page.setOnApplyWindowInsetsListener((v,w)->{
   Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(i.left,i.top,i.right,i.bottom);return w;});
  getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
  text("MUSE   /   电源键助手",13,TEAL,8,true);
  text("长按电源键唤起 Muse",25,INK,12,true);
  text("亮屏解锁后，按住电源键约半秒即可松手，无需等浮窗出现。",16,INK,10,false);
  button("打开助理浮窗",TEAL,Color.WHITE,v->startActivity(new Intent(this,Invoke.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
  text("手机重启后如何恢复",21,INK,30,true);
  text("1   开启开发者选项和 USB 调试，用数据线连接已安装 ADB 的电脑。出现授权提示时，确认是自己的电脑再允许。",15,INK,14,false);
  text("2   在电脑终端执行下面的命令。",15,INK,12,false);
  TextView code=text(CMD,14,Color.WHITE,12,false);code.setTypeface(Typeface.MONOSPACE);code.setBackground(bg(INK));code.setPadding(dp(14),dp(14),dp(14),dp(14));code.setTextIsSelectable(true);
  button("复制恢复命令",0xffd4ede7,TEAL,v->{getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("ADB",CMD));((Button)v).setText("已复制到手机剪贴板");});
  text("3   看到「已启动」后即可拔线。无需 Wi-Fi、无线调试或 Shizuku。脚本只在按下电源键时工作，不会定时唤醒 Muse。",15,INK,15,false);
  text("如果长按没有反应",18,INK,26,true);
  text("确认系统默认数字助理是 Muse，再执行一次恢复命令。若提示文件不存在，请用 Mac 上的「管理电源键.command」选 4 重新安装。",15,INK,10,false);
  text("本页的「打开助理浮窗」按钮和「唤起 Muse」快捷磁贴不依赖按键监听，重启后仍可直接使用。",14,TEAL,18,false);
  setContentView(page);
 }
}
