package com.nimbleways.springboilerplate.processors.impl;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.processors.ProductProcessor;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NormalProductProcessor implements ProductProcessor {

    private final ProductService productService;
    private final ProductRepository pr;

    @Override
    public String getType() {
        return "NORMAL";
    }

    @Override
    public void process(Product p) {

        if (p.getAvailable() > 0) {
            p.setAvailable(p.getAvailable() - 1);
            pr.save(p);
        } else {
            int leadTime = p.getLeadTime();
            if (leadTime > 0) {
                productService.notifyDelay(leadTime, p);
            }
        }
    }
}