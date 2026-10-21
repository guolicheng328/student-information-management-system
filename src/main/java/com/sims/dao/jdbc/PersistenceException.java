package com.sims.dao.jdbc;

/** A failed storage operation must not be reported as a successful save. */
public class PersistenceException extends RuntimeException {
    public PersistenceException(String message, Throwable cause) { super(message,cause); }
}
