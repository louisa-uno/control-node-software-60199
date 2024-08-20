package online.delta44203.control.node.software.ui.home;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class HomeViewModel extends ViewModel {

    private final MutableLiveData<String> mText;

    public HomeViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("beep! Δ Control Node Accessory has been initialized. :]");
    }

    public LiveData<String> getText() {
        return mText;
    }
}