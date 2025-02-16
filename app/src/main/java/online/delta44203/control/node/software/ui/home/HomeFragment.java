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
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.ParcelUuid;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import online.delta44203.control.node.software.databinding.FragmentHomeBinding;

public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private Map<Expression, Button> expressionButtons = new HashMap<>();
    private HomeViewModel homeViewModel;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        homeViewModel.getVisorConnected().observe(getViewLifecycleOwner(), this::setVisorControlEnabled);
        homeViewModel.getScanning().observe(getViewLifecycleOwner(), this::setScanningSpinner);

        binding = FragmentHomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        binding.visorScanButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                obtainBluetoothPermission(HomeFragment.this::startBluetoothScan);
            }
        });

        binding.brightnessControl.setMax(32);
        binding.brightnessControl.setProgress(16);
        binding.brightnessControl.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int i, boolean b) {
                setBrightness(i);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        binding.displayText.addTextChangedListener(new TextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void afterTextChanged(Editable editable) {
                setDisplayText(binding.displayText.getText().toString());

            }
        });

        // Programmatically add options for each expression.
        ArrayList<String> expressionOptions = new ArrayList<>();
        for (Expression expression : Expression.values()) {
            expressionOptions.add(expression.toString());
        }
        NumberPicker expressionPicker = binding.expressionPicker;
        expressionPicker.setMinValue(0);
        expressionPicker.setMaxValue(expressionOptions.size() - 1);
        expressionPicker.setDisplayedValues(expressionOptions.toArray(new String[0]));
        expressionPicker.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker numberPicker, int oldIndex, int newIndex) {
                Expression expr = Expression.values()[newIndex];
                setDisplayExpression(expr.type, expr.code);
            }
        });

        // And for every background color.
        ArrayList<String> backgroundOptions = new ArrayList<>();
        for (AuraColor color : AuraColor.values()) {
            backgroundOptions.add(color.toString());
        }
        NumberPicker backgroundPicker = binding.backgroundPicker;
        backgroundPicker.setMinValue(0);
        backgroundPicker.setMaxValue(backgroundOptions.size() - 1);
        backgroundPicker.setDisplayedValues(backgroundOptions.toArray(new String[0]));
        backgroundPicker.setOnValueChangedListener(new NumberPicker.OnValueChangeListener() {
            @Override
            public void onValueChange(NumberPicker numberPicker, int oldIndex, int newIndex) {
                AuraColor color = AuraColor.values()[newIndex];
                setDisplayBackground(color.id);
            }
        });

        binding.colorSelection.setAdapter(new ArrayAdapter(
                getContext(),
                android.R.layout.simple_spinner_item,
                ColorizerSelection.values()));
        binding.colorSelection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long id) {
                ColorizerSelection color = (ColorizerSelection) adapterView.getItemAtPosition(pos);
                setDisplayColor(color.id);
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) { }
        });

        setVisorControlEnabled(false);

        final TextView textView = binding.textHome;
        homeViewModel.getText().observe(getViewLifecycleOwner(), textView::setText);
        return root;
    }

    private void setVisorControlEnabled(boolean enable) {
        for (Button button : expressionButtons.values()) {
            button.setEnabled(enable);
        }
        binding.brightnessControl.setEnabled(enable);
        binding.displayText.setEnabled(enable);
        binding.colorSelection.setEnabled(enable);
        binding.backgroundPicker.setEnabled(enable);
        binding.expressionPicker.setEnabled(enable);
    }

    private void setScanningSpinner(boolean scanning) {
        if (scanning) {
            binding.scanIndicator.setVisibility(View.VISIBLE);
        } else {
            binding.scanIndicator.setVisibility(View.INVISIBLE);
        }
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
    private void setDisplayExpression(byte type, byte code) {
        if (display == null) {
            Log.w(TAG, "could not set expression: characteristic not available.");
            return;
        }
        Log.d(TAG, String.format("displaying expression %d", code));

        byte[] message = new byte[]{type, code};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(display, message, WRITE_TYPE_DEFAULT);
        } else {
            display.setValue(message);
            gatt.writeCharacteristic(display);
        }
    }
    @SuppressLint("MissingPermission")
    private void setDisplayAnimation(byte code) {
        if (display == null) {
            Log.w(TAG, "could not set animation: characteristic not available.");
            return;
        }
        Log.d(TAG, String.format("displaying animation %d", code));

        byte[] message = new byte[]{1, code};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(display, message, WRITE_TYPE_DEFAULT);
        } else {
            display.setValue(message);
            gatt.writeCharacteristic(display);
        }
    }
    @SuppressLint("MissingPermission")
    private void setDisplayText(String text) {
        if (display == null) {
            Log.w(TAG, "could not set text: characteristic not available.");
            return;
        }
        Log.d(TAG, String.format("displaying text %s", text));

        ByteArrayOutputStream message = new ByteArrayOutputStream();
        message.write((byte)2);
        message.write((byte)0);
        try {
            message.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Log.e(TAG, String.format("could not set text: I/O exception %s.", e.getLocalizedMessage()));
            return;
        }
        Log.d(TAG, String.format("display message: %s", Arrays.toString(message.toByteArray())));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(display, message.toByteArray(), WRITE_TYPE_DEFAULT);
        } else {
            display.setValue(message.toByteArray());
            gatt.writeCharacteristic(display);
        }
    }
    @SuppressLint("MissingPermission")
    private void setDisplayColor(byte code) {
        if (display == null) {
            Log.w(TAG, "could not set color: characteristic not available.");
            return;
        }
        Log.d(TAG, String.format("displaying color %d", code));

        byte[] message = new byte[]{3, code};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(display, message, WRITE_TYPE_DEFAULT);
        } else {
            display.setValue(message);
            gatt.writeCharacteristic(display);
        }
    }
    @SuppressLint("MissingPermission")
    private void setDisplayBackground(byte code) {
        if (display == null) {
            Log.w(TAG, "could not set background: characteristic not available.");
            return;
        }
        Log.d(TAG, String.format("displaying aura %d", code));

        byte[] message = new byte[]{4, code};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(display, message, WRITE_TYPE_DEFAULT);
        } else {
            display.setValue(message);
            gatt.writeCharacteristic(display);
        }
    }
    @SuppressLint("MissingPermission")
    private void setBrightness(int value) {
        if (brightness == null) {
            Log.w(TAG, "could not set brightness: characteristic not available.");
            return;
        }
        if (value < 0 || value > 32) {
            Log.w(TAG, "could not set brightness: value ut of range.");
            return;
        }
        Log.d(TAG, String.format("setting display brightness %d", value));

        byte[] message = new byte[]{(byte)value};
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(brightness, message, WRITE_TYPE_DEFAULT);
        } else {
            display.setValue(message);
            gatt.writeCharacteristic(brightness);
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
                    homeViewModel.postVisorConnected(true);
                    updateLastKnownAddress(device.getAddress());

                    homeViewModel.postText(String.format("controlling visor %s (%s)", device.getName(), device.getAddress()));

                    // Conserve battery by stopping the scan.
                    homeViewModel.postScanning(false);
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

    /**
     * Set the last known address for the visor's Bluetooth interface.
     */
    private void updateLastKnownAddress(String address) {
        SharedPreferences sharedPref = getActivity().getPreferences(Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPref.edit();
        editor.putString("visor:bluetooth:last-known-address", address);
        editor.apply();
        Log.d(TAG, String.format("bluetooth: will reattempt connecting to %s next time.", address));
    }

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

        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();

        // Attempt to connect to most recently connected-to address.
        SharedPreferences sharedPref = getActivity().getPreferences(Context.MODE_PRIVATE);
        String savedAddress = sharedPref.getString("visor:bluetooth:last-known-address", null);
        if (savedAddress != null) {
            Log.d(TAG, String.format("bluetooth: attempting to reconnect to %s", savedAddress));
            BluetoothDevice device = adapter.getRemoteDevice(savedAddress);
            device.connectGatt(getActivity(), false, gattCallback);
        }

        // Attempt to scan through the already paired devices.
        for (BluetoothDevice device : adapter.getBondedDevices()) {
            device.connectGatt(getActivity(), false, gattCallback);
        }

        // Also scan for currently broadcasting devices.
        List<ScanFilter> filters = new ArrayList<>();
        filters.add(new ScanFilter.Builder().setServiceUuid(new ParcelUuid(visorServiceUUID)).build());
        ScanSettings settings = new ScanSettings.Builder().build();
        bluetoothLeScanner = adapter.getBluetoothLeScanner();
        handler = new Handler();

        if (bluetoothLeScanner == null) {
            Log.e(TAG, "bluetooth scan cancelled: no scanner available.");
            return;
        }

        if (!scanning) {
            // Stops scanning after a predefined scan period.
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    Log.d(TAG, "bluetooth scan has been stopped.");
                    homeViewModel.postScanning(false);
                    bluetoothLeScanner.stopScan(leScanCallback);
                }
            }, SCAN_PERIOD);

            homeViewModel.postScanning(true);
            bluetoothLeScanner.startScan(filters, settings, leScanCallback);
        } else {
            homeViewModel.postScanning(false);
            bluetoothLeScanner.stopScan(leScanCallback);
        }
    }
}