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
public class SeasonalProductProcessor implements ProductProcessor {

    private final ProductService productService;

    @Override
    public ProductType getType() {
        return ProductType.SEASONAL;
    }

    @Override
    public void process(Product product) {
        LocalDate today = LocalDate.now();

        if (isInSeason(product, today)
                && product.getAvailable() > 0) {
            productService.decreaseStock(product);
            return;
        }

        if (restockExceedsSeasonEnd(product, today)) {
            productService.notifyOutOfStock(product);
            productService.resetStock(product);
            return;
        }

        if (product.getSeasonStartDate().isAfter(today)) {
            productService.notifyOutOfStock(product);
            productService.save(product);
            return;
        }

        productService.notifyDelay(
                product.getLeadTime(), product
        );
    }

    private boolean isInSeason(Product product, LocalDate today) {
        return today.isAfter(product.getSeasonStartDate())
                && today.isBefore(product.getSeasonEndDate());
    }

    private boolean restockExceedsSeasonEnd(
            Product product, LocalDate today) {

        return today.plusDays(product.getLeadTime())
                .isAfter(product.getSeasonEndDate());
    }


}