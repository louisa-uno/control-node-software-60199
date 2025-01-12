package online.delta44203.control.node.software.ui.home;

public enum Expression {
    // TODO: should be loaded from common code somehow.
    EYES_OPEN((byte) 0, (byte) 0),
    HAPPY((byte) 0, (byte) 1),
    WINK((byte) 0, (byte) 2),
    ANGLE_EYES((byte) 0, (byte) 3),
    BLUSH((byte) 0, (byte) 4),
    SOLVER((byte) 0, (byte) 5),
    SOLVER_ANGRY((byte) 0, (byte) 6),
    ANGRY((byte) 0, (byte) 7),
    QUESTION((byte) 0, (byte) 8),
    CONCERNED((byte) 0, (byte) 9),
    EEPY((byte) 0, (byte) 10),
    W((byte) 0, (byte) 11),
    ERROR((byte) 0, (byte) 12),
    DOLLCODE_44203((byte) 0, (byte) 13),
    CARBO((byte) 0, (byte) 14),

    AWAWAWA((byte) 1, (byte) 0),
    WINKING((byte) 1, (byte) 1),
    BUBBLESORT((byte) 1, (byte) 2),
    QUICKSORT((byte) 1, (byte) 3),
    BOOT((byte) 1, (byte) 4);

    public final byte type;
    public final byte code;

    Expression(byte type, byte code) {
        this.type = type;
        this.code = code;
    }
}

