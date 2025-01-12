package online.delta44203.control.node.software;

import android.content.Context;
import android.location.Location;
import android.os.Build;
import android.util.Log;

import androidx.annotation.RequiresApi;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.HurlStack;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;

public class HTTPSubjectAPI implements SubjectAPI {
    private static String TAG = "delta:control:http-subject-api";
    private String apiURL;
    private RequestQueue queue;
    private String profileUUID;

    /// This will be used to add client certificates to requests.
    private SSLContext sslContext;

    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    public HTTPSubjectAPI(Context context, String api_url, String profileUUID) throws ClientCertException {
        apiURL = api_url;
        this.profileUUID = profileUUID;

        try {
            KeyStore keyStore = KeyStore.getInstance("PKCS12");
            keyStore.load(context.getResources().openRawResource(R.raw.app_debug_cert), "password".toCharArray());
            KeyManagerFactory kmf = KeyManagerFactory.getInstance("X509");
            kmf.init(keyStore, "password".toCharArray());
            KeyManager[] keyManagers = kmf.getKeyManagers();
            sslContext = SSLContext.getInstance("TLS");
            sslContext.init(keyManagers, null, null);
        } catch (Exception e) {
            throw new ClientCertException(e);
        }

        queue = Volley.newRequestQueue(context, new HurlStack(null, sslContext.getSocketFactory()));
    }

    /**
     * Sends the device location to the server.
     *
     * @param location The device location as returned by the location API.
     */
    @Override
    public void updateLocation(Location location) {
        String endpoint = String.format("%s/location", apiURL);
        JSONObject data = null;
        try {
            data = new JSONObject()
                    .put("profile", profileUUID)
                    .put("latitude", location.getLatitude())
                    .put("longitude", location.getLongitude())
                    .put("approx-time", location.getTime());
        } catch (JSONException e) {
            Log.e("update-location", "could not format JSON :[", e);
        }

        queue.add(new JsonObjectRequest(Request.Method.POST, endpoint, data, response -> {
            Log.e(TAG, String.format("update-location: response %s", response.toString()));
        }, error -> {
            Log.e(TAG, String.format("update-location: error %s", error.getMessage()));
        }));
    }
}
