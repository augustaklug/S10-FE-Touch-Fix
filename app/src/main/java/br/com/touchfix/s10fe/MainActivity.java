package br.com.touchfix.s10fe;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.io.OutputStream;
import rikka.shizuku.Shizuku;

public final class MainActivity extends Activity {
    private TextView state, connection, stats, usage;
    private Button authorize, start, stop, recover;
    private Switch economy, cpu, notes, boot;
    private Spinner intervals;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable refresh=new Runnable(){public void run(){render();ui.postDelayed(this,750);}};
    private final Shizuku.OnRequestPermissionResultListener permissionResult=(code,result)->{if(code==91)ui.post(this::render);};
    static boolean usageGranted(Context c){
        AppOpsManager a=c.getSystemService(AppOpsManager.class);
        return a!=null&&a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(24),dp(24),dp(24),dp(24));root.setBackgroundColor(Color.rgb(244,247,246));
        scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});
        scroll.addView(root);setContentView(scroll);
        root.addView(text("S10 FE Touch Fix",28,true));root.addView(text(getString(R.string.subtitle),14,false));
        state=text(getString(R.string.inactive),23,true);state.setPadding(0,dp(22),0,dp(8));root.addView(state);
        root.addView(text(getString(R.string.device , Build.MODEL,Build.VERSION.INCREMENTAL,Build.DISPLAY),14,false));
        connection=text("",16,true);connection.setPadding(0,dp(16),0,0);root.addView(connection);
        authorize=button(getString(R.string.authorize));root.addView(authorize);authorize.setOnClickListener(v->{try{if(Shizuku.pingBinder()&&!TouchBinder.permitted())Shizuku.requestPermission(91);}catch(RuntimeException e){toast(getString(R.string.start_shizuku_first));}render();});
        economy=toggle(root,getString(R.string.economy),Config.economy(this));
        cpu=toggle(root,getString(R.string.cpu),Config.keepCpu(this));
        notes=toggle(root,getString(R.string.notes),Config.notesBoost(this));
        usage=text("",13,false);root.addView(usage);
        Button access=button(getString(R.string.usage_settings));root.addView(access);access.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));}catch(RuntimeException e){toast(getString(R.string.usage_settings_error));}});
        boot=toggle(root,getString(R.string.boot),Config.autoBoot(this));
        root.addView(text(getString(R.string.interval),14,true));
        intervals=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{getString(R.string.interval_500),getString(R.string.interval_1000),getString(R.string.interval_2000),getString(R.string.interval_250)});adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);intervals.setAdapter(adapter);intervals.setSelection(Config.index(this));root.addView(intervals);
        for(Switch s:new Switch[]{economy,cpu,notes,boot})s.setOnCheckedChangeListener((b,checked)->save());
        intervals.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,android.view.View v,int position,long id){save();}public void onNothingSelected(AdapterView<?> p){}});
        start=button(getString(R.string.start));root.addView(start);start.setOnClickListener(v->begin(ProtectionService.START));
        stop=button(getString(R.string.stop));root.addView(stop);stop.setOnClickListener(v->end());
        recover=button(getString(R.string.recover));root.addView(recover);recover.setOnClickListener(v->recover());
        stats=text("",14,false);stats.setPadding(0,dp(20),0,dp(8));root.addView(stats);
        Button marker=button(getString(R.string.marker));root.addView(marker);marker.setOnClickListener(v->{DiagnosticLog.add(this,"MARCADOR MANUAL: falha do touchscreen informada; estado="+ProtectionService.displayStatus(this)+", aceites="+ProtectionService.successes+", erros="+ProtectionService.failures);toast(getString(R.string.marker_saved));});
        Button export=button(getString(R.string.export));root.addView(export);export.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/plain").putExtra(Intent.EXTRA_TITLE,"touchfix-diagnostico.txt"),93));
        root.addView(text(getString(R.string.help),14,false));
        if(!TouchBinder.supported())root.addView(text(getString(R.string.unsupported),15,true));
        Shizuku.addRequestPermissionResultListener(permissionResult);
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},92);
        handleIntent(getIntent());render();
    }
    private void save(){if(intervals==null||boot==null)return;Config.prefs(this).edit().putBoolean("economy",economy.isChecked()).putBoolean("keepCpu",cpu.isChecked()).putBoolean("notesBoost",notes.isChecked()).putBoolean("autoBoot",boot.isChecked()).putInt("interval",Math.max(0,intervals.getSelectedItemPosition())).apply();}
    private void begin(String action){
        if(!TouchBinder.supported())return;save();Config.enabled(this,true);
        try{startForegroundService(new Intent(this,ProtectionService.class).setAction(action));}catch(RuntimeException e){DiagnosticLog.add(this,"Falha ao iniciar serviço: "+e);toast(getString(R.string.start_error , e.getMessage()));}
        render();
    }
    private void end(){Config.enabled(this,false);stopService(new Intent(this,ProtectionService.class));render();}
    private void recover(){if(!TouchBinder.supported())return;begin(ProtectionService.RECOVER);new AlertDialog.Builder(this).setTitle(getString(R.string.recovery_title)).setMessage(getString(R.string.recovery_message)).setPositiveButton(android.R.string.ok,null).show();}
    private void handleIntent(Intent i){String action=i==null?null:i.getAction();if(i!=null)i.setAction(null);if(ProtectionTile.TOGGLE.equals(action)){if(ProtectionService.running||Config.enabled(this))end();else begin(ProtectionService.START);}else if(ProtectionService.RECOVER.equals(action))recover();else if(Config.enabled(this)&&!ProtectionService.running&&TouchBinder.supported())begin(ProtectionService.START);}
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleIntent(i);}
    private void render(){
        boolean connected=Shizuku.pingBinder(),allowed=TouchBinder.permitted(),running=ProtectionService.running,supported=TouchBinder.supported();
        connection.setText(getString(R.string.shizuku_status , allowed?getString(R.string.shizuku_allowed):connected?getString(R.string.shizuku_pending):getString(R.string.shizuku_off)));state.setText(ProtectionService.displayStatus(this));state.setTextColor(running?Color.rgb(23,107,97):Color.DKGRAY);
        usage.setText(getString(R.string.usage_status , usageGranted(this)?getString(R.string.usage_allowed):getString(R.string.usage_denied)));
        stats.setText(getString(R.string.stats , ProtectionService.successes,ProtectionService.failures,ProtectionService.reconnections,ProtectionService.displayLast(this)));
        authorize.setEnabled(connected&&!allowed);start.setEnabled(!running&&supported);stop.setEnabled(running||Config.enabled(this));recover.setEnabled(supported);for(Switch s:new Switch[]{economy,cpu,notes,boot})s.setEnabled(!running);intervals.setEnabled(!running);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==93&&result==RESULT_OK&&data!=null&&data.getData()!=null){try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new java.io.IOException(getString(R.string.destination_error));DiagnosticLog.export(this,out);toast(getString(R.string.export_ok));}catch(Exception e){toast(getString(R.string.export_error , e.getMessage()));}}}
    private Switch toggle(LinearLayout root,String label,boolean checked){Switch s=new Switch(this);s.setText(label);s.setPadding(0,dp(12),0,dp(8));s.setChecked(checked);root.addView(s);return s;}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(28,43,42));if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
    private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);return b;}
    @Override protected void onResume(){super.onResume();ui.removeCallbacks(refresh);ui.post(refresh);}
    @Override protected void onPause(){ui.removeCallbacks(refresh);super.onPause();}
    @Override protected void onDestroy(){Shizuku.removeRequestPermissionResultListener(permissionResult);ui.removeCallbacks(refresh);super.onDestroy();}
}
