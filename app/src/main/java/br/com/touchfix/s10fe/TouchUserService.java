package br.com.touchfix.s10fe;

import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;
import android.util.Log;
import java.lang.reflect.Method;

/** Instantiated by Shizuku in its shell-UID UserService process. No arbitrary commands. */
public final class TouchUserService extends Binder {
    private static final String SERVICE = "SemInputDeviceManagerService";
    private static final String SAMSUNG_DESCRIPTOR = "com.samsung.android.hardware.secinputdev.ISemInputDeviceManager";
    private static final int DESTROY = 16777115;
    private IBinder samsung;
    public TouchUserService() { attachInterface(null, TouchBinder.DESCRIPTOR); }

    @Override protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        // Shizuku's lifecycle transaction has no application interface token.
        if (code == DESTROY) { System.exit(0); return true; }
        if (code != TouchBinder.APPLY) return super.onTransact(code, data, reply, flags);
        data.enforceInterface(TouchBinder.DESCRIPTOR);
        long identity = Binder.clearCallingIdentity();
        int result = -1;
        String detail;
        try {
            result = apply();
            detail = "UID " + Process.myUid() + ": retorno " + result;
        } catch (Exception | LinkageError e) {
            samsung = null;
            detail = "UID " + Process.myUid() + ": " + e.getClass().getSimpleName() + ": " + e.getMessage();
            Log.e("S10FETouchFix", "Falha no UserService", e);
        } finally { Binder.restoreCallingIdentity(identity); }
        reply.writeNoException();
        reply.writeInt(result);
        reply.writeString(detail);
        return true;
    }

    private synchronized int apply() throws Exception {
        if (Process.myUid() != 2000) throw new IllegalStateException("Esperado UID shell 2000; inicie Shizuku por ADB");
        if (!TouchBinder.supported()) throw new IllegalStateException("Firmware não validado");
        if (samsung == null || !samsung.isBinderAlive()) {
            Class<?> serviceManager = Class.forName("android.os.ServiceManager");
            Method getService = serviceManager.getMethod("getService", String.class);
            IBinder raw = (IBinder) getService.invoke(null, SERVICE);
            if (raw == null) throw new IllegalStateException("Serviço Samsung não encontrado no processo shell");
            if (!SAMSUNG_DESCRIPTOR.equals(raw.getInterfaceDescriptor())) throw new IllegalStateException("Interface Samsung inesperada");
            samsung = raw;
        }
        Parcel data = Parcel.obtain(), reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(SAMSUNG_DESCRIPTOR);
            data.writeInt(1); data.writeInt(100);
            data.writeInt(1); data.writeInt(10);
            data.writeString("1");
            if (!samsung.transact(27, data, reply, 0)) throw new IllegalStateException("Transação Samsung não reconhecida");
            reply.readException();
            return reply.readInt();
        } finally { reply.recycle(); data.recycle(); }
    }
}
