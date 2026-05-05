package armmel.MyTel;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

public class MainActivity extends Activity {

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);

    TextView tv = new TextView(this);
    tv.setText(getLocalIp());
    tv.setTextSize(22);
    requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1001);
    setContentView(tv);
    Intent i = new Intent(this, SService.class);
    startForegroundService(i);
  }

  public static String getLocalIp() {
    try {
      for (Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
          en.hasMoreElements(); ) {
        NetworkInterface intf = en.nextElement();

        for (Enumeration<InetAddress> enumIpAddr = intf.getInetAddresses();
            enumIpAddr.hasMoreElements(); ) {
          InetAddress addr = enumIpAddr.nextElement();

          if (!addr.isLoopbackAddress() && addr instanceof Inet4Address) {
            return addr.getHostAddress();
          }
        }
      }
    } catch (Exception ex) {
      ex.printStackTrace();
    }
    return "0.0.0.0";
  }
}
