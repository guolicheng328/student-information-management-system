package com.sims.service;

/** Business validation identifies a field without depending on Swing. */
public final class FieldValidationException extends IllegalArgumentException {
    private final String field;
    public FieldValidationException(String field,String message) { super(message);this.field=field; }
    public String field() { return field; }
}
