package com.nimbleways.springboilerplate.processors;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.enumeration.ProductType;

public interface ProductProcessor {

    ProductType getType();

    void process(Product product);
}