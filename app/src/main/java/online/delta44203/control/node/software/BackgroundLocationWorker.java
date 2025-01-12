package online.delta44203.control.node.software;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.gms.tasks.OnSuccessListener;

import java.io.IOException;
import java.io.InputStream;

public class BackgroundLocationWorker extends Worker {
    public static String workName = "online.delta44203.control.node.BackgroundLocationWorker.work";
    public static String TAG = "Δ:control:node:location";

    private FusedLocationProviderClient locationClient;
    private SubjectAPI api;

    /**
     * @param appContext   The application {@link Context}
     * @param workerParams Parameters to setup the internal state of this worker
     */
    public BackgroundLocationWorker(@NonNull Context appContext, @NonNull WorkerParameters workerParams) throws ClientCertException {
        super(appContext, workerParams);
        locationClient = LocationServices.getFusedLocationProviderClient(appContext);
        this.api = new HTTPSubjectAPI(getApplicationContext(), workerParams.getInputData().getString("api-url"), workerParams.getInputData().getString("profile-id"));
    }

    private class Listener implements OnSuccessListener<Location> {
        @Override
        public void onSuccess(Location location) {
            if (location == null) {
                return;
            }
            try {
                api.updateLocation(location);
            } catch (IOException e) {
                Log.e(TAG,
                        String.format("failed to update location: %s", e.getMessage()));
            }
            Log.d(TAG,
                    String.format("Current Location = [lat : %f, lng : %f]",
                            location.getLatitude(),
                            location.getLongitude()));
        }
    }

    @Nullable
    @Override
    public Result doWork() {
        Log.d(TAG, "requested to do work.");

        if (ActivityCompat.checkSelfPermission(
                getApplicationContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "could not access coarse location :[");
            return Result.failure();
        }
        locationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY, new CancellationTokenSource().getToken()
        ).addOnSuccessListener(new Listener());
        return Result.success();
    }
}
