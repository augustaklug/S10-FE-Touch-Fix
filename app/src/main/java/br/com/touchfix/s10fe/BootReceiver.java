package br.com.touchfix.s10fe;
import android.content.*;
final public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())||!Config.autoBoot(c)||!Config.enabled(c)||!TouchBinder.supported())return;
        try{c.startForegroundService(new Intent(c,ProtectionService.class).setAction(ProtectionService.START));}
        catch(RuntimeException e){DiagnosticLog.add(c,"Inicialização automática indisponível: "+e);}
    }
}
