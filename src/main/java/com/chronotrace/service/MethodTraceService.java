package com.chronotrace.service;

import com.chronotrace.dto.TraceTreeNode;
import com.chronotrace.entity.MethodTrace;
import com.chronotrace.repository.MethodTraceRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MethodTraceService {

    private final MethodTraceRepository repository;

    public MethodTrace saveMethodTrace(
            MethodTrace trace
    ) {

        return repository.save(trace);
    }

    public List<MethodTrace> getMethodTraces(
            String traceId
    ) {

        return repository
                .findByTraceIdOrderByStartTimeAsc(traceId);
    }

    public List<TraceTreeNode> getTraceTree(
            String traceId
    ) {

        List<MethodTrace> traces =
                getMethodTraces(traceId);

        Map<String, TraceTreeNode> nodeMap =
                new LinkedHashMap<>();

        List<TraceTreeNode> rootNodes =
                new ArrayList<>();

        // Step 1: Convert database records into tree nodes

        for (MethodTrace trace : traces) {

            if (trace.getSpanId() == null) {

                continue;
            }

            TraceTreeNode node = TraceTreeNode.builder()
                    .traceId(trace.getTraceId())
                    .spanId(trace.getSpanId())
                    .parentSpanId(trace.getParentSpanId())
                    .depth(trace.getDepth())
                    .className(trace.getClassName())
                    .methodName(trace.getMethodName())
                    .executionTime(trace.getExecutionTime())
                    .startTime(trace.getStartTime())
                    .endTime(trace.getEndTime())
                    .failed(trace.isFailed())
                    .errorMessage(trace.getErrorMessage())
                    .build();

            nodeMap.put(
                    node.getSpanId(),
                    node
            );
        }

        // Step 2: Establish parent-child relationships

        for (TraceTreeNode node : nodeMap.values()) {

            String parentSpanId =
                    node.getParentSpanId();

            TraceTreeNode parent =
                    nodeMap.get(parentSpanId);

            if (parent == null) {

                rootNodes.add(node);

            } else {

                parent.getChildren().add(node);
            }
        }

        return rootNodes;
    }
}