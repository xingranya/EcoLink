package com.sakuramall.server.controller.admin;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.domain.Order;
import com.sakuramall.server.domain.enums.DeliveryMode;
import com.sakuramall.server.domain.enums.OrderStatus;
import com.sakuramall.server.dto.order.OrderResponse;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.OrderRepository;
import com.sakuramall.server.service.OrderService;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 后台订单管理接口
 */
@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {
    private final OrderRepository orderRepository;
    private final OrderService orderService;

    public AdminOrderController(OrderRepository orderRepository, OrderService orderService) {
        this.orderRepository = orderRepository;
        this.orderService = orderService;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String deliveryMode) {
        PageRequest pageReq = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (orderNo != null && !orderNo.isBlank()) {
                predicates.add(cb.like(root.get("orderNo"), "%" + orderNo.trim() + "%"));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), OrderStatus.valueOf(status.trim().toUpperCase())));
            }
            if (deliveryMode != null && !deliveryMode.isBlank()) {
                predicates.add(cb.equal(root.get("deliveryMode"), DeliveryMode.valueOf(deliveryMode.trim().toUpperCase())));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<Order> result = orderRepository.findAll(spec, pageReq);
        List<OrderResponse> content = result.getContent().stream().map(orderService::toResponse).toList();
        return ApiResponse.ok(Map.of(
                "content", content,
                "totalElements", result.getTotalElements(),
                "totalPages", result.getTotalPages(),
                "number", result.getNumber()
        ));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ApiResponse<OrderResponse> detail(@PathVariable long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new BizException(4044, "订单不存在"));
        return ApiResponse.ok(orderService.toResponse(order));
    }

    @PutMapping("/{id}/ship")
    public ApiResponse<OrderResponse> ship(@PathVariable long id, @Valid @RequestBody ShipReq req) {
        return ApiResponse.ok(orderService.shipByAdmin(id, req.trackingCompany(), req.trackingNo()));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<OrderResponse> updateStatus(@PathVariable long id, @Valid @RequestBody StatusReq req) {
        OrderStatus next = OrderStatus.valueOf(req.status().trim().toUpperCase());
        return ApiResponse.ok(orderService.updateStatusByAdmin(id, next));
    }

    public record ShipReq(
            @NotBlank(message = "物流公司不能为空") String trackingCompany,
            @NotBlank(message = "物流单号不能为空") String trackingNo
    ) {
    }

    public record StatusReq(@NotBlank(message = "目标状态不能为空") String status) {
    }
}
