package br.com.touchfix.s10fe;

import android.content.Context;
import android.os.Build;
import android.util.Log;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class DiagnosticLog {
    private static final long LIMIT=128*1024;
    private static File file(Context c){return new File(c.getFilesDir(),"diagnostics.log");}
    static synchronized void add(Context c,String msg){
        String line=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z",Locale.ROOT).format(new Date())+" | "+msg.replace('\n',' ') +"\n";
        Log.i("S10FETouchFix",msg);
        File f=file(c), old=new File(c.getFilesDir(),"diagnostics.previous.log");
        try {
            if(f.length()>LIMIT){if(old.exists()&&!old.delete())throw new IOException("rotation delete");if(!f.renameTo(old))throw new IOException("rotation rename");}
            try(FileOutputStream out=new FileOutputStream(f,true)){out.write(line.getBytes(StandardCharsets.UTF_8));}
        }catch(IOException e){Log.w("S10FETouchFix","Falha ao gravar histórico",e);}
    }
    static synchronized void export(Context c,OutputStream out)throws IOException{
        out.write(("S10 FE Touch Fix 0.4.0\nModelo: "+Build.MODEL+"\nFirmware: "+Build.VERSION.INCREMENTAL+"\nBuild: "+Build.DISPLAY+"\n\n").getBytes(StandardCharsets.UTF_8));
        for(File f:new File[]{new File(c.getFilesDir(),"diagnostics.previous.log"),file(c)})if(f.exists())try(FileInputStream in=new FileInputStream(f)){byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);}
    }
}
