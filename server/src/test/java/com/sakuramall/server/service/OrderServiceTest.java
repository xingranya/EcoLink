package com.sakuramall.server.service;

import com.sakuramall.server.domain.*;
import com.sakuramall.server.domain.enums.DeliveryMode;
import com.sakuramall.server.domain.enums.DeliveryType;
import com.sakuramall.server.domain.enums.OrderStatus;
import com.sakuramall.server.domain.enums.ProductType;
import com.sakuramall.server.dto.order.CreateOrderRequest;
import com.sakuramall.server.dto.order.OrderResponse;
import com.sakuramall.server.repository.OrderItemRepository;
import com.sakuramall.server.repository.OrderRepository;
import com.sakuramall.server.repository.OrderStatusLogRepository;
import com.sakuramall.server.support.TestSecurityContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private OrderStatusLogRepository orderStatusLogRepository;
    @Mock
    private AuthService authService;
    @Mock
    private AddressService addressService;
    @Mock
    private CartService cartService;

    @InjectMocks
    private OrderService orderService;

    private User demoUser;

    @BeforeEach
    void setUp() {
        TestSecurityContext.mockUser(1L, "USER");
        demoUser = new User();
        demoUser.setId(1L);
        demoUser.setUsername("demo");
        demoUser.setNickname("星苒漫迷");
        demoUser.setPhone("13800138000");
    }

    @AfterEach
    void tearDown() {
        TestSecurityContext.clear();
    }

    @Test
    void digitalGameOrder_payShouldGenerateCodeAndCompleteImmediately() {
        Product game = new Product();
        game.setId(1L);
        game.setName("女神异闻录5 皇家版");
        game.setProductType(ProductType.GAME);
        game.setDeliveryType(DeliveryType.DIGITAL);
        game.setPrice(new BigDecimal("198.00"));
        game.setStock(50);
        game.setSales(10);

        CartItem ci = new CartItem();
        ci.setId(10L);
        ci.setProduct(game);
        ci.setQuantity(1);

        List<OrderItem> savedItems = new ArrayList<>();

        when(authService.getCurrentUserEntity()).thenReturn(demoUser);
        when(cartService.findItemsForCurrentUser(List.of(10L))).thenReturn(List.of(ci));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            if (o.getId() == null) o.setId(100L);
            return o;
        });
        when(orderItemRepository.save(any(OrderItem.class))).thenAnswer(inv -> {
            OrderItem oi = inv.getArgument(0);
            if (oi.getId() == null) {
                oi.setId(1000L);
                savedItems.add(oi);
            }
            return oi;
        });
        when(orderItemRepository.findByOrderIdOrderByIdAsc(100L)).thenReturn(savedItems);
        when(orderStatusLogRepository.findByOrderIdOrderByCreatedAtAscIdAsc(100L)).thenReturn(List.of());

        // 纯数字订单不传地址也可创建
        OrderResponse created = orderService.createOrder(new CreateOrderRequest(null, List.of(10L)));
        assertThat(created.deliveryMode()).isEqualTo(DeliveryMode.DIGITAL);
        assertThat(created.status()).isEqualTo(OrderStatus.UNPAID);
        assertThat(game.getStock()).isEqualTo(49);

        Order createdEntity = new Order();
        createdEntity.setId(100L);
        createdEntity.setOrderNo(created.orderNo());
        createdEntity.setStatus(OrderStatus.UNPAID);
        createdEntity.setDeliveryMode(DeliveryMode.DIGITAL);
        createdEntity.setTotalAmount(new BigDecimal("198.00"));
        createdEntity.setReceiverName("星苒漫迷");
        createdEntity.setReceiverPhone("13800138000");
        createdEntity.setReceiverAddress("数字商品自动发卡履约");

        when(orderRepository.findByIdAndUserId(100L, 1L)).thenReturn(Optional.of(createdEntity));

        OrderResponse paid = orderService.pay(100L, "微信支付");
        assertThat(paid.status()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(savedItems.get(0).getDigitalCode()).startsWith("SKM-GAM-");
    }

    @Test
    void physicalMerchOrder_shipAndConfirmLifecycle() {
        Order order = new Order();
        order.setId(200L);
        order.setOrderNo("SKM202612200001");
        order.setStatus(OrderStatus.PAID);
        order.setDeliveryMode(DeliveryMode.PHYSICAL);
        order.setTotalAmount(new BigDecimal("899.00"));
        order.setReceiverName("星苒");
        order.setReceiverPhone("13800138000");
        order.setReceiverAddress("武汉光谷");

        when(orderRepository.findById(200L)).thenReturn(Optional.of(order));
        when(orderRepository.findByIdAndUserId(200L, 1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderItemRepository.findByOrderIdOrderByIdAsc(200L)).thenReturn(List.of());
        when(orderStatusLogRepository.findByOrderIdOrderByCreatedAtAscIdAsc(200L)).thenReturn(List.of());

        OrderResponse shipped = orderService.shipByAdmin(200L, "顺丰速运", "SF999888777");
        assertThat(shipped.status()).isEqualTo(OrderStatus.SHIPPED);
        assertThat(shipped.trackingCompany()).isEqualTo("顺丰速运");
        assertThat(shipped.trackingNo()).isEqualTo("SF999888777");

        OrderResponse completed = orderService.confirmReceipt(200L);
        assertThat(completed.status()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(completed.completedAt()).isNotNull();
    }

    @Test
    void cancelUnpaidOrder_shouldRestoreStockAndSales() {
        Product merch = new Product();
        merch.setId(13L);
        merch.setName("芙莉莲手办");
        merch.setStock(10);
        merch.setSales(20);

        Order order = new Order();
        order.setId(300L);
        order.setOrderNo("SKM202612200002");
        order.setStatus(OrderStatus.UNPAID);
        order.setDeliveryMode(DeliveryMode.PHYSICAL);
        order.setTotalAmount(new BigDecimal("899.00"));
        order.setReceiverName("星苒");
        order.setReceiverPhone("13800138000");
        order.setReceiverAddress("武汉光谷");

        OrderItem oi = new OrderItem();
        oi.setId(301L);
        oi.setOrder(order);
        oi.setProduct(merch);
        oi.setProductType(ProductType.MERCH);
        oi.setDeliveryType(DeliveryType.PHYSICAL);
        oi.setProductName("芙莉莲手办");
        oi.setSalePrice(new BigDecimal("899.00"));
        oi.setQuantity(2);

        when(orderRepository.findByIdAndUserId(300L, 1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(orderItemRepository.findByOrderIdOrderByIdAsc(300L)).thenReturn(List.of(oi));
        when(orderStatusLogRepository.findByOrderIdOrderByCreatedAtAscIdAsc(300L)).thenReturn(List.of());

        OrderResponse cancelled = orderService.cancel(300L);
        assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(merch.getStock()).isEqualTo(12);
        assertThat(merch.getSales()).isEqualTo(18);
    }
}
