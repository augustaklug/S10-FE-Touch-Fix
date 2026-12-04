package br.com.touchfix.s10fe;

import android.app.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.*;
import android.os.*;
import android.service.quicksettings.TileService;
import android.util.Log;
import java.text.DateFormat;
import java.util.Date;
import rikka.shizuku.Shizuku;

public final class ProtectionService extends Service {
    static final String START="br.com.touchfix.START", STOP="br.com.touchfix.STOP", RECOVER="br.com.touchfix.RECOVER";
    static final String CHANNEL="touch_protection";
    static volatile boolean running=false;
    static volatile String status=null,last=null;
    static String displayStatus(Context context){String value=status;return value==null?context.getString(R.string.inactive):value;}
    static String displayLast(Context context){String value=last;return value==null?context.getString(R.string.no_command):value;}
    static volatile long successes=0,failures=0,reconnections=0;
    private final TouchBinder binder=new TouchBinder();
    private HandlerThread thread;
    private Handler worker;
    private PowerManager power;
    private PowerManager.WakeLock cpuLock;
    private boolean keepCpu,notesBoost,notesForeground;
    private long lastApplyElapsed,lastHeartbeat,nextDue,usageSince;
    private long maxGap, lockRenew;
    private boolean usageWarning;
    private static final String NOTES="com.samsung.android.app.notes";
    
    private volatile boolean active;
    // All connection state and calls are serialized on worker.
    private ServiceConnection connection;
    private long deadline,retryAt,burstUntil;
    private int errors,attempts;
    private boolean screenOnly;
    private long interval=1000;
    private String previousStatus="";
    private final Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(new ComponentName("br.com.touchfix.s10fe","br.com.touchfix.s10fe.TouchUserService")).processNameSuffix("touch_shell").daemon(false).version(5);
    private void schedule(long delay){worker.removeCallbacks(tick);if(active){nextDue=SystemClock.elapsedRealtime()+delay;worker.postDelayed(tick,delay);}}
    private void wake(){if(worker!=null)worker.post(()->{if(active)schedule(0);});}
    private void log(String s){DiagnosticLog.add(this,s);}
    private void state(String s){status=s;if(!s.equals(previousStatus)){previousStatus=s;log(s);if(active){getSystemService(NotificationManager.class).notify(41,notification());refreshTile();}}}
    private String powerState(){
        Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int plugged=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_PLUGGED,-1);
        return "alimentação="+plugged+", tela="+power.isInteractive()+", economia sistema="+power.isPowerSaveMode()+", idle="+power.isDeviceIdleMode();
    }
    private void updateCpu(){
        boolean want=active&&keepCpu&&power.isInteractive();
        long now=SystemClock.elapsedRealtime();
        try{if(want&&(!cpuLock.isHeld()||now>=lockRenew)){cpuLock.acquire(600000L);lockRenew=now+300000L;}else if(!want&&cpuLock.isHeld())cpuLock.release();}
        catch(RuntimeException e){log("WakeLock: "+e);}
    }
    private void observeNotes(){
        if(!notesBoost||!power.isInteractive()){notesForeground=false;usageSince=0;return;}
        if(!MainActivity.usageGranted(this)){if(!usageWarning){log("Reforço Notes sem acesso de uso");usageWarning=true;}notesForeground=false;usageSince=0;return;}
        usageWarning=false;
        long now=System.currentTimeMillis();
        long from=usageSince==0||now<usageSince?now-5000:usageSince;
        usageSince=now;
        try{
            UsageEvents events=getSystemService(UsageStatsManager.class).queryEvents(from,now);
            if(events==null)return;
            UsageEvents.Event event=new UsageEvents.Event();
            while(events.hasNextEvent()){
                events.getNextEvent(event);
                boolean before=notesForeground;
                if(event.getEventType()==UsageEvents.Event.ACTIVITY_RESUMED)notesForeground=NOTES.equals(event.getPackageName());
                else if(NOTES.equals(event.getPackageName())&&event.getEventType()==UsageEvents.Event.ACTIVITY_PAUSED)notesForeground=false;
                if(before!=notesForeground){log(notesForeground?"Notes em primeiro plano":"Saída do Notes detectada");if(!notesForeground)burstUntil=SystemClock.elapsedRealtime()+5000;}
            }
        }catch(RuntimeException e){notesBoost=false;log("Reforço Notes indisponível: "+e);}
    }
    private void refreshTile(){TileService.requestListeningState(this,new ComponentName(this,ProtectionTile.class));}
    private void disconnect(){
        ServiceConnection old=connection;connection=null;binder.clear();deadline=0;
        if(old!=null){try{Shizuku.unbindUserService(args,old,true);}catch(RuntimeException e){Log.w("S10FETouchFix","unbind",e);}}
    }
    private void retry(String why){
        if(!active)return;
        disconnect();errors=0;attempts=Math.min(6,attempts+1);reconnections++;
        long delay=Math.min(60000L,1000L<<(attempts-1));retryAt=SystemClock.elapsedRealtime()+delay;
        state(getString(R.string.reconnecting , why,delay/1000));schedule(delay);
    }
    private void connect(){
        ServiceConnection candidate=new ServiceConnection(){
            @Override public void onServiceConnected(ComponentName name,IBinder endpoint){worker.post(()->{
                if(!active||connection!=this)return;
                binder.connect(endpoint);deadline=0;errors=0;log("UserService conectado");schedule(0);
            });}
            @Override public void onServiceDisconnected(ComponentName name){worker.post(()->{if(active&&connection==this)retry(getString(R.string.retry_disconnected));});}
        };
        connection=candidate;deadline=SystemClock.elapsedRealtime()+35000;
        state(getString(R.string.connecting));
        try{Shizuku.bindUserService(args,candidate);}catch(RuntimeException e){failures++;last=e.toString();log("bind: "+last);retry(getString(R.string.retry_connection));return;}
        schedule(250);
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(!active)return;
        long tickNow=SystemClock.elapsedRealtime();
        if(nextDue>0&&tickNow-nextDue>1500)log("Atraso do agendamento: "+(tickNow-nextDue)+" ms; "+powerState());
        updateCpu();
        if(!TouchBinder.supported()){state(getString(R.string.firmware_unverified));Config.enabled(ProtectionService.this,false);active=false;stopSelf();return;}
        if(!TouchBinder.permitted()){
            if(connection!=null)disconnect();
            state(getString(R.string.waiting));schedule(5000);return;
        }
        long now=SystemClock.elapsedRealtime();
        if(connection==null){if(now<retryAt){schedule(retryAt-now);return;}connect();return;}
        if(!binder.ready()){
            if(deadline==0||now>=deadline){failures++;last=deadline==0?getString(R.string.binder_lost):getString(R.string.binder_timeout);log(last);retry(getString(R.string.retry_timeout));}
            else schedule(250);
            return;
        }
        if(screenOnly&&!power.isInteractive()){state(getString(R.string.screen_off));schedule(5000);return;}
        observeNotes();
        try{
            long before=SystemClock.elapsedRealtime();
            binder.setNoteMode(true);long accepted=SystemClock.elapsedRealtime();
            if(lastApplyElapsed>0){long gap=accepted-lastApplyElapsed;maxGap=Math.max(maxGap,gap);if(gap>Math.max(2000,interval*2+500))log("Intervalo entre aceites: "+gap+" ms; "+powerState());}
            lastApplyElapsed=accepted;successes++;errors=0;attempts=0;retryAt=0;
            last=getString(R.string.accepted_result , DateFormat.getDateTimeInstance().format(new Date()));
            state(getString(R.string.active));
            if(accepted-lastHeartbeat>=15000||lastHeartbeat==0){lastHeartbeat=accepted;log("Heartbeat: aceites="+successes+", erros="+failures+", maior intervalo="+maxGap+" ms, Binder="+(accepted-before)+" ms; "+powerState()+", CPU lock="+cpuLock.isHeld());maxGap=0;}
        }catch(Exception|LinkageError e){
            failures++;errors++;last=e.getClass().getSimpleName()+": "+e.getMessage();log("Falha Binder: "+last);Log.e("S10FETouchFix","Falha Binder",e);
            if(errors>=3||!binder.ready()){retry(getString(R.string.retry_binder));return;}
            state(getString(R.string.temporary_failure));
        }
        schedule(notesForeground||SystemClock.elapsedRealtime()<burstUntil?Math.min(interval,250):interval);
    }};
    private final BroadcastReceiver screen=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){String action=i.getAction();worker.post(()->{
        if(!active)return;
        log("Evento: "+action+"; "+powerState());
        updateCpu();
        if(Intent.ACTION_SCREEN_ON.equals(action)||Intent.ACTION_USER_PRESENT.equals(action))burstUntil=SystemClock.elapsedRealtime()+2000;
        else if(Intent.ACTION_SCREEN_OFF.equals(action)){burstUntil=0;notesForeground=false;usageSince=0;}
        else if(Intent.ACTION_POWER_CONNECTED.equals(action)||Intent.ACTION_POWER_DISCONNECTED.equals(action))burstUntil=SystemClock.elapsedRealtime()+3000;
        schedule(0);
    });}};
    private final Shizuku.OnBinderDeadListener dead=()->{if(worker!=null)worker.post(()->{if(active){disconnect();state(getString(R.string.lost));schedule(1000);}});};
    private final Shizuku.OnBinderReceivedListener received=()->wake();
    private final Shizuku.OnRequestPermissionResultListener permission=(code,result)->wake();
    @Override public void onCreate(){
        super.onCreate();thread=new HandlerThread("TouchFixWorker");thread.start();worker=new Handler(thread.getLooper());power=getSystemService(PowerManager.class);cpuLock=power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"TouchFix:Protection");cpuLock.setReferenceCounted(false);
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL,getString(R.string.channel),NotificationManager.IMPORTANCE_LOW));
        IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_USER_PRESENT);f.addAction(Intent.ACTION_POWER_CONNECTED);f.addAction(Intent.ACTION_POWER_DISCONNECTED);f.addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);f.addAction(PowerManager.ACTION_DEVICE_IDLE_MODE_CHANGED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,f);
        Shizuku.addBinderDeadListener(dead);Shizuku.addBinderReceivedListenerSticky(received);Shizuku.addRequestPermissionResultListener(permission);
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        String action=intent==null?START:intent.getAction();
        if(STOP.equals(action)){Config.enabled(this,false);active=false;stopSelf();return START_NOT_STICKY;}
        if(!TouchBinder.supported()||!Config.enabled(this)){status=getString(R.string.disabled_unverified);startForeground(41,notification());stopSelf();return START_NOT_STICKY;}
        boolean first=!active;active=true;running=true;
        if(first){status=getString(R.string.starting);successes=failures=reconnections=0;last=null;}
        startForeground(41,notification());refreshTile();
        worker.post(()->{
            if(!active)return;screenOnly=Config.economy(this);interval=Config.interval(this);keepCpu=Config.keepCpu(this);notesBoost=Config.notesBoost(this);updateCpu();
            if(first){log("Sessão iniciada; intervalo="+interval+" ms, economia="+screenOnly+", CPU="+keepCpu+", Notes="+notesBoost+"; "+powerState());retryAt=0;lastApplyElapsed=lastHeartbeat=maxGap=0;}
            if(RECOVER.equals(action)){if(connection!=null&&!binder.ready()){disconnect();}log("Recuperação solicitada: reaplicar e realizar ciclo de tela manual");burstUntil=SystemClock.elapsedRealtime()+4000;retryAt=0;}
            schedule(0);
        });
        return START_STICKY;
    }
    private Notification notification(){
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),flags);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,ProtectionService.class).setAction(STOP),flags);
        PendingIntent recover=PendingIntent.getActivity(this,2,new Intent(this,MainActivity.class).setAction(RECOVER),flags);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_touch).setContentTitle("S10 FE Touch Fix").setContentText(displayStatus(this)).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).addAction(new Notification.Action.Builder(null,getString(R.string.action_recover),recover).build()).addAction(new Notification.Action.Builder(null,getString(R.string.action_stop),stop).build()).build();
    }
    @Override public void onDestroy(){
        active=false;running=false;status=getString(R.string.stopped);
        Shizuku.removeBinderDeadListener(dead);Shizuku.removeBinderReceivedListener(received);Shizuku.removeRequestPermissionResultListener(permission);
        unregisterReceiver(screen);worker.removeCallbacksAndMessages(null);worker.post(()->{if(cpuLock!=null&&cpuLock.isHeld())cpuLock.release();disconnect();log("Sessão encerrada");});thread.quitSafely();
        stopForeground(STOP_FOREGROUND_REMOVE);refreshTile();super.onDestroy();
    }
    @Override public IBinder onBind(Intent i){return null;}
}
