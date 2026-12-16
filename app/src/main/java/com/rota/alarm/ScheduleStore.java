package com.rota.alarm;
import android.app.*;import android.content.*;import android.net.Uri;import android.os.Build;import java.time.*;import java.time.format.*;import java.util.*;
final class ScheduleStore {
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("rota",0);}
 static boolean allowed(Context c){return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();}
 static synchronized int apply(Context c,List<RotaParser.Day> days,String name){
 if(days.size()!=7||!allowed(c))throw new IllegalStateException("Allow exact alarms first");
 LocalDate first=days.get(0).date;for(int i=0;i<7;i++)if(!days.get(i).date.equals(first.plusDays(i)))throw new IllegalArgumentException("Invalid week");
 if(first.plusDays(6).isBefore(LocalDate.now()))throw new IllegalArgumentException("Past rota");
 SharedPreferences p=prefs(c);Set<String> times=AlarmReceiver.times(c);SharedPreferences.Editor e=p.edit();AlarmManager am=c.getSystemService(AlarmManager.class);
 for(String key:new HashSet<>(times)){long t=Long.parseLong(key);String week=p.getString("week_"+key,"");LocalDate inferred=Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).plusHours(2).toLocalDate();
 if(week.equals(first.toString())||(week.isEmpty()&&!inferred.isBefore(first)&&!inferred.isAfter(first.plusDays(6)))){am.cancel(AlarmReceiver.pending(c,t));times.remove(key);e.remove("label_"+key).remove("week_"+key);}}
 int count=0;for(RotaParser.Day d:days)if(d.start!=null){long t=d.date.atTime(d.start).minusHours(2).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();if(t<=System.currentTimeMillis())continue;String key=Long.toString(t);times.add(key);e.putString("week_"+key,first.toString()).putString("label_"+key,name+" — Work starts at "+d.start+" on "+d.date.format(DateTimeFormatter.ofPattern("EEE, dd MMM",Locale.UK))+". Shift starts in 2 hours.");count++;}
 e.putStringSet("times",times).commit();AlarmReceiver.restore(c);return count;
 }
}