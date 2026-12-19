package com.chronotrace.service;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderDataService {

    public List<String> fetchOrders()
            throws InterruptedException {

        Thread.sleep(700);

        return List.of(
                "Order-101",
                "Order-102",
                "Order-103"
        );
    }
}