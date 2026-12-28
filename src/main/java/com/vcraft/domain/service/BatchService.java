package com.vcraft.domain.service;

import com.vcraft.domain.exception.ForbiddenException;

import com.vcraft.domain.exception.NotFoundException;

import com.vcraft.domain.model.ArtisanProfile;

import com.vcraft.domain.model.ArtisanStatus;

import com.vcraft.domain.model.Batch;

import com.vcraft.domain.model.BatchStatus;

import com.vcraft.domain.model.Caller;

import com.vcraft.domain.model.ProductionLog;

import com.vcraft.domain.repository.ArtisanRepository;

import com.vcraft.domain.repository.BatchRepository;

import com.vcraft.domain.repository.ProductionLogRepository;
import com.vcraft.domain.model.Order;
import com.vcraft.domain.model.OrderItem;
import com.vcraft.domain.model.OrderStatus;
import com.vcraft.domain.repository.BidRepository;
import com.vcraft.domain.repository.OrderRepository;
import com.vcraft.domain.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import com.vcraft.domain.repository.QuoteRepository;

import java.time.Instant;

import java.util.ArrayList;

import java.util.List;

import java.util.UUID;

public class BatchService {

    private final BatchRepository batchRepository;
    private final ProductionLogRepository logRepository;
    private final ArtisanRepository artisanRepository;
    private final QrCodeGenerator qrCodeGenerator;
    private final String frontendUrl;
    private final QuoteRepository quoteRepository;
    private final NotificationService notificationService;
    private final OrderRepository orderRepository;
    private final BidRepository bidRepository;
    private final UserRepository userRepository;

    public BatchService(BatchRepository batchRepository,
                        ProductionLogRepository logRepository,
                        ArtisanRepository artisanRepository,
                        QrCodeGenerator qrCodeGenerator,
                        String frontendUrl) {
        this(batchRepository, logRepository, artisanRepository, qrCodeGenerator, frontendUrl, null, null, null, null, null);
    }

    public BatchService(BatchRepository batchRepository,
                        ProductionLogRepository logRepository,
                        ArtisanRepository artisanRepository,
                        QrCodeGenerator qrCodeGenerator,
                        String frontendUrl,
                        QuoteRepository quoteRepository,
                        NotificationService notificationService) {
        this(batchRepository, logRepository, artisanRepository, qrCodeGenerator, frontendUrl, quoteRepository, notificationService, null, null, null);
    }

    public BatchService(BatchRepository batchRepository,
                        ProductionLogRepository logRepository,
                        ArtisanRepository artisanRepository,
                        QrCodeGenerator qrCodeGenerator,
                        String frontendUrl,
                        QuoteRepository quoteRepository,
                        NotificationService notificationService,
                        OrderRepository orderRepository,
                        BidRepository bidRepository,
                        UserRepository userRepository) {
        this.batchRepository = batchRepository;
        this.logRepository = logRepository;
        this.artisanRepository = artisanRepository;
        this.qrCodeGenerator = qrCodeGenerator;
        this.frontendUrl = frontendUrl != null ? frontendUrl : "http://localhost:5173";
        this.quoteRepository = quoteRepository;
        this.notificationService = notificationService;
        this.orderRepository = orderRepository;
        this.bidRepository = bidRepository;
        this.userRepository = userRepository;
    }

    public List<Batch> getMyBatches(Caller caller, String status, int page, int limit) {
        UUID userId = caller.requireUserId();
        ArtisanProfile artisan = artisanRepository.findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("Chưa có hồ sơ xưởng gốm"));
        return batchRepository.findByArtisanId(artisan.id(), status, page, limit).stream()
                .map(this::ensureQrForBatch)
                .toList();
    }

    public long countMyBatches(Caller caller, String status) {
        UUID userId = caller.requireUserId();
        ArtisanProfile artisan = artisanRepository.findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("Chưa có hồ sơ xưởng gốm"));
        return batchRepository.countByArtisanId(artisan.id(), status);
    }

    public Batch getBatchDetail(UUID id) {
        Batch batch = batchRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy lô sản xuất"));
        return ensureQrForBatch(batch);
    }

    public Batch createBatch(Caller caller, String name, String description, int quantity) {
        return createBatch(caller, name, description, quantity, null);
    }

    public Batch createBatch(Caller caller, String name, String description, int quantity, UUID quoteRequestId) {
        UUID userId = caller.requireUserId();
        ArtisanProfile artisan = artisanRepository.findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("Chỉ nghệ nhân mới được tạo lô sản xuất"));

        if (artisan.status() != ArtisanStatus.APPROVED) {
            throw new ForbiddenException("Hồ sơ xưởng gốm của bạn đang chờ duyệt hoặc đã bị khóa. Chỉ nghệ nhân được duyệt mới có thể tạo lô sản xuất.");
        }

        UUID batchId = UUID.randomUUID();
        String qrToken = UUID.randomUUID().toString().replace("-", "");
        String traceUrl = frontendUrl + "/trace/" + batchId;
        String qrCodeUrl = qrCodeGenerator.generateQrCode(traceUrl, "qr_batch_" + batchId);

        Batch batch = new Batch(
                batchId,
                artisan.id(),
                quoteRequestId,
                name,
                description,
                quantity > 0 ? quantity : 1,
                BatchStatus.IN_PROGRESS,
                qrCodeUrl,
                qrToken,
                Instant.now(),
                Instant.now()
        );
        Batch saved = batchRepository.save(batch);

        if (quoteRequestId != null && quoteRepository != null && notificationService != null) {
            quoteRepository.findById(quoteRequestId).ifPresent(q ->
                    notificationService.notify(
                            q.buyerId(),
                            "Xưởng đã tạo lô sản xuất & mã QR cho đơn của bạn",
                            "Xưởng \"" + artisan.workshopName() + "\" vừa tạo lô \"" + saved.name() + "\" cho yêu cầu \"" + q.title() + "\". Quét QR hoặc bấm để xem quy trình làm gốm.",
                            "BATCH",
                            saved.id(),
                            "/trace/" + saved.id()
                    )
            );
        }

        return saved;
    }

    public List<Batch> getBatchesByQuoteId(UUID quoteId) {
        return batchRepository.findByQuoteRequestId(quoteId).stream()
                .map(this::ensureQrForBatch)
                .toList();
    }

    public Batch updateBatch(Caller caller, UUID batchId, String name, String description, String status) {

        Batch current = getBatchDetail(batchId);

        checkArtisanOwnership(caller, current.artisanId());

        BatchStatus newStatus = current.status();

        if (status != null) {

            try {

                newStatus = BatchStatus.valueOf(status.toUpperCase());

            } catch (Exception ignored) {}

        }

        Batch updated = new Batch(

                current.id(),

                current.artisanId(),

                name != null ? name : current.name(),

                description != null ? description : current.description(),

                current.quantity(),

                newStatus,

                current.qrCodeUrl(),

                current.qrToken(),

                current.createdAt(),

                Instant.now()

        );

        return batchRepository.save(updated);

    }

    public Batch regenerateQr(Caller caller, UUID batchId) {

        Batch current = getBatchDetail(batchId);

        checkArtisanOwnership(caller, current.artisanId());

        String newQrToken = UUID.randomUUID().toString().replace("-", "");

        String traceUrl = frontendUrl + "/trace/" + batchId;

        String qrCodeUrl = qrCodeGenerator.generateQrCode(traceUrl, "qr_batch_" + batchId + "_" + System.currentTimeMillis());

        Batch updated = new Batch(

                current.id(),

                current.artisanId(),

                current.name(),

                current.description(),

                current.quantity(),

                current.status(),

                qrCodeUrl,

                newQrToken,

                current.createdAt(),

                Instant.now()

        );

        return batchRepository.save(updated);

    }

    public Batch ensureQrCode(UUID batchId) {
        Batch current = batchRepository.findById(batchId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy lô sản xuất"));
        return ensureQrForBatch(current);
    }

    private Batch ensureQrForBatch(Batch current) {
        if (current.qrCodeUrl() != null && !current.qrCodeUrl().isBlank()) return current;
        String token = current.qrToken() != null && !current.qrToken().isBlank()
                ? current.qrToken() : UUID.randomUUID().toString().replace("-", "");
        String qrCodeUrl = qrCodeGenerator.generateQrCode(frontendUrl + "/trace/" + current.id(),
                "qr_batch_" + current.id());
        if (qrCodeUrl == null || qrCodeUrl.isBlank()) return current;
        return batchRepository.save(new Batch(current.id(), current.artisanId(), current.quoteRequestId(), current.name(),
                current.description(), current.quantity(), current.status(), qrCodeUrl, token,
                current.createdAt(), Instant.now()));
    }

    // Production Logs

    public ProductionLog addLog(Caller caller, UUID batchId, String stage, String note, List<String> images, Instant timestamp) {

        Batch batch = getBatchDetail(batchId);

        checkArtisanOwnership(caller, batch.artisanId());

        ProductionLog log = new ProductionLog(

                UUID.randomUUID(),

                batchId,

                stage,

                note,

                images != null ? images : List.of(),

                timestamp != null ? timestamp : Instant.now(),

                Instant.now()

        );

        ProductionLog savedLog = logRepository.save(log);

        List<ProductionLog> allLogs = logRepository.findByBatchIdOrderByLoggedAtAsc(batchId);
        if (allLogs.size() >= 6 && batch.status() != BatchStatus.COMPLETED) {
            Batch completedBatch = new Batch(
                    batch.id(), batch.artisanId(), batch.quoteRequestId(), batch.name(),
                    batch.description(), batch.quantity(), BatchStatus.COMPLETED,
                    batch.qrCodeUrl(), batch.qrToken(), batch.createdAt(), Instant.now()
            );
            batchRepository.save(completedBatch);
            createOrderForCompletedBatch(completedBatch, caller);
        }

        return savedLog;

    }

    private void createOrderForCompletedBatch(Batch batch, Caller caller) {
        if (orderRepository == null) return;
        ArtisanProfile artisan = artisanRepository.findById(batch.artisanId()).orElse(null);
        UUID buyerId = caller.requireUserId();
        BigDecimal totalAmount = BigDecimal.ZERO;
        String shippingAddress = artisan != null ? "Xưởng gốm " + artisan.workshopName() : "Xưởng gốm Bát Tràng";

        if (batch.quoteRequestId() != null && quoteRepository != null) {
            var quoteOpt = quoteRepository.findById(batch.quoteRequestId());
            if (quoteOpt.isPresent()) {
                var quote = quoteOpt.get();
                buyerId = quote.buyerId();
                shippingAddress = "Theo yêu cầu báo giá: " + quote.title();
                if (quote.acceptedBidId() != null && bidRepository != null) {
                    var bidOpt = bidRepository.findById(quote.acceptedBidId());
                    if (bidOpt.isPresent()) {
                        totalAmount = bidOpt.get().totalPrice();
                    }
                }
            }
        }

        int qty = Math.max(1, batch.quantity());
        BigDecimal unitPrice = totalAmount.compareTo(BigDecimal.ZERO) > 0
                ? totalAmount.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        UUID orderId = UUID.randomUUID();
        OrderItem item = new OrderItem(
                UUID.randomUUID(),
                orderId,
                null,
                batch.artisanId(),
                batch.name(),
                unitPrice,
                qty
        );
        Order order = new Order(
                orderId,
                buyerId,
                shippingAddress,
                "COD",
                "Đơn hàng tự động chuyển từ lô hoàn thành 6 công đoạn: " + batch.name(),
                OrderStatus.PENDING,
                totalAmount,
                null,
                List.of(item),
                Instant.now(),
                Instant.now(),
                batch.id()
        );
        Order savedOrder = orderRepository.save(order);

        if (notificationService != null) {
            if (artisan != null) {
                notificationService.notify(
                        artisan.userId(),
                        "Lô hàng đã hoàn thành 6 công đoạn & chuyển thành đơn hàng",
                        "Lô \"" + batch.name() + "\" đã chuyển sang danh sách đơn hàng (#" + savedOrder.id().toString().substring(0, 8) + ").",
                        "ORDER",
                        savedOrder.id(),
                        "/dashboard/artisan/orders"
                );
            }
            if (batch.quoteRequestId() != null) {
                notificationService.notify(
                        buyerId,
                        "Sản phẩm của bạn đã hoàn thành 6 công đoạn chế tác",
                        "Lô \"" + batch.name() + "\" đã chuyển sang đơn hàng #" + savedOrder.id().toString().substring(0, 8) + ".",
                        "ORDER",
                        savedOrder.id(),
                        "/orders"
                );
            }
            if (userRepository != null) {
                userRepository.findAll("ADMIN", 1, 20, null).forEach(admin ->
                        notificationService.notify(
                                admin.id(),
                                "Có đơn hàng mới từ lô hoàn thành 6 công đoạn",
                                "Lô \"" + batch.name() + "\" đã hoàn thành và tạo đơn #" + savedOrder.id().toString().substring(0, 8) + ".",
                                "ORDER",
                                savedOrder.id(),
                                "/dashboard/admin/orders"
                        )
                );
            }
        }
    }

    public List<ProductionLog> getLogs(UUID batchId) {

        // Public endpoint qua QR code

        return logRepository.findByBatchIdOrderByLoggedAtAsc(batchId);

    }

    public ProductionLog updateLog(Caller caller, UUID batchId, UUID logId, String note, List<String> images) {

        Batch batch = getBatchDetail(batchId);

        checkArtisanOwnership(caller, batch.artisanId());

        ProductionLog current = logRepository.findById(logId)

                .orElseThrow(() -> new NotFoundException("Không tìm thấy nhật ký sản xuất"));

        ProductionLog updated = new ProductionLog(

                current.id(),

                current.batchId(),

                current.stage(),

                note != null ? note : current.note(),

                images != null ? images : current.images(),

                current.loggedAt(),

                current.createdAt()

        );

        return logRepository.save(updated);

    }

    public void deleteLog(Caller caller, UUID batchId, UUID logId) {

        Batch batch = getBatchDetail(batchId);

        checkArtisanOwnership(caller, batch.artisanId());

        logRepository.deleteById(logId);

    }

    public void addLogImages(Caller caller, UUID batchId, UUID logId, List<String> newImages) {

        Batch batch = getBatchDetail(batchId);

        checkArtisanOwnership(caller, batch.artisanId());

        ProductionLog current = logRepository.findById(logId)

                .orElseThrow(() -> new NotFoundException("Không tìm thấy mốc nhật ký"));

        List<String> images = new ArrayList<>(current.images() != null ? current.images() : List.of());

        images.addAll(newImages);

        ProductionLog updated = new ProductionLog(

                current.id(),

                current.batchId(),

                current.stage(),

                current.note(),

                images,

                current.loggedAt(),

                current.createdAt()

        );

        logRepository.save(updated);

    }

    private void checkArtisanOwnership(Caller caller, UUID artisanId) {

        if (caller.isAdmin()) return;

        UUID userId = caller.requireUserId();

        ArtisanProfile artisan = artisanRepository.findByUserId(userId)

                .orElseThrow(() -> new ForbiddenException("Bạn không có quyền thao tác trên lô sản xuất này"));

        if (!artisan.id().equals(artisanId)) {

            throw new ForbiddenException("Lô sản xuất không thuộc xưởng của bạn");

        }

    }

}

