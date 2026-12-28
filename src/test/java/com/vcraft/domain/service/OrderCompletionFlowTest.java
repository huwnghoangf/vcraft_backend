package com.vcraft.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.vcraft.domain.exception.ConflictException;
import com.vcraft.domain.exception.ForbiddenException;
import com.vcraft.domain.model.Batch;
import com.vcraft.domain.model.BatchStatus;
import com.vcraft.domain.model.Caller;
import com.vcraft.domain.model.Order;
import com.vcraft.domain.model.OrderItem;
import com.vcraft.domain.model.OrderStatus;
import com.vcraft.domain.model.QuoteRequest;
import com.vcraft.domain.model.QuoteStatus;
import com.vcraft.domain.model.Role;
import com.vcraft.domain.repository.ArtisanRepository;
import com.vcraft.domain.repository.BatchRepository;
import com.vcraft.domain.repository.BidRepository;
import com.vcraft.domain.repository.CartRepository;
import com.vcraft.domain.repository.OrderRepository;
import com.vcraft.domain.repository.ProductRepository;
import com.vcraft.domain.repository.QuoteRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Luồng hoàn thành đồng bộ giữa Đơn hàng (Order) và Yêu cầu báo giá (QuoteRequest) qua Lô sản xuất (Batch):
 * Admin xác nhận giao -> Khách xác nhận nhận hàng -> Hoàn thành ở cả hai phía.
 */
class OrderCompletionFlowTest {

    private static final UUID BUYER_ID = UUID.randomUUID();
    private static final UUID OTHER_BUYER_ID = UUID.randomUUID();
    private static final UUID ADMIN_ID = UUID.randomUUID();
    private static final UUID ARTISAN_ID = UUID.randomUUID();
    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID QUOTE_ID = UUID.randomUUID();
    private static final UUID BATCH_ID = UUID.randomUUID();

    private OrderRepository orderRepository;
    private QuoteRepository quoteRepository;
    private BatchRepository batchRepository;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        quoteRepository = mock(QuoteRepository.class);
        batchRepository = mock(BatchRepository.class);

        orderService = new OrderService(
                orderRepository, mock(CartRepository.class), mock(ProductRepository.class),
                mock(ArtisanRepository.class), null, null, quoteRepository, batchRepository);

        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(quoteRepository.save(any(QuoteRequest.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    @DisplayName("Admin xác nhận giao đơn (SHIPPING -> DELIVERED) thì yêu cầu đang sản xuất liên kết chuyển sang Đã giao")
    void adminConfirmDeliveredMarksLinkedQuoteAsDelivered() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order(OrderStatus.SHIPPING)));
        when(batchRepository.findById(BATCH_ID)).thenReturn(Optional.of(batch()));
        when(quoteRepository.findById(QUOTE_ID)).thenReturn(Optional.of(quote(QuoteStatus.IN_PRODUCTION)));

        Order result = orderService.confirmDelivered(admin(), ORDER_ID, null);

        assertThat(result.status()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(result.batchId()).isEqualTo(BATCH_ID);

        ArgumentCaptor<QuoteRequest> captor = ArgumentCaptor.forClass(QuoteRequest.class);
        verify(quoteRepository).save(captor.capture());
        assertThat(captor.getValue().status()).isEqualTo(QuoteStatus.DELIVERED);
    }

    @Test
    @DisplayName("Khách xác nhận nhận hàng: đơn chuyển COMPLETED và yêu cầu liên kết chuyển CLOSED (Hoàn thành)")
    void buyerConfirmReceivedCompletesOrderAndLinkedQuote() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order(OrderStatus.DELIVERED)));
        when(batchRepository.findById(BATCH_ID)).thenReturn(Optional.of(batch()));
        when(quoteRepository.findById(QUOTE_ID)).thenReturn(Optional.of(quote(QuoteStatus.DELIVERED)));

        Order result = orderService.confirmReceived(buyer(), ORDER_ID);

        assertThat(result.status()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(result.batchId()).isEqualTo(BATCH_ID);

        ArgumentCaptor<QuoteRequest> captor = ArgumentCaptor.forClass(QuoteRequest.class);
        verify(quoteRepository).save(captor.capture());
        assertThat(captor.getValue().status()).isEqualTo(QuoteStatus.CLOSED);
    }

    @Test
    @DisplayName("Đơn chưa được giao thì khách không thể xác nhận nhận hàng")
    void buyerCannotConfirmReceivedBeforeDelivered() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order(OrderStatus.SHIPPING)));

        assertThatThrownBy(() -> orderService.confirmReceived(buyer(), ORDER_ID))
                .isInstanceOf(ConflictException.class);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    @DisplayName("Người mua khác không được xác nhận nhận hàng của đơn không thuộc về mình")
    void otherBuyerCannotConfirmReceived() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order(OrderStatus.DELIVERED)));
        Caller otherBuyer = Caller.authenticated(OTHER_BUYER_ID, "other@vcraft.vn", Role.BUYER);

        assertThatThrownBy(() -> orderService.confirmReceived(otherBuyer, ORDER_ID))
                .isInstanceOf(ForbiddenException.class);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    @DisplayName("Không cho cập nhật thủ công đơn sang COMPLETED; chỉ khách hàng xác nhận mới được phép")
    void updateOrderStatusRejectsCompleted() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order(OrderStatus.DELIVERED)));

        assertThatThrownBy(() -> orderService.updateOrderStatus(admin(), ORDER_ID, "COMPLETED", null))
                .isInstanceOf(ForbiddenException.class);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    @DisplayName("Khách xác nhận yêu cầu (DELIVERED -> CLOSED) thì đơn đã giao của lô liên kết chuyển COMPLETED")
    void confirmDeliveryOnQuoteCompletesLinkedDeliveredOrder() {
        QuoteService quoteService = new QuoteService(
                quoteRepository, mock(BidRepository.class), mock(ArtisanRepository.class), null,
                orderRepository, batchRepository);

        when(quoteRepository.findById(QUOTE_ID)).thenReturn(Optional.of(quote(QuoteStatus.DELIVERED)));
        when(batchRepository.findByQuoteRequestId(QUOTE_ID)).thenReturn(List.of(batch()));
        when(orderRepository.findByBatchId(BATCH_ID)).thenReturn(List.of(order(OrderStatus.DELIVERED)));

        QuoteRequest result = quoteService.confirmDelivery(buyer(), QUOTE_ID);

        assertThat(result.status()).isEqualTo(QuoteStatus.CLOSED);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertThat(captor.getValue().status()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(captor.getValue().batchId()).isEqualTo(BATCH_ID);
    }

    @Test
    @DisplayName("Đơn không liên kết lô/yêu cầu thì xác nhận nhận hàng vẫn hoàn thành đơn mà không đụng tới yêu cầu nào")
    void orderWithoutBatchCompletesWithoutTouchingQuotes() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(orderWithoutBatch(OrderStatus.DELIVERED)));

        Order result = orderService.confirmReceived(buyer(), ORDER_ID);

        assertThat(result.status()).isEqualTo(OrderStatus.COMPLETED);
        verify(quoteRepository, never()).save(any(QuoteRequest.class));
    }

    private static Caller buyer() {
        return Caller.authenticated(BUYER_ID, "buyer@vcraft.vn", Role.BUYER);
    }

    private static Caller admin() {
        return Caller.authenticated(ADMIN_ID, "admin@vcraft.vn", Role.ADMIN);
    }

    private static Order order(OrderStatus status) {
        return orderWithBatch(status, BATCH_ID);
    }

    private static Order orderWithoutBatch(OrderStatus status) {
        return orderWithBatch(status, null);
    }

    private static Order orderWithBatch(OrderStatus status, UUID batchId) {
        return new Order(
                ORDER_ID, BUYER_ID, "Xưởng gốm Bát Tràng", "COD", null, status,
                new BigDecimal("300000"), null,
                List.of(new OrderItem(UUID.randomUUID(), ORDER_ID, null, ARTISAN_ID,
                        "Lô 10 bát nhà ăn", new BigDecimal("30000"), 10)),
                Instant.now(), Instant.now(), batchId
        );
    }

    private static QuoteRequest quote(QuoteStatus status) {
        return new QuoteRequest(
                QUOTE_ID, BUYER_ID, null, "10 bát nhà ăn", "màu trắng", 10, "cái",
                Instant.now().plusSeconds(86400), status, List.of(ARTISAN_ID),
                null, List.of(), null, 3, Instant.now(), Instant.now()
        );
    }

    private static Batch batch() {
        return new Batch(
                BATCH_ID, ARTISAN_ID, QUOTE_ID, "Lô 10 bát nhà ăn", null, 10,
                BatchStatus.COMPLETED, null, null, Instant.now(), Instant.now()
        );
    }
}
