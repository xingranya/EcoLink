package com.sakuramall.server.service;

import com.sakuramall.server.domain.Favorite;
import com.sakuramall.server.domain.Product;
import com.sakuramall.server.domain.User;
import com.sakuramall.server.dto.favorite.FavoriteItemResponse;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.FavoriteRepository;
import com.sakuramall.server.repository.ProductRepository;
import com.sakuramall.server.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class FavoriteService {
    private final FavoriteRepository favoriteRepository;
    private final ProductRepository productRepository;
    private final AuthService authService;

    public FavoriteService(FavoriteRepository favoriteRepository, ProductRepository productRepository, AuthService authService) {
        this.favoriteRepository = favoriteRepository;
        this.productRepository = productRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<FavoriteItemResponse> list() {
        Long userId = SecurityUtils.currentUserId();
        return favoriteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public void add(Long productId) {
        Long userId = SecurityUtils.currentUserId();
        Long safeProductId = Objects.requireNonNull(productId, "商品ID不能为空");
        if (favoriteRepository.existsByUserIdAndProductId(userId, safeProductId)) {
            return;
        }
        Product product = productRepository.findById(safeProductId).orElseThrow(() -> new BizException(4041, "商品不存在"));
        User user = authService.getCurrentUserEntity();
        Favorite favorite = new Favorite();
        favorite.setUser(user);
        favorite.setProduct(product);
        favoriteRepository.save(favorite);
    }

    @Transactional
    public void remove(Long productId) {
        Long userId = SecurityUtils.currentUserId();
        favoriteRepository.deleteByUserIdAndProductId(userId, productId);
    }

    private FavoriteItemResponse toResponse(Favorite favorite) {
        Product p = favorite.getProduct();
        return new FavoriteItemResponse(
                favorite.getId(),
                p.getId(),
                p.getName(),
                p.getMainImage(),
                p.getPrice(),
                p.getProductType(),
                p.getDeliveryType(),
                p.getIpSeries()
        );
    }
}
