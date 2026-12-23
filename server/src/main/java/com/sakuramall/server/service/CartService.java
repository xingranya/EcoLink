package com.sakuramall.server.service;

import com.sakuramall.server.domain.CartItem;
import com.sakuramall.server.domain.Product;
import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.ProductStatus;
import com.sakuramall.server.dto.cart.*;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.CartItemRepository;
import com.sakuramall.server.repository.ProductRepository;
import com.sakuramall.server.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
public class CartService {
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final AuthService authService;

    public CartService(CartItemRepository cartItemRepository, ProductRepository productRepository, AuthService authService) {
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public CartResponse list() {
        Long userId = SecurityUtils.currentUserId();
        List<CartItem> items = cartItemRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        List<CartItemResponse> rows = items.stream().map(this::toResponse).toList();
        BigDecimal total = rows.stream().map(CartItemResponse::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean hasPhysical = rows.stream().anyMatch(it -> it.deliveryType() == DeliveryType.PHYSICAL);
        boolean hasDigital = rows.stream().anyMatch(it -> it.deliveryType() == DeliveryType.DIGITAL);
        return new CartResponse(rows, total, hasPhysical, hasDigital);
    }

    @Transactional
    public void add(AddCartItemRequest request) {
        Long userId = SecurityUtils.currentUserId();
        Long productId = Objects.requireNonNull(request.productId(), "商品ID不能为空");
        Product product = productRepository.findByIdAndStatus(productId, ProductStatus.ON_SALE)
                .orElseThrow(() -> new BizException(4041, "商品不存在或已下架"));
        if (request.quantity() > product.getStock()) {
            throw new BizException(4005, "库存不足");
        }
        CartItem item = cartItemRepository.findByUserIdAndProductId(userId, productId).orElseGet(() -> {
            CartItem ci = new CartItem();
            ci.setUser(authService.getCurrentUserEntity());
            ci.setProduct(product);
            ci.setQuantity(0);
            return ci;
        });
        int target = item.getQuantity() + request.quantity();
        if (target > product.getStock()) {
            throw new BizException(4005, "超出当前可售库存");
        }
        item.setQuantity(target);
        cartItemRepository.save(item);
    }

    @Transactional
    public void update(Long itemId, UpdateCartItemRequest request) {
        Long userId = SecurityUtils.currentUserId();
        CartItem item = cartItemRepository.findByIdAndUserId(itemId, userId)
                .orElseThrow(() -> new BizException(4043, "购物车条目不存在"));
        if (request.quantity() > item.getProduct().getStock()) {
            throw new BizException(4005, "库存不足");
        }
        item.setQuantity(request.quantity());
        cartItemRepository.save(item);
    }

    @Transactional
    public void delete(Long itemId) {
        Long userId = SecurityUtils.currentUserId();
        CartItem item = cartItemRepository.findByIdAndUserId(itemId, userId)
                .orElseThrow(() -> new BizException(4043, "购物车条目不存在"));
        cartItemRepository.delete(Objects.requireNonNull(item));
    }

    @Transactional(readOnly = true)
    public List<CartItem> findItemsForCurrentUser(List<Long> itemIds) {
        Long userId = SecurityUtils.currentUserId();
        if (itemIds == null || itemIds.isEmpty()) {
            return cartItemRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        }
        return cartItemRepository.findByIdInAndUserId(itemIds, userId);
    }

    @Transactional
    public void removeItems(List<CartItem> items) {
        cartItemRepository.deleteAll(Objects.requireNonNull(items, "购物车条目不能为空"));
    }

    private CartItemResponse toResponse(CartItem item) {
        Product p = item.getProduct();
        BigDecimal subtotal = p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return new CartItemResponse(
                item.getId(),
                p.getId(),
                p.getName(),
                p.getMainImage(),
                p.getProductType(),
                p.getDeliveryType(),
                p.getIpSeries(),
                p.getPrice(),
                item.getQuantity(),
                p.getStock(),
                subtotal
        );
    }
}
