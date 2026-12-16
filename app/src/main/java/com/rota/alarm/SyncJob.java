package com.rota.alarm;
import android.app.*;import android.app.job.*;import android.content.*;import android.database.Cursor;import android.net.Uri;import android.provider.DocumentsContract;import java.io.*;import java.security.*;import java.time.*;import java.util.*;
public class SyncJob extends JobService {
 static final int ID=7041; volatile boolean stopped;
 static void configure(Context c,boolean on){JobScheduler j=c.getSystemService(JobScheduler.class);j.cancel(ID);if(on)j.schedule(new JobInfo.Builder(ID,new ComponentName(c,SyncJob.class)).setPeriodic(15*60*1000L).setPersisted(true).build());}
 public boolean onStartJob(JobParameters p){stopped=false;new Thread(()->{scan(this);if(!stopped)jobFinished(p,false);}).start();return true;}
 public boolean onStopJob(JobParameters p){stopped=true;return true;}
 static synchronized void scan(Context c){SharedPreferences p=ScheduleStore.prefs(c);if(!p.getBoolean("auto",false))return;
 String folder=p.getString("folder",""),name=p.getString("employee","Salina").trim(),anchors=p.getString("anchors","").trim();
 if(folder.isEmpty()||name.isEmpty()||anchors.isEmpty()||!ScheduleStore.allowed(c)){p.edit().putString("sync_status","Setup incomplete or alarm permission missing").apply();return;}
 try{com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(c);Uri tree=Uri.parse(folder);Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));List<Object[]> files=new ArrayList<>();
 try(Cursor cur=c.getContentResolver().query(children,new String[]{"document_id","_display_name","last_modified","_size"},null,null,null)){if(cur==null)throw new IOException("Folder unavailable");while(cur.moveToNext()){String file=cur.getString(1);long size=cur.getLong(3),modified=cur.getLong(2);if(file!=null&&file.toLowerCase(Locale.ROOT).endsWith(".pdf")&&size>0&&size<=10000000&&modified>0)files.add(new Object[]{cur.getString(0),modified,file});}}
 files.sort(Comparator.comparingLong(a->(Long)a[1]));int updated=0;for(Object[] file:files){if(!p.getBoolean("auto",false)||!name.equals(p.getString("employee","Salina").trim())||!folder.equals(p.getString("folder",""))||!anchors.equals(p.getString("anchors","").trim()))break;
 long modified=(Long)file[1];if(modified<System.currentTimeMillis()-21L*86400000)continue;Uri doc=DocumentsContract.buildDocumentUriUsingTree(tree,(String)file[0]);byte[] bytes;try(InputStream in=c.getContentResolver().openInputStream(doc);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)continue;byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){out.write(buffer,0,n);if(out.size()>10000000)throw new IOException("PDF too large");}bytes=out.toByteArray();}catch(Exception bad){continue;}
 String hash=android.util.Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes),android.util.Base64.NO_WRAP);String key="seen_"+name+"_"+anchors+"_"+hash;if(p.getBoolean(key,false))continue;
 try{List<RotaParser.Day> days=RotaParser.parse(new ByteArrayInputStream(bytes),name);for(String anchor:anchors.split(",")){String a=anchor.trim();if(a.isEmpty())continue;RotaParser.parse(new ByteArrayInputStream(bytes),a);}
 LocalDate week=days.get(0).date;if(week.plusDays(6).isBefore(LocalDate.now())||week.isAfter(LocalDate.now().plusDays(21)))continue;
 String wk="modified_"+week;if(modified<=p.getLong(wk,0))continue;
 if(!p.getBoolean("auto",false)||!name.equals(p.getString("employee","Salina").trim())||!folder.equals(p.getString("folder",""))||!anchors.equals(p.getString("anchors","").trim()))break;
 int count=ScheduleStore.apply(c,days,name);p.edit().putBoolean(key,true).putLong(wk,modified).putString("sync_last",java.time.LocalDateTime.now().toString()).putString("sync_status","Updated "+week+" • "+count+" alarms").commit();updated++;
 }catch(Exception bad){/* unrecognised or ambiguous PDF: preserve alarms */}}
 if(updated==0)p.edit().putString("sync_status","Scan complete • no new verified rota").apply();else {NotificationManager nm=c.getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("sync","Rota sync",NotificationManager.IMPORTANCE_DEFAULT));nm.notify(7041,new Notification.Builder(c,"sync").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("Rota synced").setContentText(updated+" weekly rota(s) updated").setAutoCancel(true).build());}
 }catch(Exception ex){p.edit().putString("sync_status","Scan failed • "+ex.getMessage()).apply();}
 }
}