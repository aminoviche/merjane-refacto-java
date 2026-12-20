package com.nimbleways.springboilerplate.processors;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ProductProcessorFactory {

    private final Map<String, ProductProcessor> processors;

    public ProductProcessorFactory(List<ProductProcessor> processors) {
        this.processors = processors.stream()
                .collect(Collectors.toMap(
                        processor -> processor.getType().name(),
                        Function.identity()
                ));
    }


    public Optional<ProductProcessor> getProcessor(String type) {
        Objects.requireNonNull(type);
        return Optional.ofNullable(processors.get(type));
    }
}
