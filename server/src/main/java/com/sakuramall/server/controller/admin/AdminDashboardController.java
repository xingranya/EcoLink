package com.sakuramall.server.controller.admin;

import com.sakuramall.server.common.ApiResponse;
import com.sakuramall.server.domain.Order;
import com.sakuramall.server.domain.OrderItem;
import com.sakuramall.server.domain.Product;
import com.sakuramall.server.domain.enums.OrderStatus;
import com.sakuramall.server.domain.enums.ProductStatus;
import com.sakuramall.server.domain.enums.ProductType;
import com.sakuramall.server.repository.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 后台仪表盘统计与图表聚合接口
 */
@RestController
@RequestMapping("/api/v1/admin/dashboard")
public class AdminDashboardController {
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("MM-dd");

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;

    public AdminDashboardController(ProductRepository productRepository,
                                    OrderRepository orderRepository,
                                    OrderItemRepository orderItemRepository,
                                    UserRepository userRepository,
                                    CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> stats() {
        List<Order> allOrders = orderRepository.findAll();
        List<Order> effectiveOrders = allOrders.stream()
                .filter(o -> o.getStatus() != OrderStatus.UNPAID && o.getStatus() != OrderStatus.CANCELLED)
                .toList();

        BigDecimal revenue = effectiveOrders.stream()
                .map(Order::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 近 7 日营收与订单趋势
        LocalDate today = LocalDate.now();
        Map<LocalDate, BigDecimal> dayRevenue = new LinkedHashMap<>();
        Map<LocalDate, Integer> dayOrders = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            dayRevenue.put(d, BigDecimal.ZERO);
            dayOrders.put(d, 0);
        }
        for (Order o : effectiveOrders) {
            LocalDate d = (o.getPaidAt() != null ? o.getPaidAt() : o.getCreatedAt()).toLocalDate();
            if (dayRevenue.containsKey(d)) {
                dayRevenue.put(d, dayRevenue.get(d).add(o.getTotalAmount()));
                dayOrders.put(d, dayOrders.get(d) + 1);
            }
        }
        List<Map<String, Object>> dailyTrend = new ArrayList<>();
        for (LocalDate d : dayRevenue.keySet()) {
            dailyTrend.add(Map.of(
                    "date", d.format(DAY_FMT),
                    "revenue", dayRevenue.get(d),
                    "orderCount", dayOrders.get(d)
            ));
        }

        // 游戏 / 番剧 / 周边三大品类统计
        Map<ProductType, BigDecimal> typeRevenue = new EnumMap<>(ProductType.class);
        Map<ProductType, Integer> typeSales = new EnumMap<>(ProductType.class);
        for (ProductType t : ProductType.values()) {
            typeRevenue.put(t, BigDecimal.ZERO);
            typeSales.put(t, 0);
        }
        Set<Long> effectiveOrderIds = new HashSet<>();
        for (Order o : effectiveOrders) {
            effectiveOrderIds.add(o.getId());
        }
        for (OrderItem oi : orderItemRepository.findAll()) {
            if (oi.getOrder() != null && effectiveOrderIds.contains(oi.getOrder().getId())) {
                ProductType pt = oi.getProductType();
                BigDecimal sub = oi.getSalePrice().multiply(BigDecimal.valueOf(oi.getQuantity()));
                typeRevenue.put(pt, typeRevenue.get(pt).add(sub));
                typeSales.put(pt, typeSales.get(pt) + oi.getQuantity());
            }
        }
        List<Map<String, Object>> categoryStats = Arrays.stream(ProductType.values())
                .map(t -> Map.<String, Object>of(
                        "productType", t.name(),
                        "label", t.getLabel(),
                        "productCount", productRepository.countByProductType(t),
                        "salesCount", typeSales.get(t),
                        "revenue", typeRevenue.get(t)
                ))
                .toList();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productCount", productRepository.count());
        data.put("orderCount", orderRepository.count());
        data.put("userCount", userRepository.count());
        data.put("categoryCount", categoryRepository.count());
        data.put("onSaleProductCount", productRepository.countByStatus(ProductStatus.ON_SALE));
        data.put("offSaleProductCount", productRepository.countByStatus(ProductStatus.OFF_SALE));
        data.put("lowStockProductCount", productRepository.countByStockLessThanEqual(30));
        data.put("unpaidOrderCount", orderRepository.countByStatus(OrderStatus.UNPAID));
        data.put("paidOrderCount", orderRepository.countByStatus(OrderStatus.PAID));
        data.put("shippedOrderCount", orderRepository.countByStatus(OrderStatus.SHIPPED));
        data.put("completedOrderCount", orderRepository.countByStatus(OrderStatus.COMPLETED));
        data.put("cancelledOrderCount", orderRepository.countByStatus(OrderStatus.CANCELLED));
        data.put("revenueAmount", revenue);
        data.put("dailyTrend", dailyTrend);
        data.put("categoryStats", categoryStats);
        data.put("recentOrders", orderRepository.findTop6ByOrderByCreatedAtDescIdDesc().stream().map(this::toOrderCard).toList());
        data.put("hotProducts", productRepository.findTop6ByOrderBySalesDescIdDesc().stream().map(this::toProductCard).toList());
        data.put("lowStockProducts", productRepository.findTop6ByStockLessThanEqualOrderByStockAscIdAsc(30).stream().map(this::toProductCard).toList());
        return ApiResponse.ok(data);
    }

    private Map<String, Object> toOrderCard(Order order) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", order.getId());
        map.put("orderNo", order.getOrderNo());
        map.put("status", order.getStatus().name());
        map.put("deliveryMode", order.getDeliveryMode().name());
        map.put("receiverName", order.getReceiverName());
        map.put("totalAmount", order.getTotalAmount());
        map.put("createdAt", order.getCreatedAt() != null ? order.getCreatedAt().toString() : "");
        return map;
    }

    private Map<String, Object> toProductCard(Product product) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", product.getId());
        map.put("name", product.getName());
        map.put("productType", product.getProductType().name());
        map.put("ipSeries", product.getIpSeries());
        map.put("price", product.getPrice());
        map.put("sales", product.getSales());
        map.put("stock", product.getStock());
        map.put("status", product.getStatus().name());
        map.put("mainImage", product.getMainImage() != null ? product.getMainImage() : "");
        return map;
    }
}
