package com.sakuramall.server.repository;

import com.sakuramall.server.domain.Order;
import com.sakuramall.server.domain.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
    List<Order> findByUserIdOrderByCreatedAtDescIdDesc(Long userId);
    List<Order> findByUserIdAndStatusOrderByCreatedAtDescIdDesc(Long userId, OrderStatus status);
    Optional<Order> findByIdAndUserId(Long id, Long userId);
    long countByStatus(OrderStatus status);
    long countByUserId(Long userId);
    List<Order> findTop6ByOrderByCreatedAtDescIdDesc();
}
