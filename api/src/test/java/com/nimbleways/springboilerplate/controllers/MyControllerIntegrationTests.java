package com.nimbleways.springboilerplate.controllers;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Specify the controller class you want to test
// This indicates to spring boot to only load UsersController into the context
// Which allows a better performance and needs to do less mocks
@SpringBootTest
@AutoConfigureMockMvc
public class MyControllerIntegrationTests {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    public void processOrderShouldReturn() throws Exception {
        List<Product> allProducts = createProducts();
        Set<Product> orderItems = new HashSet<Product>(allProducts);
        Order order = createOrder(orderItems);
        productRepository.saveAll(allProducts);
        order = orderRepository.save(order);
        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                        .contentType("application/json"))
                .andExpect(status().isOk());
        Order resultOrder = orderRepository.findById(order.getId()).get();
        assertEquals(resultOrder.getId(), order.getId());
    }


    @ParameterizedTest
    @ValueSource(ints = {15, 1})
    void shouldDecreaseStockWhenNormalProductIsAvailable(int available)
            throws Exception {

        Product product = createNormalProduct(available, 30);

        Product result = processOrderFor(product);

        assertThat(result.getAvailable()).isEqualTo(available - 1);
        verifyNoInteractions(notificationService);
    }


    @ParameterizedTest
    @ValueSource(ints = {30, 1})
    void shouldNotifyDelayWhenNormalProductIsOutOfStockAndLeadTimeIsPositive(
            int leadTime) throws Exception {

        Product product = createNormalProduct(0, leadTime);

        Product result = processOrderFor(product);

        assertThat(result.getAvailable()).isZero();

        verify(notificationService)
                .sendDelayNotification(leadTime, product.getName());
    }

    @ParameterizedTest
    @ValueSource(ints = {15, 1})
    void shouldDecreaseStockWhenSeasonalProductIsAvailable(
            int available) throws Exception {

        // Given
        LocalDate today = LocalDate.now();
        Product product = new Product(
                null, 15, 30, "SEASONAL", "Watermelon",
                null, today.minusDays(2), today.plusDays(10)
        );
        product.setAvailable(available);

        // When
        Product result = processOrderFor(product);

        // Then
        assertThat(result.getAvailable()).isEqualTo(available - 1);
        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldResetStockAndNotifyWhenRestockExceedsSeasonEnd()
            throws Exception {

        LocalDate today = LocalDate.now();

        Product product = new Product(
                null, 0, 0, "SEASONAL", "Watermelon",
                null, today.minusDays(10), today.plusDays(5)
        );

        product.setAvailable(0);
        product.setLeadTime(10);

        Product result = processOrderFor(product);

        assertThat(result.getAvailable()).isZero();

        verify(notificationService)
                .sendOutOfStockNotification(product.getName());

        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void shouldNotifyOutOfStockWhenSeasonHasNotStarted()
            throws Exception {

        LocalDate today = LocalDate.now();

        Product product = new Product(
                null, 0, 0, "SEASONAL", "Watermelon",
                null, today.plusDays(5), today.plusDays(30)
        );

        product.setAvailable(15);
        product.setLeadTime(10);

        Product result = processOrderFor(product);

        assertThat(result.getAvailable()).isEqualTo(15);

        verify(notificationService)
                .sendOutOfStockNotification(product.getName());

        verifyNoMoreInteractions(notificationService);
    }

    @ParameterizedTest
    @ValueSource(ints = {5, 10})
    void shouldNotifyDelayWhenRestockIsWithinSeason(
            int leadTime) throws Exception {

        LocalDate today = LocalDate.now();

        Product product = new Product(
                null, 0, 0, "SEASONAL", "Watermelon",
                null, today.minusDays(5), today.plusDays(10)
        );

        product.setAvailable(0);
        product.setLeadTime(leadTime);

        Product result = processOrderFor(product);

        assertThat(result.getAvailable()).isZero();

        verify(notificationService)
                .sendDelayNotification(leadTime, product.getName());

        verifyNoMoreInteractions(notificationService);
    }

    @ParameterizedTest
    @CsvSource({
            "-10, -2", // After season
            "-10,  0"  // Last day of season
    })
    void shouldResetStockWhenSeasonHasEnded(
            int startOffset, int endOffset) throws Exception {

        LocalDate today = LocalDate.now();

        Product product = new Product(
                null, 0, 0, "SEASONAL", "Watermelon",
                null, today.plusDays(startOffset), today.plusDays(endOffset)
        );

        product.setAvailable(15);
        product.setLeadTime(5);

        Product result = processOrderFor(product);

        assertThat(result.getAvailable()).isZero();

        verify(notificationService)
                .sendOutOfStockNotification(product.getName());

        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void shouldNotifyDelayOnFirstDayOfSeason() throws Exception {

        LocalDate today = LocalDate.now();

        Product product = new Product(
                null, 0, 0, "SEASONAL", "Watermelon",
                null, today, today.plusDays(10)
        );

        product.setAvailable(15);
        product.setLeadTime(5);

        Product result = processOrderFor(product);

        assertThat(result.getAvailable()).isEqualTo(15);

        verify(notificationService)
                .sendDelayNotification(5, product.getName());

        verifyNoMoreInteractions(notificationService);
    }



    @ParameterizedTest
    @ValueSource(ints = {15, 1})
    void shouldDecreaseStockWhenExpirableProductIsAvailableAndNotExpired(
            int available) throws Exception {

        // Given
        Product product = new Product(
                null, 15, 30, "EXPIRABLE", "Butter",
                LocalDate.now().plusDays(5), null, null
        );
        product.setAvailable(available);

        // When
        Product result = processOrderFor(product);

        // Then
        assertThat(result.getAvailable()).isEqualTo(available - 1);


        verifyNoInteractions(notificationService);
    }

    @ParameterizedTest
    @CsvSource({
            "15, -1",  // Expired yesterday
            "15,  0",  // Expires today
            "0,   5",  // Out of stock but not expired
            "0,  -1",  // Out of stock and expired
            "0,   0"   // Out of stock and expires today
    })
    void shouldResetStockAndNotifyWhenExpiredOrOutOfStock(
            int available, int expiryOffset) throws Exception {

        LocalDate expiryDate = LocalDate.now().plusDays(expiryOffset);

        Product product = new Product(
                null, 15, 30, "EXPIRABLE", "Milk",
                expiryDate, null, null
        );

        product.setAvailable(available);

        Product result = processOrderFor(product);

        assertThat(result.getAvailable()).isZero();

        verify(notificationService)
                .sendExpirationNotification(product.getName(), expiryDate);

        verifyNoMoreInteractions(notificationService);
    }

    //Helpers

    private Product createNormalProduct(int available, int leadTime) {

        Product product = new Product(
                null, 0, 0, "NORMAL", "USB Cable",
                null, null, null
        );

        product.setAvailable(available);
        product.setLeadTime(leadTime);

        return product;
    }


    private Product processOrderFor(Product product) throws Exception {

        Product savedProduct = productRepository.save(product);

        Order order = orderRepository.save(
                createOrder(Set.of(savedProduct))
        );

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId()))
                .andExpect(status().isOk());

        return productRepository.findById(savedProduct.getId())
                .orElseThrow();
    }

    private static Order createOrder(Set<Product> products) {
        Order order = new Order();
        order.setItems(products);
        return order;
    }

    private static List<Product> createProducts() {
        List<Product> products = new ArrayList<>();
        products.add(new Product(null, 15, 30, "NORMAL", "USB Cable", null, null, null));
        products.add(new Product(null, 10, 0, "NORMAL", "USB Dongle", null, null, null));
        products.add(new Product(null, 15, 30, "EXPIRABLE", "Butter", LocalDate.now().plusDays(26), null,
                null));
        products.add(new Product(null, 90, 6, "EXPIRABLE", "Milk", LocalDate.now().minusDays(2), null, null));
        products.add(new Product(null, 15, 30, "SEASONAL", "Watermelon", null, LocalDate.now().minusDays(2),
                LocalDate.now().plusDays(58)));
        products.add(new Product(null, 15, 30, "SEASONAL", "Grapes", null, LocalDate.now().plusDays(180),
                LocalDate.now().plusDays(240)));
        return products;
    }
}
