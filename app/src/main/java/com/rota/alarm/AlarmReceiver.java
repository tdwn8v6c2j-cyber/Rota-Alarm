package com.rota.alarm;
import android.app.*;import android.content.*;import android.net.Uri;import android.os.Build;import java.util.*;
public class AlarmReceiver extends BroadcastReceiver {
 static PendingIntent pending(Context c,long t){Intent i=new Intent(c,AlarmReceiver.class).setData(Uri.parse("rota://alarm/"+t));return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
 static Set<String> times(Context c){return new HashSet<>(c.getSharedPreferences("rota",0).getStringSet("times",Collections.emptySet()));}
 static void clear(Context c){AlarmManager a=c.getSystemService(AlarmManager.class);for(String s:times(c))a.cancel(pending(c,Long.parseLong(s)));c.getSharedPreferences("rota",0).edit().remove("times").commit();}
 static void restore(Context c){AlarmManager a=c.getSystemService(AlarmManager.class);if(Build.VERSION.SDK_INT>=31&&!a.canScheduleExactAlarms())return;PendingIntent show=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE);for(String s:times(c)){long t=Long.parseLong(s);if(t>System.currentTimeMillis())a.setAlarmClock(new AlarmManager.AlarmClockInfo(t,show),pending(c,t));}}
 public void onReceive(Context c,Intent i){if(i.getData()==null)return;String s=i.getData().getLastPathSegment();Set<String> t=times(c);if(!t.remove(s))return;c.getSharedPreferences("rota",0).edit().putStringSet("times",t).commit();c.startForegroundService(new Intent(c,RingService.class));}
}