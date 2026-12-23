package com.sakuramall.server.service;

import com.sakuramall.server.domain.*;
import com.sakuramall.server.domain.enums.DeliveryMode;
import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.OrderStatus;
import com.sakuramall.server.dto.order.*;
import com.sakuramall.server.exception.BizException;
import com.sakuramall.server.repository.OrderItemRepository;
import com.sakuramall.server.repository.OrderRepository;
import com.sakuramall.server.repository.OrderStatusLogRepository;
import com.sakuramall.server.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final DateTimeFormatter ORDER_TIME_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusLogRepository orderStatusLogRepository;
    private final AuthService authService;
    private final AddressService addressService;
    private final CartService cartService;

    public OrderService(OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        OrderStatusLogRepository orderStatusLogRepository,
                        AuthService authService,
                        AddressService addressService,
                        CartService cartService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderStatusLogRepository = orderStatusLogRepository;
        this.authService = authService;
        this.addressService = addressService;
        this.cartService = cartService;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        List<CartItem> cartItems = cartService.findItemsForCurrentUser(request.cartItemIds());
        if (cartItems.isEmpty()) {
            throw new BizException(4006, "请选择至少一件商品进行结算");
        }

        boolean hasPhysical = cartItems.stream().anyMatch(ci -> ci.getProduct().getDeliveryType() == DeliveryType.PHYSICAL);
        boolean hasDigital = cartItems.stream().anyMatch(ci -> ci.getProduct().getDeliveryType() == DeliveryType.DIGITAL);
        DeliveryMode mode = (hasPhysical && hasDigital)
                ? DeliveryMode.MIXED
                : (hasPhysical ? DeliveryMode.PHYSICAL : DeliveryMode.DIGITAL);

        User currentUser = authService.getCurrentUserEntity();
        String receiverName;
        String receiverPhone;
        String receiverAddress;

        if (hasPhysical) {
            if (request.addressId() == null) {
                throw new BizException(4001, "包含实体周边或蓝光碟片，请先选择收货地址");
            }
            Address address = addressService.findByIdForCurrentUser(request.addressId());
            receiverName = address.getReceiverName();
            receiverPhone = address.getReceiverPhone();
            receiverAddress = address.getDetail();
        } else if (request.addressId() != null) {
            Address address = addressService.findByIdForCurrentUser(request.addressId());
            receiverName = address.getReceiverName();
            receiverPhone = address.getReceiverPhone();
            receiverAddress = "数字商品自动发卡履约";
        } else {
            receiverName = currentUser.getNickname();
            receiverPhone = currentUser.getPhone() != null && !currentUser.getPhone().isBlank() ? currentUser.getPhone() : "数字账户直发";
            receiverAddress = "数字商品自动发卡履约";
        }

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem ci : cartItems) {
            if (ci.getQuantity() > ci.getProduct().getStock()) {
                throw new BizException(4005, "商品库存不足: " + ci.getProduct().getName());
            }
            total = total.add(ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }

        Order order = new Order();
        order.setUser(currentUser);
        order.setOrderNo(generateOrderNo());
        order.setStatus(OrderStatus.UNPAID);
        order.setDeliveryMode(mode);
        order.setTotalAmount(total);
        order.setReceiverName(receiverName);
        order.setReceiverPhone(receiverPhone);
        order.setReceiverAddress(receiverAddress);
        orderRepository.save(order);

        for (CartItem ci : cartItems) {
            Product product = ci.getProduct();
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setProductType(product.getProductType());
            item.setDeliveryType(product.getDeliveryType());
            item.setProductName(product.getName());
            item.setProductImage(product.getMainImage());
            item.setSalePrice(product.getPrice());
            item.setQuantity(ci.getQuantity());
            orderItemRepository.save(item);

            product.setStock(product.getStock() - ci.getQuantity());
            product.setSales(product.getSales() + ci.getQuantity());
        }

        writeStatusLog(order, null, OrderStatus.UNPAID, "用户创建订单");
        cartService.removeItems(cartItems);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(String status) {
        Long userId = SecurityUtils.currentUserId();
        List<Order> orders;
        if (status != null && !status.isBlank()) {
            orders = orderRepository.findByUserIdAndStatusOrderByCreatedAtDescIdDesc(userId, OrderStatus.valueOf(status.trim().toUpperCase()));
        } else {
            orders = orderRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId);
        }
        return orders.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse detail(Long id) {
        Long userId = SecurityUtils.currentUserId();
        Order order = orderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException(4044, "订单不存在"));
        return toResponse(order);
    }

    /**
     * 模拟支付：
     * - 数字商品项立刻生成唯一激活码/兑换码；
     * - 纯数字订单直接流转为 COMPLETED；
     * - 实体或混合订单流转为 PAID，等待后台填写物流单号发货。
     */
    @Transactional
    public OrderResponse pay(Long id, String payMethod) {
        Long userId = SecurityUtils.currentUserId();
        Order order = orderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException(4044, "订单不存在"));
        if (order.getStatus() != OrderStatus.UNPAID) {
            throw new BizException(4007, "当前订单状态不允许支付");
        }

        LocalDateTime now = LocalDateTime.now();
        OrderStatus from = order.getStatus();
        order.setPaidAt(now);

        List<OrderItem> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId());
        int digitalIssued = 0;
        for (OrderItem item : items) {
            if (item.getDeliveryType() == DeliveryType.DIGITAL && (item.getDigitalCode() == null || item.getDigitalCode().isBlank())) {
                item.setDigitalCode(generateDigitalCode(item.getProductType().name()));
                orderItemRepository.save(item);
                digitalIssued++;
            }
        }

        String channel = (payMethod != null && !payMethod.isBlank()) ? payMethod.trim() : "在线支付";
        if (order.getDeliveryMode() == DeliveryMode.DIGITAL) {
            order.setStatus(OrderStatus.COMPLETED);
            order.setShippedAt(now);
            order.setCompletedAt(now);
            orderRepository.save(order);
            writeStatusLog(order, from, OrderStatus.COMPLETED, channel + "成功，已自动发放 " + digitalIssued + " 组数字激活码并完成履约");
        } else {
            order.setStatus(OrderStatus.PAID);
            orderRepository.save(order);
            String note = digitalIssued > 0
                    ? channel + "成功，数字商品已即时发码，实体周边等待后台发货"
                    : channel + "成功，等待管理员打包发货";
            writeStatusLog(order, from, OrderStatus.PAID, note);
        }
        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancel(Long id) {
        Long userId = SecurityUtils.currentUserId();
        Order order = orderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException(4044, "订单不存在"));
        if (order.getStatus() != OrderStatus.UNPAID) {
            throw new BizException(4007, "仅待支付订单支持取消");
        }
        OrderStatus from = order.getStatus();
        order.setStatus(OrderStatus.CANCELLED);
        orderRepository.save(order);

        List<OrderItem> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId());
        for (OrderItem item : items) {
            Product product = item.getProduct();
            product.setStock(product.getStock() + item.getQuantity());
            product.setSales(Math.max(0, product.getSales() - item.getQuantity()));
        }
        writeStatusLog(order, from, OrderStatus.CANCELLED, "用户主动取消订单并释放库存");
        return toResponse(order);
    }

    @Transactional
    public OrderResponse confirmReceipt(Long id) {
        Long userId = SecurityUtils.currentUserId();
        Order order = orderRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new BizException(4044, "订单不存在"));
        if (order.getStatus() != OrderStatus.SHIPPED) {
            throw new BizException(4007, "仅已发货订单可确认收货");
        }
        OrderStatus from = order.getStatus();
        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        orderRepository.save(order);
        writeStatusLog(order, from, OrderStatus.COMPLETED, "用户确认收货，交易完成");
        return toResponse(order);
    }

    @Transactional
    public OrderResponse shipByAdmin(Long id, String trackingCompany, String trackingNo) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new BizException(4044, "订单不存在"));
        if (order.getStatus() != OrderStatus.PAID) {
            throw new BizException(4007, "仅已支付待发货订单可执行发货");
        }
        OrderStatus from = order.getStatus();
        order.setStatus(OrderStatus.SHIPPED);
        order.setTrackingCompany(trackingCompany.trim());
        order.setTrackingNo(trackingNo.trim());
        order.setShippedAt(LocalDateTime.now());
        orderRepository.save(order);
        writeStatusLog(order, from, OrderStatus.SHIPPED, "管理员发货：" + trackingCompany.trim() + " " + trackingNo.trim());
        return toResponse(order);
    }

    @Transactional
    public OrderResponse updateStatusByAdmin(Long id, OrderStatus newStatus) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new BizException(4044, "订单不存在"));
        OrderStatus from = order.getStatus();
        order.setStatus(newStatus);
        LocalDateTime now = LocalDateTime.now();
        if (newStatus == OrderStatus.SHIPPED && order.getShippedAt() == null) {
            order.setShippedAt(now);
            if (order.getTrackingCompany() == null) {
                order.setTrackingCompany("顺丰速运");
                order.setTrackingNo("SF" + System.currentTimeMillis());
            }
        }
        if (newStatus == OrderStatus.COMPLETED && order.getCompletedAt() == null) {
            order.setCompletedAt(now);
        }
        orderRepository.save(order);
        writeStatusLog(order, from, newStatus, "管理员更新订单状态为 " + newStatus.name());
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<DigitalCodeResponse> listMyDigitalCodes() {
        Long userId = SecurityUtils.currentUserId();
        return orderItemRepository.findDigitalCodesByUserId(userId).stream()
                .map(oi -> new DigitalCodeResponse(
                        oi.getId(),
                        oi.getOrder().getId(),
                        oi.getOrder().getOrderNo(),
                        oi.getProduct().getId(),
                        oi.getProductName(),
                        oi.getProductImage(),
                        oi.getProductType(),
                        oi.getProduct().getIpSeries(),
                        oi.getDigitalCode(),
                        oi.getOrder().getPaidAt()
                ))
                .toList();
    }

    public void writeStatusLog(Order order, OrderStatus from, OrderStatus to, String note) {
        OrderStatusLog log = new OrderStatusLog();
        log.setOrder(order);
        log.setFromStatus(from);
        log.setToStatus(to);
        log.setNote(note);
        orderStatusLogRepository.save(log);
    }

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itemResponses = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())
                .stream()
                .map(item -> new OrderItemResponse(
                        item.getId(),
                        item.getProduct().getId(),
                        item.getProductType(),
                        item.getDeliveryType(),
                        item.getProductName(),
                        item.getProductImage(),
                        item.getSalePrice(),
                        item.getQuantity(),
                        item.getSalePrice().multiply(BigDecimal.valueOf(item.getQuantity())),
                        item.getDigitalCode()
                )).toList();

        List<OrderStatusLogResponse> logs = orderStatusLogRepository.findByOrderIdOrderByCreatedAtAscIdAsc(order.getId())
                .stream()
                .map(l -> new OrderStatusLogResponse(l.getId(), l.getFromStatus(), l.getToStatus(), l.getNote(), l.getCreatedAt()))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getOrderNo(),
                order.getStatus(),
                order.getDeliveryMode(),
                order.getTotalAmount(),
                order.getReceiverName(),
                order.getReceiverPhone(),
                order.getReceiverAddress(),
                order.getTrackingCompany(),
                order.getTrackingNo(),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getCompletedAt(),
                order.getCreatedAt(),
                itemResponses,
                logs
        );
    }

    private String generateOrderNo() {
        long random = ThreadLocalRandom.current().nextLong(1000, 9999);
        return "SKM" + LocalDateTime.now().format(ORDER_TIME_FMT) + random;
    }

    private String generateDigitalCode(String typePrefix) {
        String tag = typePrefix.length() >= 3 ? typePrefix.substring(0, 3) : typePrefix;
        return "SKM-" + tag + "-" + randomSegment(4) + "-" + randomSegment(4);
    }

    private String randomSegment(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(CODE_CHARS.charAt(SECURE_RANDOM.nextInt(CODE_CHARS.length())));
        }
        return sb.toString();
    }
}
