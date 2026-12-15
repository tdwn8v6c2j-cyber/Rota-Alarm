package com.rota.alarm;
import android.content.*;
public class RestoreReceiver extends BroadcastReceiver {public void onReceive(Context c,Intent i){AlarmReceiver.restore(c);}}