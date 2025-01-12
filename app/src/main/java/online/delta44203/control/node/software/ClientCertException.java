package online.delta44203.control.node.software;

import androidx.annotation.Nullable;

public class ClientCertException extends Exception {
    public Exception cause;

    public ClientCertException(Exception cause) {
        this.cause = cause;
    }

    @Nullable
    @Override
    public Exception getCause() {
        return cause;
    }
}
