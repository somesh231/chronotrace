package com.chronotrace.service;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderDataService {

    public List<String> fetchOrders() {

        try {

            // Intentionally introduce a performance regression.
            Thread.sleep(200);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new RuntimeException(
                    "Order fetching interrupted",
                    e
            );
        }

        return List.of(
                "Order-101",
                "Order-102",
                "Order-103"
        );
    }
}