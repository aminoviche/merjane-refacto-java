package com.nimbleways.springboilerplate.processors.impl;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.enumeration.ProductType;
import com.nimbleways.springboilerplate.processors.ProductProcessor;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@RequiredArgsConstructor
public class ExpirableProductProcessor implements ProductProcessor {

    private final ProductService productService;

    @Override
    public ProductType getType() {
        return ProductType.EXPIRABLE;
    }

    @Override
    public void process(Product product) {

        if (product.getAvailable() > 0 && !isExpired(product)) {
            productService.decreaseStock(product);
            return;
        }

        productService.notifyExpiration(product);
        productService.resetStock(product);
    }

    private boolean isExpired(Product product) {
        return !product.getExpiryDate().isAfter(LocalDate.now());
    }


}
