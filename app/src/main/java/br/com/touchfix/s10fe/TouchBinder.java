package br.com.touchfix.s10fe;

import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;
import android.os.Parcel;
import rikka.shizuku.Shizuku;

/** Client for our narrowly scoped Shizuku UserService (not the Samsung service). */
final class TouchBinder {
    static final String DESCRIPTOR = "br.com.touchfix.s10fe.ITouchUserService";
    static final int APPLY = IBinder.FIRST_CALL_TRANSACTION;
    private volatile IBinder remote;
    static boolean supported() {
        return FirmwareCompatibility.isSupported(Build.MODEL, Build.VERSION.INCREMENTAL);
    }
    static boolean permitted() {
        try { return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED; }
        catch (RuntimeException e) { return false; }
    }
    void connect(IBinder endpoint) { remote = endpoint; }
    void clear() { remote = null; }
    boolean ready() { IBinder b = remote; return b != null && b.isBinderAlive(); }
    int setNoteMode(boolean enabled) throws Exception {
        if (!supported() || !permitted()) throw new IllegalStateException("Firmware ou autorização inválidos");
        if (!enabled) throw new IllegalArgumentException("Somente ativação permitida");
        IBinder endpoint = remote;
        if (endpoint == null) throw new IllegalStateException("UserService desconectado");
        Parcel data = Parcel.obtain(), reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR);
            if (!endpoint.transact(APPLY, data, reply, 0)) throw new IllegalStateException("UserService: transação não reconhecida");
            reply.readException();
            int result = reply.readInt();
            String detail = reply.readString();
            if (result != 1) throw new IllegalStateException(detail);
            return result;
        } finally { reply.recycle(); data.recycle(); }
    }
}
