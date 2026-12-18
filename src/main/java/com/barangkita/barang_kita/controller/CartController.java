package com.barangkita.barang_kita.controller;

import com.barangkita.barang_kita.entity.Cart;
import com.barangkita.barang_kita.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/carts")
public class CartController {

    @Autowired
    private CartService cartService;

    @GetMapping("/user/{id_user}")
    public List<Cart> getCartByUser(@PathVariable int id_user) {
        return cartService.getCartByUser(id_user);
    }

    @PostMapping
    public ResponseEntity<?> createCart(@RequestBody Cart cart) {
        if (cartService.existsInCart(cart.getId_user(), cart.getId_item())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "error", "Produk sudah ada di keranjang",
                            "code", "ALREADY_IN_CART"
                    ));
        }
        cart.setJumlah(1);
        return ResponseEntity.ok(cartService.saveCart(cart));
    }

    @DeleteMapping("/{id}")
    public String deleteCart(@PathVariable int id) {
        cartService.deleteCart(id);
        return "Cart deleted successfully";
    }
}