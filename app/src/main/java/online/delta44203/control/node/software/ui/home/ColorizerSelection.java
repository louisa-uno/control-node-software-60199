package online.delta44203.control.node.software.ui.home;

public enum ColorizerSelection {
    Green((byte)0),
    Purple((byte) 1),
    Red((byte) 2),
    Rainbow((byte) 3);

    public final byte id;

    ColorizerSelection(byte id) {
        this.id = id;
    }
}
