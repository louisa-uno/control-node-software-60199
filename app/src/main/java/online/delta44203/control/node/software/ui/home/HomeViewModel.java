package online.delta44203.control.node.software.ui.home;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class HomeViewModel extends ViewModel {

    private final MutableLiveData<String> mText;
    private final MutableLiveData<Boolean> scanning;
    private final MutableLiveData<Boolean> visorConnected;

    public HomeViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("beep! Δ Control Node Accessory has been initialized. :]");

        scanning = new MutableLiveData<>();
        scanning.setValue(false);

        visorConnected = new MutableLiveData<>();
        visorConnected.setValue(false);
    }

    public LiveData<Boolean> getVisorConnected() { return visorConnected; }
    public void postVisorConnected(boolean value) { visorConnected.postValue(value); }

    public LiveData<Boolean> getScanning() { return scanning; }
    public void postScanning(boolean value) { scanning.postValue(value); }

    public LiveData<String> getText() {
        return mText;
    }
    public void postText(String value) {
        mText.postValue(value);
    }
}