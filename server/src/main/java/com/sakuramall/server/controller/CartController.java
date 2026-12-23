package com.sakuramall.server.controller;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.dto.cart.AddCartItemRequest;
import com.sakuramall.server.dto.cart.CartResponse;
import com.sakuramall.server.dto.cart.UpdateCartItemRequest;
import com.sakuramall.server.service.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {
    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ApiResponse<CartResponse> list() {
        return ApiResponse.ok(cartService.list());
    }

    @PostMapping("/items")
    public ApiResponse<Void> add(@Valid @RequestBody AddCartItemRequest request) {
        cartService.add(request);
        return ApiResponse.ok(null);
    }

    @PutMapping("/items/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody UpdateCartItemRequest request) {
        cartService.update(id, request);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/items/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        cartService.delete(id);
        return ApiResponse.ok(null);
    }
}
