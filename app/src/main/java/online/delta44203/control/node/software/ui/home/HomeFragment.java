package online.delta44203.control.node.software.ui.home;

import static android.bluetooth.BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT;
import static android.content.pm.PackageManager.PERMISSION_GRANTED;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.ParcelUuid;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.UUID;
import java.util.function.Consumer;

import online.delta44203.control.node.software.MainActivity;
import online.delta44203.control.node.software.databinding.FragmentHomeBinding;

public class HomeFragment extends Fragment {
    // TODO: should be loaded from common code somehow.
    public static final byte EYES_OPEN = 0;
    public static final byte HAPPY = 1;
    public static final byte WINK = 2;
    public static final byte ANGLE_EYES = 3;
    public static final byte BLUSH = 4;
    public static final byte SOLVER = 5;
    public static final byte SOLVER_ANGRY = 6;
    public static final byte ANGRY = 7;
    public static final byte QUESTION = 8;
    public static final byte CONCERNED = 9;
    public static final byte EEPY = 10;
    public static final byte W = 11;
    public static final byte ERROR = 12;
    public static final byte DOLLCODE_44203 = 13;
    public static final byte CARBO = 14;

    private FragmentHomeBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        HomeViewModel homeViewModel =
                new ViewModelProvider(this).get(HomeViewModel.class);

        binding = FragmentHomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        binding.visorScanButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                obtainBluetoothPermission(HomeFragment.this::startBluetoothScan);
            }
        });

        binding.displayEyesOpen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                setDisplayExpression(EYES_OPEN);
            }
        });
        binding.displayHappy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                setDisplayExpression(HAPPY);
            }
        });

        final TextView textView = binding.textHome;
        homeViewModel.getText().observe(getViewLifecycleOwner(), textView::setText);
        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // Code for Bluetooth Low Energy.
    private static final String TAG = "Δ:control:node:visor";
    private static final UUID visorServiceUUID = UUID.fromString("3dde6590-6f5f-4539-856c-e7a642ed6f25");
    private static final UUID brightnessCharacteristicUUID = UUID.fromString("ce29c55e-46ae-425f-8019-4566291d9d27");
    private static final UUID displayCharacteristicUUID = UUID.fromString("46547e03-79d8-4cce-b828-96d8d78f7d48");

    // Stops scanning after 10 seconds.
    private static final long SCAN_PERIOD = 10000;

    private BluetoothLeScanner bluetoothLeScanner;
    private boolean scanning;
    private Handler handler;

    // Set to non-null once the bluetooth pairing successfully completes.
    private BluetoothGatt gatt;
    private BluetoothGattCharacteristic brightness;
    private BluetoothGattCharacteristic display;

    @SuppressLint("MissingPermission")
    private void setDisplayExpression(byte code) {
        if (display == null) {
            Log.w(TAG, "could not set expression: characteristic not available.");
            return;
        }
        Log.d(TAG, String.format("displaying expression %d", code));

        byte[] message = new byte[]{0, code};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Log.d(TAG, String.format("using writeCharacteristic(display, message, WRITE_TYPE_DEFAULT)"));
            gatt.writeCharacteristic(display, message, WRITE_TYPE_DEFAULT);
        } else {
            Log.d(TAG, String.format("using writeCharacteristic(display)"));
            display.setValue(message);
            gatt.writeCharacteristic(display);
        }
    }

    private BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int status, int newState) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                Log.d(TAG, String.format("connected to GATT server '%s' (%s)", gatt.getDevice().getName(), gatt.getDevice().getAddress()));
                gatt.discoverServices();
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                Log.d(TAG, String.format("disconnected from GATT server '%s' (%s)", gatt.getDevice().getName(), gatt.getDevice().getAddress()));
            }
        }

        @SuppressLint("MissingPermission")
        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                BluetoothGattService service = gatt.getService(visorServiceUUID);
                if (service != null) {
                    BluetoothDevice device = gatt.getDevice();
                    Log.d(TAG, String.format("GATT server '%s' (%s) has visor service; bond state %d.", device.getName(), device.getAddress(), device.getBondState()));

                    // This device appears suitable for use, so bond to it.
                    if (device.getBondState() != BluetoothDevice.BOND_BONDED) {
                        device.createBond();
                    }
                    HomeFragment.this.gatt = gatt;
                    brightness = service.getCharacteristic(brightnessCharacteristicUUID);
                    display = service.getCharacteristic(displayCharacteristicUUID);

                    // Conserve battery by stopping the scan.
                    bluetoothLeScanner.stopScan(leScanCallback);
                }
            } else {
                Log.w(TAG, "onServicesDiscovered received: " + status);
            }
        }

        @Override
        public void onCharacteristicWrite(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic, int status) {
            super.onCharacteristicWrite(gatt, characteristic, status);
            Log.i(TAG , String.format("characteristic written(%d): %s", status, characteristic.getUuid()));
        }
    };

    private ScanCallback leScanCallback =
            new ScanCallback() {
                @SuppressLint("MissingPermission")
                @Override
                public void onScanResult(int callbackType, ScanResult result) {
                    super.onScanResult(callbackType, result);
                    Log.i(TAG , String.format("BLE scan result: %d %s", callbackType, result.toString()));
                    BluetoothDevice device = result.getDevice();
                    if (device != null) {
                        device.connectGatt(getActivity(), false, gattCallback);
                    }
                }
            };

    /**
     * @return Does this activity have access to the device's location in the background?
     */
    private boolean hasBluetoothPermission() {
        return (ContextCompat.checkSelfPermission(getActivity(), Manifest.permission.BLUETOOTH_CONNECT) == PERMISSION_GRANTED)
                && (ContextCompat.checkSelfPermission(getActivity(), Manifest.permission.BLUETOOTH_SCAN) == PERMISSION_GRANTED);
    }

    /**
     * @return An array of permissions needed to get access to the visor over Bluetooth.
     */
    private static String[] getPermissionsForBluetooth() {
        return new String[]{
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN};
    }


    private void obtainBluetoothPermission(Consumer<Boolean> callback) {
        if (hasBluetoothPermission()) {
            Log.d(TAG, "it has been granted bluetooth permission :]");
            callback.accept(true);
            return;
        }

        if (shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT)) {
            // TODO! Display something informative here and when the user agrees, execute the lines below.
            Log.e(TAG, "it currently does not know how to explain its location permissions. :[");
        }

        Log.d(TAG, "it shall now request permissions.");
        String[] permissions = getPermissionsForBluetooth();

        ActivityResultLauncher<String[]> requestPermissionLauncher =
                registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), isGranted -> {
                    Log.d(TAG, String.format(
                            "permission request has resulted in: bluetooth connect %b; bluetooth scan %b.",
                            isGranted.get(Manifest.permission.BLUETOOTH_CONNECT),
                            isGranted.get(Manifest.permission.BLUETOOTH_SCAN)));
                    callback.accept(hasBluetoothPermission());
                });
        requestPermissionLauncher.launch(permissions);

    }

    @SuppressLint("MissingPermission") // Should be called only if bluetooth permission has been granted.
    private void startBluetoothScan(boolean success) {
        if (!success) {
            // TODO: display something informative here.
            Log.e(TAG, "it has not been granted bluetooth permissions; cannot connect to visor :[");
            return;
        }

        List<ScanFilter> filters = new ArrayList<>();
        filters.add(new ScanFilter.Builder().setServiceUuid(new ParcelUuid(visorServiceUUID)).build());
        ScanSettings settings = new ScanSettings.Builder().build();
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        bluetoothLeScanner = adapter.getBluetoothLeScanner();
        handler = new Handler();

        if (!scanning) {
            // Stops scanning after a predefined scan period.
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    Log.d(TAG, "bluetooth scan has been stopped.");
                    scanning = false;
                    bluetoothLeScanner.stopScan(leScanCallback);
                }
            }, SCAN_PERIOD);

            scanning = true;
            bluetoothLeScanner.startScan(filters, settings, leScanCallback);
        } else {
            scanning = false;
            bluetoothLeScanner.stopScan(leScanCallback);
        }
    }
}