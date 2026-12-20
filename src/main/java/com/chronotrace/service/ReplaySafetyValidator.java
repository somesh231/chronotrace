package com.chronotrace.service;

import com.chronotrace.entity.RequestTrace;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@Service
public class ReplaySafetyValidator {

    private static final Set<String> ALLOWED_ENDPOINTS =
            Set.of(
                    "/api/demo/fast",
                    "/api/demo/slow",
                    "/api/demo/orders",
                    "/api/demo/error"
            );

    public void validate(RequestTrace trace) {

        if (!"GET".equals(trace.getRequestMethod())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only GET requests can be replayed"
            );
        }

        if (
                trace.getRequestUri() == null ||
                        !ALLOWED_ENDPOINTS.contains(
                                trace.getRequestUri()
                        )
        ) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Endpoint is not allowed for replay"
            );
        }
    }
}