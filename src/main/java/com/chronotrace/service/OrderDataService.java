package com.chronotrace.service;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderDataService {

    public List<String> fetchOrders() {

        try {

            Thread.sleep(200);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Order fetching interrupted",
                    exception
            );
        }

        return List.of(
                "Order-101",
                "Order-102",
                "Order-103"
        );
    }
}