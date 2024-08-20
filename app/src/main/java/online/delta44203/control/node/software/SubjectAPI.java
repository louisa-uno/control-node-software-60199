package online.delta44203.control.node.software;

import android.location.Location;

import java.io.IOException;
import java.net.ProtocolException;

/**
 * Interface for implementations of the control subject API.
 *
 * This is used to communicate with the control server and send and receive information about the subject that holds the control node accessory.
 */
public interface SubjectAPI {
    /** Send the current location of the subject to the control server. */
    void updateLocation(Location location) throws IOException;
}
