package com.chronotrace.service;

import com.chronotrace.dto.TraceEvent;
import com.chronotrace.entity.MethodTrace;
import com.chronotrace.entity.RequestTrace;
import com.chronotrace.repository.MethodTraceRepository;
import com.chronotrace.repository.RequestTraceRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TraceBatchWriter {

    private final RequestTraceRepository
            requestTraceRepository;

    private final MethodTraceRepository
            methodTraceRepository;

    @Transactional
    public void saveBatch(List<TraceEvent> events) {

        List<RequestTrace> requestTraces =
                new ArrayList<>();

        List<MethodTrace> methodTraces =
                new ArrayList<>();

        for (TraceEvent event : events) {

            switch (event) {

                case TraceEvent.RequestEvent requestEvent ->
                        requestTraces.add(
                                requestEvent.trace()
                        );

                case TraceEvent.MethodEvent methodEvent ->
                        methodTraces.add(
                                methodEvent.trace()
                        );
            }
        }

        if (!requestTraces.isEmpty()) {

            requestTraceRepository.saveAll(
                    requestTraces
            );
        }

        if (!methodTraces.isEmpty()) {

            methodTraceRepository.saveAll(
                    methodTraces
            );
        }
    }
}