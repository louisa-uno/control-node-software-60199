package online.delta44203.control.node.software.ui.home;

public enum Expression {
    // TODO: should be loaded from common code somehow.
    EYES_OPEN((byte) 0),
    HAPPY((byte) 1),
    WINK((byte) 2),
    ANGLE_EYES((byte) 3),
    BLUSH((byte) 4),
    SOLVER((byte) 5),
    SOLVER_ANGRY((byte) 6),
    ANGRY((byte) 7),
    QUESTION((byte) 8),
    CONCERNED((byte) 9),
    EEPY((byte) 10),
    W((byte) 11),
    ERROR((byte) 12),
    DOLLCODE_44203((byte) 13),
    CARBO((byte) 14);

    public final byte code;

    Expression(byte code) { this.code = code; }
}
