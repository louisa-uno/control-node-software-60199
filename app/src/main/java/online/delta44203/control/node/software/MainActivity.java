package online.delta44203.control.node.software;

import static android.content.pm.PackageManager.PERMISSION_GRANTED;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.google.android.gms.location.LocationServices;

import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import online.delta44203.control.node.software.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    // TODO: The following fields are hardcoded data that should be filled in by a form.
    private static final String API_URL = "https://prototype-of.control.44203.online";
    private static final String PROFILE = "73b8ef77-1eba-4c2f-b346-09fb837e1094";

    private static final String TAG = "Δ:control:node";
    private ActivityMainBinding binding;
    private FusedLocationProviderClient locationClient;
    private WorkManager workManager;

    private AudioInputWorker audioInputWorker;

    private Handler foregroundLocationUpdaterHandler = new Handler(Looper.getMainLooper());
    private Runnable foregroundLocationUpdater;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Set up the looping controls.
        // obtainBackgroundLocationPermission(this::startBackgroundLocationWorker);
        // audioInputWorker = new AudioInputWorker(this);

        BottomNavigationView navView = findViewById(R.id.nav_view);
        // Passing each menu ID as a set of Ids because each
        // menu should be considered as top level destinations.
        AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder(
                R.id.navigation_home, R.id.navigation_dashboard, R.id.navigation_notifications)
                .build();
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(binding.navView, navController);
    }

    private void obtainBackgroundLocationPermission(Consumer<Boolean> callback) {
        if (hasBackgroundLocationPermission()) {
            Log.d(TAG, "it has been granted background location permission :]");
            callback.accept(true);
            return;
        }

        if (shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            // TODO! Display something informative here and when the user agrees, execute the lines below.
            Log.e(TAG, "it currently does not know how to explain its location permissions. :[");
        }

        Log.d(TAG, "it shall now request permissions.");
        String[] permissions = getPermissionsForBackgroundLocation();

        ActivityResultLauncher<String[]> requestPermissionLauncher =
                registerForActivityResult(new RequestMultiplePermissions(), isGranted -> {
                    Log.d(TAG, String.format(
                            "permission request has resulted in: background location %b; fine location %b; coarse location %b.",
                            isGranted.get(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                            isGranted.get(Manifest.permission.ACCESS_FINE_LOCATION),
                            isGranted.get(Manifest.permission.ACCESS_COARSE_LOCATION)));
                    callback.accept(hasBackgroundLocationPermission());
                });
        requestPermissionLauncher.launch(permissions);
    }

    /**
     * @return An array of permissions needed to get access to the device's location in the background.
     */
    private static String[] getPermissionsForBackgroundLocation() {
        String[] permissions;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissions = new String[]{
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION};
        } else {
            permissions = new String[]{
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION};
        }
        return permissions;
    }

    /**
     * @return Does this activity have access to the device's location in the background?
     */
    private boolean hasBackgroundLocationPermission() {
        if (!hasLocationPermission()) {
            return false;
        }

        return (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
                || (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PERMISSION_GRANTED);

    }

    /**
     * @return Does this activity have access to the device location, either coarse or fine?
     */
    private boolean hasLocationPermission() {
        return (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PERMISSION_GRANTED);

    }

    @SuppressLint("MissingPermission")
    // Should be called only if location permission has been granted.
    private void startBackgroundLocationWorker(Boolean success) {
        if (!success) {
            // TODO: display something informative here.
            Log.e(TAG, "it has not been granted background location permissions; cannot determine position :[");
            return;
        }
        locationClient = LocationServices.getFusedLocationProviderClient(this);

        HTTPSubjectAPI subjectAPI;
        try {
            subjectAPI = new HTTPSubjectAPI(this, API_URL, PROFILE);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        locationClient.getLastLocation().addOnSuccessListener(this, subjectAPI::updateLocation);

        workManager = WorkManager.getInstance(this);
        workManager.enqueueUniquePeriodicWork(
                BackgroundLocationWorker.workName,
                ExistingPeriodicWorkPolicy.KEEP,
                new PeriodicWorkRequest.Builder(
                        BackgroundLocationWorker.class,
                        15,
                        TimeUnit.MINUTES).setInputData(new Data.Builder()
                        .putString("api-url", API_URL)
                        .putString("profile-id", PROFILE)
                        .build()).build());
        Log.d(TAG, "location work scheduled.");

        foregroundLocationUpdater = new Runnable() {
            @Override
            public void run() {
                locationClient.getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY, new CancellationTokenSource().getToken()
                ).addOnSuccessListener(new OnSuccessListener<Location>() {
                    @Override
                    public void onSuccess(Location location) {
                        if (location != null) {
                            subjectAPI.updateLocation(location);
                        }
                    }
                });
                foregroundLocationUpdaterHandler.postDelayed(this, 60*1000);
            }
        };

        foregroundLocationUpdater.run();
    }
}
