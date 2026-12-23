package com.sakuramall.server.repository;

import com.sakuramall.server.domain.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);

    @Query("SELECT oi FROM OrderItem oi JOIN FETCH oi.order o WHERE o.user.id = :userId AND oi.digitalCode IS NOT NULL ORDER BY o.paidAt DESC, oi.id DESC")
    List<OrderItem> findDigitalCodesByUserId(@Param("userId") Long userId);
}
