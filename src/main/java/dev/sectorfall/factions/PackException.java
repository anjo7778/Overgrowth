package dev.sectorfall.factions;

/** A pack is malformed, inconsistent, missing or disabled. */
public final class PackException extends IllegalArgumentException {
    private static final long serialVersionUID=1L;
    public PackException(String message) { super(message); }
    public PackException(String message,Throwable cause) { super(message,cause); }
}
