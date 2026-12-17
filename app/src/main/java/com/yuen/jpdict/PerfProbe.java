package com.yuen.jpdict;
import android.content.Intent;
import static com.yuen.jpdict.FloatingSearchRoutes.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import java.net.*;
final class PerfProbe{
 static final String U="https://jpdict-perf-log.wokal2024.workers.dev/log?project=jpdict";
 static long t0,b0;static int sc;static float sx;static S sp;
 static long n(){return SystemClock.elapsedRealtimeNanos();}
 static String ms(long a,long b){return a<=0?"na":((b-a)/100000/10.0)+"";}
 static void enter(String s){ch("ENTER",t0=n());log("T0 "+s);}
 static void exit(String s){ch("EXIT",b0=n());log("B0 "+s);}
 static void chk(String p,boolean v,boolean h,boolean a){log((v&&h&&a?"OVERLAY_HIT":"OVERLAY_MISS")+" p="+p+" v="+v+" h="+h+" a="+a+" dt="+ms(t0,n()));}
 static long s(String k,long a){long t=n();log(k+" ms="+ms(a,t)+" dt="+ms(k.charAt(0)=='B'?b0:t0,t));return t;}
 static void f(View v,String k){if(v!=null)v.postOnAnimation(()->log(k+" dt="+ms(k.charAt(0)=='B'?b0:t0,n())));}
 static boolean ex(Intent i,String k){return i!=null&&i.getBooleanExtra(k,false);}
 static void act(Intent i){log("ACT retSet="+ex(i,EXTRA_RETURN_TO_SETTINGS)+" res="+ex(i,EXTRA_RESTORE_SEARCH)+" host="+ex(i,EXTRA_HOSTED_SEARCH));}
 static void swS(int e){sc=0;sx=0;log("BACK SWIPE_START e="+e);}
 static void swP(float tx){sc++;sx=Math.max(sx,Math.abs(tx));}
 static void swE(String e){log("BACK "+e+" p="+sc+" tx="+Math.round(sx*10)/10.0);}
 static void log(String m){
  Log.i("JPDICT_PERF",m);
  new Thread(()->{try{HttpURLConnection c=(HttpURLConnection)new URL(U).openConnection();c.setRequestMethod("POST");c.setConnectTimeout(5000);c.setReadTimeout(5000);c.setDoOutput(true);c.getOutputStream().write(m.getBytes("UTF-8"));c.getResponseCode();c.disconnect();}catch(Throwable ignored){}}).start();
 }
 static Choreographer ch(){return Choreographer.getInstance();}
static void ch(String d,long a){if(Looper.myLooper()!=Looper.getMainLooper())return;if(sp!=null)sp.stop(true);ch().postFrameCallback(sp=new S(d,a));}
 static final class S implements Choreographer.FrameCallback{
  String d;long a;long p,mx,at;int f,j;boolean dn;StringBuilder b=new StringBuilder();
  S(String d,long a){this.d=d;this.a=a;}
  @Override public void doFrame(long ft){
   if(dn)return;long c=n();
   if(p!=0){long m=(ft-p)/100000,o=(c-a)/1000000;f++;if(m>mx){mx=m;at=o;}if(m>330&&++j<=12){b.append(b.length()>0?",":"").append(o).append(':').append(m/10.0);}}
   p=ft;if(c-a>=600_000_000L)stop(false);else ch().postFrameCallback(this);
  }
  void stop(boolean pt){if(dn)return;dn=true;ch().removeFrameCallback(this);if(sp==this)sp=null;log("CHOREO "+d+" f="+f+" max="+(mx/10.0)+" at="+at+" j33="+j+(pt?" part":"")+" ["+b+"]");}
 }
}
