package armmel.MyTel;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.IBinder;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.UnrecoverableKeyException;
import java.security.cert.CertificateException;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLServerSocketFactory;

public class SService extends Service {
  private static final String TAG = "MyTel - SService";
  private Server server;

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {

    startForeground(1, createNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);

    try {
      Log.d(TAG, "create server");
      server = new Server(this, 8443, getExternalFilesDir(null));
      Log.d(TAG, "setup tls");

      server.makeSecure(makeSSLSocketFactory(), null);
      Log.d(TAG, "end setup tls");
    } catch (Exception e) {
      e.printStackTrace();
    }
    if (!server.isAlive()) {
      Log.d(TAG, "server not alive");
      new Thread(
              () -> {
                try {

                  Log.d(TAG, "start server");
                  server.start(0, false);
                  Log.d(TAG, "end server");
                } catch (Exception e) {
                  e.printStackTrace();
                }
              })
          .start();
    }
    return START_STICKY;
  }

  private Notification createNotification() {

    createChannel();

    Notification.Builder builder;

    builder = new Notification.Builder(this, "server_channel");

    return builder
        .setContentTitle("Server Running")
        .setContentText("HTTP file server active")
        .setSmallIcon(android.R.drawable.stat_sys_upload)
        .setOngoing(true)
        .build();
  }

  private void createChannel() {
    NotificationChannel channel =
        new NotificationChannel(
            "server_channel", "HTTP Server", NotificationManager.IMPORTANCE_LOW);

    NotificationManager manager = getSystemService(NotificationManager.class);
    manager.createNotificationChannel(channel);
  }

  @Override
  public void onDestroy() {
    if (server != null) {
      server.stop();
    }
    super.onDestroy();
  }

  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  private SSLServerSocketFactory makeSSLSocketFactory()
      throws KeyStoreException,
          IOException,
          NoSuchAlgorithmException,
          CertificateException,
          UnrecoverableKeyException,
          KeyManagementException {

    KeyStore keystore = KeyStore.getInstance("PKCS12"); // or "JKS"

    InputStream is = getAssets().open("keystore.p12");

    keystore.load(is, "12345678".toCharArray());

    KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
    kmf.init(keystore, "12345678".toCharArray());

    SSLContext sslContext = SSLContext.getInstance("TLS");
    sslContext.init(kmf.getKeyManagers(), null, null);

    return sslContext.getServerSocketFactory();
  }
}
