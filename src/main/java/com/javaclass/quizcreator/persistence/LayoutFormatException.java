package com.javaclass.quizcreator.persistence;

import java.io.IOException;
import java.io.Serial;

/** The file opened fine but its contents are not a usable layout. */
public class LayoutFormatException extends IOException {
    @Serial
    private static final long serialVersionUID = 1L;


    public LayoutFormatException(String message) {
        super(message);
    }

    public LayoutFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
