package com.barangkita.barang_kita.controller;

import com.barangkita.barang_kita.entity.Cart;
import com.barangkita.barang_kita.service.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CartControllerTest {

    private CartService cartService;
    private CartController cartController;

    @BeforeEach
    void setUp() {
        cartService = mock(CartService.class);
        cartController = new CartController();
        ReflectionTestUtils.setField(cartController, "cartService", cartService);
    }

    @Test
    void createCartSavesNewItemWithQuantityOne() {
        Cart input = new Cart();
        input.setId_user(10);
        input.setId_item(5);
        input.setJumlah(3);

        when(cartService.existsInCart(10, 5)).thenReturn(false);
        when(cartService.saveCart(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseEntity<?> response = cartController.createCart(input);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Cart saved = assertInstanceOf(Cart.class, response.getBody());
        assertEquals(1, saved.getJumlah());
        verify(cartService, times(1)).saveCart(input);
    }

    @Test
    void createCartRejectsDuplicateItemForSameUser() {
        Cart input = new Cart();
        input.setId_user(10);
        input.setId_item(5);
        input.setJumlah(1);

        when(cartService.existsInCart(10, 5)).thenReturn(true);

        ResponseEntity<?> response = cartController.createCart(input);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        Map<?, ?> body = assertInstanceOf(Map.class, response.getBody());
        assertEquals("ALREADY_IN_CART", body.get("code"));
        verify(cartService, never()).saveCart(any());
    }
}
