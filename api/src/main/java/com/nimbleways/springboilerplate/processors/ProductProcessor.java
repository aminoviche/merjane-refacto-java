package com.nimbleways.springboilerplate.processors;

import com.nimbleways.springboilerplate.entities.Product;

public interface ProductProcessor {

    String getType();

    void process(Product product);
}