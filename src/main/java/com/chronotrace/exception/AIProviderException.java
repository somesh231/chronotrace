package com.chronotrace.exception;

public class AIProviderException extends RuntimeException {

    private final String errorCode;


    public AIProviderException(

            String errorCode,

            String message

    ) {

        super(message);

        this.errorCode = errorCode;
    }


    public String getErrorCode() {

        return errorCode;
    }
}