package br.com.touchfix.s10fe;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
public final class ProtectionTile extends TileService {
    static final String TOGGLE="br.com.touchfix.TOGGLE";
    @Override public void onStartListening(){super.onStartListening();Tile t=getQsTile();if(t==null)return;t.setLabel("Touch Fix");t.setState(!TouchBinder.supported()?Tile.STATE_UNAVAILABLE:ProtectionService.running?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);t.setSubtitle(ProtectionService.running?ProtectionService.displayStatus(this):getString(R.string.inactive));t.updateTile();}
    @Override public void onClick(){super.onClick();if(!TouchBinder.supported())return;Runnable r=()->{
        Intent i=new Intent(this,MainActivity.class).setAction(TOGGLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,4,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));else startActivityAndCollapse(i);
    };if(isLocked())unlockAndRun(r);else r.run();}
}
