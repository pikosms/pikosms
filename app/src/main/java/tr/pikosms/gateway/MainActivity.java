package tr.pikosms.gateway;
import android.app.*; import android.os.*; import javax.net.ssl.*;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory; import android.content.*; import android.net.Uri; import android.graphics.Color; import android.widget.*; import android.view.*; import org.json.*; import java.net.*; import java.io.*; import java.nio.charset.StandardCharsets;
public class MainActivity extends Activity {
 private HttpsURLConnection secureConnection(String address)
        throws Exception {

    URL endpoint = new URL(address);

    if (!"https".equalsIgnoreCase(endpoint.getProtocol())
            || !"sms.artbaski.com.tr".equalsIgnoreCase(endpoint.getHost())) {
        throw new IOException("Gecersiz sunucu adresi");
    }

    CertificateFactory cf =
        CertificateFactory.getInstance("X.509");

    Certificate ca;

    try (InputStream in = getResources()
            .openRawResource(R.raw.isrg_root_x1)) {
        ca = cf.generateCertificate(in);
    }

    KeyStore ks = KeyStore.getInstance(
        KeyStore.getDefaultType());

    ks.load(null, null);
    ks.setCertificateEntry("isrg_root_x1", ca);

    TrustManagerFactory tmf =
        TrustManagerFactory.getInstance(
            TrustManagerFactory.getDefaultAlgorithm());

    tmf.init(ks);

    SSLContext ssl = SSLContext.getInstance("TLS");
    ssl.init(null, tmf.getTrustManagers(), null);

    HttpsURLConnection connection =
        (HttpsURLConnection) endpoint.openConnection();

    connection.setSSLSocketFactory(
        ssl.getSocketFactory());

    connection.setInstanceFollowRedirects(false);

    return connection;
}
 EditText url,token; TextView status,details; Button fetch,send,finish; JSONObject job; boolean opened=false; int purple=0xff7047eb;
 @Override public void onCreate(Bundle b){super.onCreate(b); LinearLayout l=new LinearLayout(this); l.setOrientation(1); l.setPadding(32,48,32,32); l.setBackgroundColor(0xfff5f3ff); ScrollView s=new ScrollView(this); s.addView(l); setContentView(s);
 TextView title=new TextView(this); title.setText("PikoSMS Gateway"); title.setTextSize(30); title.setTextColor(purple); l.addView(title);
 url=new EditText(this); url.setSingleLine(); url.setText("https://sms.artbaski.com.tr/piko_gateway.php"); l.addView(url); token=new EditText(this); token.setHint("Cihaz tokeni"); token.setInputType(129); l.addView(token);
 status=new TextView(this); status.setText("Hazır • Manuel onaylı SMS"); l.addView(status); fetch=button(l,"Sıradaki SMS görevini al",()->request("claim",null)); details=new TextView(this); details.setTextSize(18); l.addView(details); send=button(l,"SMS uygulamasında aç",()->{if(job==null)return; try{Intent i=new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:"+job.getString("to"))); i.putExtra("sms_body",job.getString("message")); startActivity(i); opened=true; send.setEnabled(false); finish.setEnabled(true);}catch(Exception e){status.setText(e.toString());}}); finish=button(l,"Görevi kapat (teslimat doğrulanmadı)",()->request("close",job)); send.setEnabled(false); finish.setEnabled(false);
 }
 Button button(LinearLayout l,String text,Runnable r){Button b=new Button(this); b.setText(text); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(purple)); b.setTextColor(Color.WHITE); l.addView(b); b.setOnClickListener(v->r.run()); return b;}
 void request(String action,JSONObject j){String base=url.getText().toString().trim(), key=token.getText().toString().trim(); if(!base.startsWith("https://")||key.isEmpty()){status.setText("HTTPS adresi ve token gerekli");return;} fetch.setEnabled(false); finish.setEnabled(false); new Thread(()->{try{HttpsURLConnection c=secureConnection(base+"?action="+action); c.setInstanceFollowRedirects(false); c.setConnectTimeout(10000); c.setReadTimeout(15000); c.setRequestMethod("POST"); c.setRequestProperty("Authorization",key); c.setRequestProperty("Content-Type","application/json"); c.setDoOutput(true); JSONObject body=new JSONObject(); if(j!=null)body.put("id",j.getString("id")); try(OutputStream o=c.getOutputStream()){o.write(body.toString().getBytes(StandardCharsets.UTF_8));} if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode()); ByteArrayOutputStream out=new ByteArrayOutputStream(); try(InputStream in=c.getInputStream()){byte[] buf=new byte[4096]; int n; while((n=in.read(buf))!=-1)out.write(buf,0,n);} JSONObject res=new JSONObject(out.toString("UTF-8")); c.disconnect(); runOnUiThread(()->{if(action.equals("close")){job=null;opened=false;details.setText("");status.setText("Görev kapatıldı");}else{job=res.optJSONObject("job");opened=false;details.setText(job==null?"":job.optString("to")+"\n\n"+job.optString("message"));status.setText(job==null?"Bekleyen görev yok":"Görevi kontrol et ve SMS uygulamasında gönder");}fetch.setEnabled(job==null);send.setEnabled(job!=null&&!opened);finish.setEnabled(job!=null&&opened);});}catch(Exception e){runOnUiThread(()->{status.setText("Bağlantı hatası: "+e.getMessage());fetch.setEnabled(job==null);finish.setEnabled(job!=null&&opened);});}}).start();}
}
