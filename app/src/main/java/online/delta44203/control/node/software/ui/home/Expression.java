package online.delta44203.control.node.software.ui.home;

public enum Expression {
    // TODO: should be loaded from common code somehow.

    // These are ordered according to the preferences of ∆-44203, providing simple access to preferred expressions.

    BOOT2((byte) 1, (byte) 6),
    BOOT((byte) 1, (byte) 4),
    CARBO((byte) 0, (byte) 14),
    DOLLCODE_44203((byte) 0, (byte) 13),
    HAPPY((byte) 0, (byte) 1),
    WINKING((byte) 1, (byte) 1),
    EYES_OPEN((byte) 0, (byte) 0),
    WINK((byte) 0, (byte) 2),
    ANGLE_EYES((byte) 0, (byte) 3),
    BLUSH((byte) 0, (byte) 4),
    W((byte) 0, (byte) 11),
    EEPY((byte) 0, (byte) 10),
    QUESTION((byte) 0, (byte) 8),
    CONCERNED((byte) 0, (byte) 9),
    ANGRY((byte) 0, (byte) 7),
    ERROR((byte) 0, (byte) 12),
    SOLVER((byte) 0, (byte) 5),
    SOLVER_ANGRY((byte) 0, (byte) 6),
    BUBBLESORT((byte) 1, (byte) 2),
    QUICKSORT((byte) 1, (byte) 3),
    AWAWAWA((byte) 1, (byte) 0),
    BAD_APPLE((byte) 1, (byte) 5),
    GEIGER_COUNTER((byte) 1, (byte) 7),
    SPIRAL((byte) 1, (byte) 8),
    BRIGHT((byte) 1, (byte) 9);

    public final byte type;
    public final byte code;

    Expression(byte type, byte code) {
        this.type = type;
        this.code = code;
    }
}

