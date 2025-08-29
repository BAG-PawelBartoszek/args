package de.brockhausag.codingdojo;

public class ArgsException extends RuntimeException {
    public enum ErrorCode {
        MALFORMED_SCHEMA,
        UNEXPECTED_ARGUMENT,
        DUPLICATE_FLAG,
        MISSING_VALUE,
        UNEXPECTED_VALUE,
        INVALID_INTEGER,
        INVALID_LIST,
        VALUE_WITHOUT_FLAG
    }

    private final ErrorCode code;
    private final Character flag;

    public ArgsException(ErrorCode code, Character flag, String message) {
        super(message);
        this.code = code;
        this.flag = flag;
    }

    public ErrorCode getCode() {
        return code;
    }

    public Character getFlag() {
        return flag;
    }
}
