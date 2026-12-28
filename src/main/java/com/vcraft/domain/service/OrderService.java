package com.vcraft.domain.service;

import com.vcraft.domain.exception.ConflictException;
import com.vcraft.domain.exception.ForbiddenException;
import com.vcraft.domain.exception.InvalidInputException;
import com.vcraft.domain.exception.NotFoundException;
import com.vcraft.domain.model.ArtisanProfile;
import com.vcraft.domain.model.Caller;
import com.vcraft.domain.model.Cart;
import com.vcraft.domain.model.Order;
import com.vcraft.domain.model.OrderItem;
import com.vcraft.domain.model.OrderStatus;
import com.vcraft.domain.model.Product;
import com.vcraft.domain.repository.ArtisanRepository;
import com.vcraft.domain.repository.CartRepository;
import com.vcraft.domain.repository.OrderRepository;
import com.vcraft.domain.repository.ProductRepository;
import com.vcraft.domain.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final ArtisanRepository artisanRepository;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public OrderService(OrderRepository orderRepository,
                        CartRepository cartRepository,
                        ProductRepository productRepository,
                        ArtisanRepository artisanRepository) {
        this(orderRepository, cartRepository, productRepository, artisanRepository, null, null);
    }

    public OrderService(OrderRepository orderRepository,
                        CartRepository cartRepository,
                        ProductRepository productRepository,
                        ArtisanRepository artisanRepository,
                        NotificationService notificationService) {
        this(orderRepository, cartRepository, productRepository, artisanRepository, notificationService, null);
    }

    public OrderService(OrderRepository orderRepository,
                        CartRepository cartRepository,
                        ProductRepository productRepository,
                        ArtisanRepository artisanRepository,
                        NotificationService notificationService,
                        UserRepository userRepository) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.artisanRepository = artisanRepository;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    public Order createOrderFromCart(Caller caller, String shippingAddress, String paymentMethod, String note) {
        UUID buyerId = caller.requireUserId();
        Cart cart = cartRepository.findByUserId(buyerId)
                .orElseThrow(() -> new InvalidInputException("Giỏ hàng của bạn đang trống"));

        if (cart.items() == null || cart.items().isEmpty()) {
            throw new InvalidInputException("Giỏ hàng của bạn đang trống");
        }

        UUID orderId = UUID.randomUUID();
        List<OrderItem> orderItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (var item : cart.items()) {
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new NotFoundException("Sản phẩm không còn tồn tại"));

            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(item.quantity()));
            totalAmount = totalAmount.add(lineTotal);

            orderItems.add(new OrderItem(
                    UUID.randomUUID(),
                    orderId,
                    product.id(),
                    product.artisanId(),
                    product.name(),
                    product.price(),
                    item.quantity()
            ));
        }

        Order order = new Order(
                orderId,
                buyerId,
                shippingAddress,
                paymentMethod != null ? paymentMethod : "COD",
                note,
                OrderStatus.PENDING,
                totalAmount,
                null,
                orderItems,
                Instant.now(),
                Instant.now()
        );

        Order saved = orderRepository.save(order);
        cartRepository.clearCart(cart.id());
        if (notificationService != null) {
            orderItems.stream().map(OrderItem::artisanId).distinct().forEach(aid ->
                    artisanRepository.findById(aid).ifPresent(art ->
                            notificationService.notify(
                                    art.userId(),
                                    "Có đơn hàng mới",
                                    "Khách hàng vừa đặt đơn hàng #" + saved.id().toString().substring(0, 8) + " từ xưởng của bạn.",
                                    "ORDER",
                                    saved.id(),
                                    "/orders"
                            )
                    )
            );
        }
        return saved;
    }

    public List<Order> getBuyerOrders(Caller caller, String status, int page, int limit) {
        UUID buyerId = caller.requireUserId();
        OrderStatus orderStatus = parseStatus(status);
        return orderRepository.findByBuyerId(buyerId, orderStatus, page, limit);
    }

    public long countBuyerOrders(Caller caller, String status) {
        UUID buyerId = caller.requireUserId();
        OrderStatus orderStatus = parseStatus(status);
        return orderRepository.countByBuyerId(buyerId, orderStatus);
    }

    public Order getOrderDetail(Caller caller, UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));

        // Check permission: buyer, or artisan owning one of the items, or admin
        if (!caller.isAdmin() && !order.buyerId().equals(caller.requireUserId())) {
            UUID userId = caller.requireUserId();
            ArtisanProfile artisan = artisanRepository.findByUserId(userId).orElse(null);
            boolean ownsItem = artisan != null && order.items().stream()
                    .anyMatch(i -> i.artisanId().equals(artisan.id()));
            if (!ownsItem) {
                throw new ForbiddenException("Bạn không có quyền xem đơn hàng này");
            }
        }

        return order;
    }

    public Order cancelOrder(Caller caller, UUID orderId, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));

        if (!order.buyerId().equals(caller.requireUserId())) {
            throw new ForbiddenException("Chỉ người đặt hàng mới có thể hủy đơn này");
        }

        if (order.status() != OrderStatus.PENDING) {
            throw new ConflictException("Đơn hàng đã được xác nhận hoặc đang vận chuyển, không thể hủy");
        }

        Order updated = new Order(
                order.id(), order.buyerId(), order.shippingAddress(), order.paymentMethod(),
                order.note(), OrderStatus.CANCELLED, order.totalAmount(), reason,
                order.items(), order.createdAt(), Instant.now()
        );
        Order saved = orderRepository.save(updated);
        if (notificationService != null) {
            order.items().stream().map(OrderItem::artisanId).distinct().forEach(aid ->
                    artisanRepository.findById(aid).ifPresent(art ->
                            notificationService.notify(
                                    art.userId(),
                                    "Khách hàng đã hủy đơn hàng",
                                    "Đơn hàng #" + order.id().toString().substring(0, 8) + " đã bị khách hủy.",
                                    "ORDER",
                                    order.id(),
                                    "/orders"
                            )
                    )
            );
        }
        return saved;
    }

    public List<Order> getArtisanOrders(Caller caller, String status, int page, int limit) {
        UUID userId = caller.requireUserId();
        ArtisanProfile artisan = artisanRepository.findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("Chưa có hồ sơ nghệ nhân"));

        OrderStatus orderStatus = parseStatus(status);
        return orderRepository.findByArtisanId(artisan.id(), orderStatus, page, limit);
    }

    public long countArtisanOrders(Caller caller, String status) {
        UUID userId = caller.requireUserId();
        ArtisanProfile artisan = artisanRepository.findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("Chưa có hồ sơ nghệ nhân"));

        OrderStatus orderStatus = parseStatus(status);
        return orderRepository.countByArtisanId(artisan.id(), orderStatus);
    }

    public List<Order> getAllOrders(Caller caller, String status, int page, int limit) {
        caller.requireAdmin();
        return orderRepository.findAll(parseStatusOrThrow(status), page, limit);
    }

    public long countAllOrders(Caller caller, String status) {
        caller.requireAdmin();
        return orderRepository.countAll(parseStatusOrThrow(status));
    }

    public Order confirmDelivered(Caller caller, UUID orderId, String note) {
        caller.requireAdmin();
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
        if (order.status() != OrderStatus.SHIPPING) throw new ConflictException("Chỉ có thể xác nhận đơn đang ở trạng thái SHIPPING");
        Order updated = new Order(order.id(), order.buyerId(), order.shippingAddress(), order.paymentMethod(), note != null ? note : order.note(), OrderStatus.DELIVERED, order.totalAmount(), order.cancelReason(), order.items(), order.createdAt(), Instant.now());
        Order saved = orderRepository.save(updated);
        if (notificationService != null) {
            notificationService.notify(
                    order.buyerId(),
                    "Đơn hàng đã giao thành công",
                    "Đơn hàng #" + order.id().toString().substring(0, 8) + " đã được Admin xác nhận giao hàng (DELIVERED).",
                    "ORDER",
                    order.id(),
                    "/orders"
            );
            order.items().stream().map(OrderItem::artisanId).distinct().forEach(aid ->
                    artisanRepository.findById(aid).ifPresent(art ->
                            notificationService.notify(
                                    art.userId(),
                                    "Admin đã xác nhận giao đơn hàng",
                                    "Đơn hàng #" + order.id().toString().substring(0, 8) + " đã được Admin xác nhận giao thành công.",
                                    "ORDER",
                                    order.id(),
                                    "/dashboard/artisan/orders"
                            )
                    )
            );
        }
        return saved;
    }

    public Order updateOrderStatus(Caller caller, UUID orderId, String newStatus, String note) {
        caller.requireArtisan();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));

        if (!caller.isAdmin()) {
            UUID userId = caller.requireUserId();
            ArtisanProfile artisan = artisanRepository.findByUserId(userId)
                    .orElseThrow(() -> new ForbiddenException("Chưa có hồ sơ nghệ nhân"));
            boolean ownsItem = order.items().stream()
                    .anyMatch(i -> i.artisanId().equals(artisan.id()));
            if (!ownsItem) {
                throw new ForbiddenException("Đơn hàng không chứa sản phẩm thuộc xưởng của bạn");
            }
        }

        OrderStatus status = parseStatus(newStatus);
        if (status == null) {
            throw new InvalidInputException("Trạng thái đơn hàng không hợp lệ");
        }
        if (status == OrderStatus.DELIVERED) {
            throw new ForbiddenException("Dùng nghiệp vụ Admin xác nhận giao hàng để chuyển sang DELIVERED");
        }

        Order updated = new Order(
                order.id(), order.buyerId(), order.shippingAddress(), order.paymentMethod(),
                note != null ? note : order.note(), status, order.totalAmount(),
                order.cancelReason(), order.items(), order.createdAt(), Instant.now()
        );
        Order saved = orderRepository.save(updated);
        if (notificationService != null) {
            notificationService.notify(
                    order.buyerId(),
                    "Cập nhật trạng thái đơn hàng",
                    "Đơn hàng #" + order.id().toString().substring(0, 8) + " đã chuyển sang trạng thái " + status.name() + ".",
                    "ORDER",
                    order.id(),
                    "/orders"
            );
            if (status == OrderStatus.SHIPPING && userRepository != null) {
                userRepository.findAll("ADMIN", 1, 20, null).forEach(admin ->
                        notificationService.notify(
                                admin.id(),
                                "Có đơn hàng chờ Admin xác nhận giao",
                                "Xưởng đã bàn giao vận chuyển đơn #" + order.id().toString().substring(0, 8) + ".",
                                "ORDER",
                                order.id(),
                                "/dashboard/admin/orders"
                        )
                );
            }
        }
        return saved;
    }

    private OrderStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return OrderStatus.valueOf(status.toUpperCase());
        } catch (Exception e) {
            return null;
        }
    }

    private OrderStatus parseStatusOrThrow(String status) {
        OrderStatus parsed = parseStatus(status);
        if (status != null && !status.isBlank() && parsed == null) throw new InvalidInputException("Trạng thái đơn hàng không hợp lệ");
        return parsed;
    }
}
