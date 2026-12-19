package com.chronotrace.controller;

import com.chronotrace.service.OrderService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/demo")
@RequiredArgsConstructor
public class DemoController {

    private final OrderService orderService;

    @GetMapping("/fast")
    public Map<String, String> fastApi() {

        return Map.of(
                "message", "Fast API executed"
        );
    }

    @GetMapping("/slow")
    public Map<String, String> slowApi()
            throws InterruptedException {

        Thread.sleep(1500);

        return Map.of(
                "message", "Slow API executed"
        );
    }

    @GetMapping("/error")
    public Map<String, String> errorApi() {

        throw new RuntimeException(
                "Simulated application error"
        );
    }

    @GetMapping("/orders")
    public List<String> getOrders()
            throws InterruptedException {

        return orderService.getOrders();
    }
}