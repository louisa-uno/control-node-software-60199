package online.delta44203.control.node.software;

import android.content.Context;
import android.location.Location;
import android.util.JsonWriter;
import android.util.Log;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.ProtocolException;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class HTTPSubjectAPI implements SubjectAPI {
    private static String TAG = "delta:control:http-subject-api";
    private String apiURL;
    private RequestQueue queue;

    public HTTPSubjectAPI(Context context, String api_url) {
        apiURL = api_url;
        queue = Volley.newRequestQueue(context);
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
