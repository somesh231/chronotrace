package com.chronotrace.service;

import com.chronotrace.entity.RequestTrace;
import com.chronotrace.repository.RequestTraceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RequestTraceService {

    private final RequestTraceRepository repository;

    public RequestTrace saveTrace(RequestTrace trace) {

        return repository.save(trace);
    }

    public List<RequestTrace> getAllTraces() {

        return repository.findAll();
    }
}