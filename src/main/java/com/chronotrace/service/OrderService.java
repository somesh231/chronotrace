package com.chronotrace.service;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderDataService orderDataService;

    public List<String> getOrders()
            throws InterruptedException {

        validateRequest();

        List<String> orders =
                orderDataService.fetchOrders();

        processOrders();

        return orders;
    }

    public void validateRequest()
            throws InterruptedException {

        Thread.sleep(100);
    }

    public void processOrders()
            throws InterruptedException {

        Thread.sleep(150);
    }
}