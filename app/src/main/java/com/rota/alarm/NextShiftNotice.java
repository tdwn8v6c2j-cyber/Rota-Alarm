package com.rota.alarm;
import android.app.*;import android.content.*;import java.time.*;import java.time.format.*;import java.util.*;
public class NextShiftNotice extends BroadcastReceiver {
 static final int ID=7042;
 static void refresh(Context c){
 SharedPreferences p=ScheduleStore.prefs(c);NotificationManager n=c.getSystemService(NotificationManager.class);
 if(!p.getBoolean("next_notice",true)){n.cancel(ID);return;}
 long now=System.currentTimeMillis(),next=Long.MAX_VALUE;String who="";
 for(Map.Entry<String,?> e:p.getAll().entrySet())if(e.getKey().startsWith("shift_")&&e.getValue() instanceof String){try{long t=Long.parseLong(e.getKey().substring(6));if(t>now&&t<next){next=t;who=(String)e.getValue();}}catch(NumberFormatException ignored){}}
 if(next==Long.MAX_VALUE){for(String key:AlarmReceiver.times(c)){long t=Long.parseLong(key)+7200000L;if(t>now&&t<next){next=t;who=p.getString("employee","Employee");}}}
 String body=next==Long.MAX_VALUE?"No upcoming shift in saved rota":who+" • "+Instant.ofEpochMilli(next).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE, dd MMM 'at' HH:mm",Locale.UK));
 n.createNotificationChannel(new NotificationChannel("next_shift","Next work shift",NotificationManager.IMPORTANCE_LOW));
 PendingIntent open=PendingIntent.getActivity(c,7042,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 PendingIntent dismissed=PendingIntent.getBroadcast(c,7042,new Intent(c,NextShiftNotice.class).setAction("dismissed"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 n.notify(ID,new Notification.Builder(c,"next_shift").setSmallIcon(android.R.drawable.ic_menu_my_calendar).setContentTitle("Next work shift").setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(open).setDeleteIntent(dismissed).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).build());
 AlarmManager a=c.getSystemService(AlarmManager.class);PendingIntent tick=PendingIntent.getBroadcast(c,7043,new Intent(c,NextShiftNotice.class).setAction("tick"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);a.cancel(tick);if(next!=Long.MAX_VALUE)a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next+1000,tick);
 }
 public void onReceive(Context c,Intent i){refresh(c);}
 static void updated(Context c,LocalDate week,String name,int count,boolean revision){NotificationManager n=c.getSystemService(NotificationManager.class);n.createNotificationChannel(new NotificationChannel("rota_changes","Rota changes",NotificationManager.IMPORTANCE_HIGH));String body=name+" • Week of "+week.format(DateTimeFormatter.ofPattern("dd MMM yyyy",Locale.UK))+" • "+count+" future alarms set";n.notify(week.hashCode(),new Notification.Builder(c,"rota_changes").setSmallIcon(android.R.drawable.ic_menu_my_calendar).setContentTitle(revision?"Rota updated":"New rota imported").setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setAutoCancel(true).build());}
}