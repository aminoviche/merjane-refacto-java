package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.processors.ProductProcessorFactory;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import groovy.util.logging.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@lombok.extern.slf4j.Slf4j
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductProcessorFactory processorFactory;

    public Long processOrder(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow();

        log.info("Order: {}", order);
        order.getItems().forEach(this::processProduct);

        return order.getId();
    }

    private void processProduct(Product product) {
        processorFactory.getProcessor(product.getType())
                .ifPresent(processor -> processor.process(product));
    }
}