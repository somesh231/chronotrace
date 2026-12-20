package com.chronotrace.util;

import com.chronotrace.dto.BenchmarkSample;
import com.chronotrace.dto.BenchmarkStatistics;

import java.util.List;
import java.util.Objects;

public final class BenchmarkStatisticsCalculator {

    private BenchmarkStatisticsCalculator() {
    }

    public static BenchmarkStatistics calculate(
            List<BenchmarkSample> samples
    ) {

        Objects.requireNonNull(
                samples,
                "Samples cannot be null"
        );

        int totalRequests = samples.size();

        int successfulRequests = (int) samples.stream()
                .filter(BenchmarkSample::successful)
                .count();

        int failedRequests =
                totalRequests - successfulRequests;

        double successRate = totalRequests == 0
                ? 0.0
                : successfulRequests * 100.0 / totalRequests;

        double errorRate = totalRequests == 0
                ? 0.0
                : failedRequests * 100.0 / totalRequests;

        // Include only successful requests
        // with available server execution times.

        List<Long> executionTimes = samples.stream()

                .filter(BenchmarkSample::successful)

                .map(BenchmarkSample::executionTime)

                .filter(Objects::nonNull)

                .sorted()

                .toList();

        int measuredRequests = executionTimes.size();

        if (executionTimes.isEmpty()) {

            return new BenchmarkStatistics(

                    totalRequests,
                    successfulRequests,
                    failedRequests,
                    measuredRequests,
                    successRate,
                    errorRate,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null

            );
        }

        double average = executionTimes.stream()

                .mapToLong(Long::longValue)

                .average()

                .orElse(0.0);

        long minimum = executionTimes.getFirst();

        long maximum = executionTimes.getLast();

        double p50 = calculatePercentile(
                executionTimes,
                50
        );

        double p95 = calculatePercentile(
                executionTimes,
                95
        );

        double p99 = calculatePercentile(
                executionTimes,
                99
        );

        double standardDeviation =
                calculateStandardDeviation(
                        executionTimes,
                        average
                );

        return new BenchmarkStatistics(

                totalRequests,

                successfulRequests,

                failedRequests,

                measuredRequests,

                successRate,

                errorRate,

                average,

                minimum,

                maximum,

                p50,

                p95,

                p99,

                standardDeviation

        );
    }

    private static double calculatePercentile(

            List<Long> sortedValues,

            double percentile

    ) {

        if (percentile < 0 || percentile > 100) {

            throw new IllegalArgumentException(
                    "Percentile must be between 0 and 100"
            );
        }

        if (sortedValues.size() == 1) {

            return sortedValues.getFirst();
        }

        double index = percentile / 100.0
                * (sortedValues.size() - 1);

        int lowerIndex = (int) Math.floor(index);

        int upperIndex = (int) Math.ceil(index);

        double lowerValue =
                sortedValues.get(lowerIndex);

        double upperValue =
                sortedValues.get(upperIndex);

        if (lowerIndex == upperIndex) {

            return lowerValue;
        }

        double fraction = index - lowerIndex;

        return lowerValue
                + fraction * (upperValue - lowerValue);
    }

    private static double calculateStandardDeviation(

            List<Long> values,

            double average

    ) {

        double variance = values.stream()

                .mapToDouble(value -> {

                    double difference =
                            value - average;

                    return difference * difference;

                })

                .average()

                .orElse(0.0);

        return Math.sqrt(variance);
    }
}