package com.vcraft.domain.service;



import com.vcraft.domain.exception.ConflictException;

import com.vcraft.domain.exception.ForbiddenException;

import com.vcraft.domain.exception.InvalidInputException;

import com.vcraft.domain.exception.NotFoundException;

import com.vcraft.domain.model.ArtisanProfile;
import com.vcraft.domain.model.ArtisanStatus;

import com.vcraft.domain.model.Bid;

import com.vcraft.domain.model.BidStatus;

import com.vcraft.domain.model.Caller;

import com.vcraft.domain.model.OrderStatus;

import com.vcraft.domain.model.QuoteRequest;

import com.vcraft.domain.model.QuoteStatus;

import com.vcraft.domain.repository.ArtisanRepository;

import com.vcraft.domain.repository.BatchRepository;

import com.vcraft.domain.repository.BidRepository;

import com.vcraft.domain.repository.OrderRepository;

import com.vcraft.domain.repository.QuoteRepository;

import java.math.BigDecimal;

import java.time.Instant;

import java.util.List;

import java.util.UUID;



public class QuoteService {



    public record QuoteWithBids(QuoteRequest quote, List<Bid> bids) {}



    private final QuoteRepository quoteRepository;

    private final BidRepository bidRepository;

    private final ArtisanRepository artisanRepository;

    private final NotificationService notificationService;

    private final OrderRepository orderRepository;

    private final BatchRepository batchRepository;



    public QuoteService(QuoteRepository quoteRepository,

                        BidRepository bidRepository,

                        ArtisanRepository artisanRepository) {

        this(quoteRepository, bidRepository, artisanRepository, null);

    }



    public QuoteService(QuoteRepository quoteRepository,

                        BidRepository bidRepository,

                        ArtisanRepository artisanRepository,

                        NotificationService notificationService) {

        this(quoteRepository, bidRepository, artisanRepository, notificationService, null, null);

    }



    public QuoteService(QuoteRepository quoteRepository,

                        BidRepository bidRepository,

                        ArtisanRepository artisanRepository,

                        NotificationService notificationService,

                        OrderRepository orderRepository,

                        BatchRepository batchRepository) {

        this.quoteRepository = quoteRepository;

        this.bidRepository = bidRepository;

        this.artisanRepository = artisanRepository;

        this.notificationService = notificationService;

        this.orderRepository = orderRepository;

        this.batchRepository = batchRepository;

    }



    public List<QuoteRequest> getMyQuotes(Caller caller, String status, int page, int limit) {

        UUID buyerId = caller.requireUserId();

        QuoteStatus quoteStatus = parseStatus(status);

        return quoteRepository.findByBuyerId(buyerId, quoteStatus, page, limit);

    }



    public long countMyQuotes(Caller caller, String status) {

        UUID buyerId = caller.requireUserId();

        QuoteStatus quoteStatus = parseStatus(status);

        return quoteRepository.countByBuyerId(buyerId, quoteStatus);

    }



    public QuoteRequest createQuote(Caller caller, String title, String description, int quantity,

                                    String unit, Instant deadline, UUID categoryId, List<UUID> targetArtisanIds) {

        UUID buyerId = caller.requireUserId();



        QuoteRequest quote = new QuoteRequest(

                UUID.randomUUID(),

                buyerId,

                categoryId,

                title,

                description,

                quantity > 0 ? quantity : 1,

                unit != null ? unit : "cái",

                deadline != null ? deadline : Instant.now().plusSeconds(86400 * 30),

                QuoteStatus.DRAFT,

                targetArtisanIds != null ? targetArtisanIds : List.of(),

                null,

                List.of(),

                null,

                0,

                Instant.now(),

                Instant.now()

        );

        return quoteRepository.save(quote);

    }



    public QuoteWithBids getQuoteDetail(Caller caller, UUID quoteId) {

        QuoteRequest quote = quoteRepository.findById(quoteId)

                .orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu báo giá"));



        if (!caller.isAdmin()) {

            UUID userId = caller.requireUserId();

            if (caller.isBuyer()) {

                if (!quote.buyerId().equals(userId)) {

                    throw new ForbiddenException("Bạn không có quyền xem yêu cầu báo giá của người khác");

                }

            } else if (caller.isArtisan()) {

                if (quote.status() == QuoteStatus.DRAFT) {

                    throw new ForbiddenException("Yêu cầu báo giá đang ở trạng thái bản nháp của khách hàng");

                }

                ArtisanProfile artisan = artisanRepository.findByUserId(userId)

                        .orElseThrow(() -> new ForbiddenException("Chưa có hồ sơ nghệ nhân"));

                if (quote.targetArtisanIds() != null && !quote.targetArtisanIds().isEmpty()

                        && !quote.targetArtisanIds().contains(artisan.id())) {

                    throw new ForbiddenException("Yêu cầu báo giá này không được gửi tới xưởng của bạn");

                }

            } else {

                throw new ForbiddenException("Bạn không có quyền xem yêu cầu báo giá này");

            }

        }



        List<Bid> bids = bidRepository.findByQuoteRequestId(quoteId);

        // Bảo mật giá thầu: Nghệ nhân chỉ thấy giá thầu của xưởng mình
        if (caller.isArtisan() && !caller.isAdmin()) {
            UUID userId = caller.requireUserId();
            ArtisanProfile artisan = artisanRepository.findByUserId(userId).orElse(null);
            if (artisan != null) {
                bids = bids.stream()
                        .filter(b -> b.artisanId().equals(artisan.id()))
                        .toList();
            } else {
                bids = List.of();
            }
        }

        return new QuoteWithBids(quote, bids);

    }



    public QuoteRequest updateDraftQuote(Caller caller, UUID quoteId, String title,

                                         String description, Integer quantity, Instant deadline) {

        QuoteRequest current = getQuote(quoteId);

        checkBuyerOwnership(caller, current.buyerId());



        if (current.status() != QuoteStatus.DRAFT) {

            throw new ConflictException("Chỉ có thể chỉnh sửa yêu cầu báo giá khi còn ở trạng thái Bản nháp (Draft)");

        }



        QuoteRequest updated = new QuoteRequest(

                current.id(),

                current.buyerId(),

                current.categoryId(),

                title != null ? title : current.title(),

                description != null ? description : current.description(),

                quantity != null && quantity > 0 ? quantity : current.quantity(),

                current.unit(),

                deadline != null ? deadline : current.deadline(),

                current.status(),

                current.targetArtisanIds(),

                current.deliveryNote(),

                current.deliveryImages(),

                current.acceptedBidId(),

                current.version() + 1,

                current.createdAt(),

                Instant.now()

        );

        QuoteRequest saved = quoteRepository.save(updated);
        if (notificationService != null) {
            List<ArtisanProfile> targets = (saved.targetArtisanIds() != null && !saved.targetArtisanIds().isEmpty())
                    ? saved.targetArtisanIds().stream()
                            .map(id -> artisanRepository.findById(id).orElse(null))
                            .filter(a -> a != null)
                            .toList()
                    : artisanRepository.findAllApproved(1, 50, null, null);
            for (ArtisanProfile art : targets) {
                notificationService.notify(
                        art.userId(),
                        "Có yêu cầu báo giá sỉ mới",
                        "Yêu cầu \"" + saved.title() + "\" (" + saved.quantity() + " " + saved.unit() + ") đang chờ xưởng chào giá.",
                        "QUOTE",
                        saved.id(),
                        "/quote/" + saved.id()
                );
            }
        }
        return saved;

    }



    public QuoteRequest submitQuote(Caller caller, UUID quoteId) {

        QuoteRequest current = getQuote(quoteId);

        checkBuyerOwnership(caller, current.buyerId());



        if (!current.canBeSubmitted()) {

            throw new ConflictException("Yêu cầu báo giá đã được gửi hoặc không ở trạng thái Bản nháp");

        }



        QuoteRequest updated = new QuoteRequest(

                current.id(),

                current.buyerId(),

                current.categoryId(),

                current.title(),

                current.description(),

                current.quantity(),

                current.unit(),

                current.deadline(),

                QuoteStatus.SENT,

                current.targetArtisanIds(),

                current.deliveryNote(),

                current.deliveryImages(),

                current.acceptedBidId(),

                current.version() + 1,

                current.createdAt(),

                Instant.now()

        );

        QuoteRequest saved = quoteRepository.save(updated);
        if (notificationService != null) {
            List<ArtisanProfile> targets = (saved.targetArtisanIds() != null && !saved.targetArtisanIds().isEmpty())
                    ? saved.targetArtisanIds().stream()
                            .map(id -> artisanRepository.findById(id).orElse(null))
                            .filter(a -> a != null)
                            .toList()
                    : artisanRepository.findAllApproved(1, 50, null, null);
            for (ArtisanProfile art : targets) {
                notificationService.notify(
                        art.userId(),
                        "Có yêu cầu báo giá sỉ mới",
                        "Yêu cầu \"" + saved.title() + "\" (" + saved.quantity() + " " + saved.unit() + ") đang chờ xưởng chào giá.",
                        "QUOTE",
                        saved.id(),
                        "/quote/" + saved.id()
                );
            }
        }
        return saved;

    }



    public void deleteDraftQuote(Caller caller, UUID quoteId) {

        QuoteRequest current = getQuote(quoteId);

        checkBuyerOwnership(caller, current.buyerId());



        if (current.status() != QuoteStatus.DRAFT) {

            throw new ConflictException("Chỉ có thể hủy yêu cầu khi còn ở trạng thái Bản nháp");

        }

        quoteRepository.deleteById(quoteId);

    }



    public List<QuoteRequest> getIncomingQuotesForArtisan(Caller caller, String status, int page, int limit) {

        UUID userId = caller.requireUserId();

        ArtisanProfile artisan = artisanRepository.findByUserId(userId)

                .orElseThrow(() -> new ForbiddenException("Chưa có hồ sơ nghệ nhân"));



        QuoteStatus quoteStatus = parseStatus(status);

        return quoteRepository.findIncomingForArtisan(artisan.id(), quoteStatus, page, limit);

    }



    public Bid placeBid(Caller caller, UUID quoteId, BigDecimal pricePerUnit, BigDecimal totalPrice,

                        int estimatedDays, String note, String deliveryTerms) {

        QuoteRequest quote = getQuote(quoteId);

        if (!quote.canReceiveBids()) {

            throw new ConflictException("Yêu cầu báo giá hiện không trong thời gian tiếp nhận chào giá");

        }



        UUID userId = caller.requireUserId();

        ArtisanProfile artisan = artisanRepository.findByUserId(userId)

                .orElseThrow(() -> new ForbiddenException("Chỉ nghệ nhân mới được đặt giá thầu"));



        if (artisan.status() != ArtisanStatus.APPROVED) {

            throw new ForbiddenException("Hồ sơ xưởng gốm của bạn đang chờ duyệt hoặc đã bị khóa. Chỉ nghệ nhân được duyệt mới có thể tham gia chào giá.");

        }



        bidRepository.findByQuoteRequestIdAndArtisanId(quoteId, artisan.id())

                .ifPresent(existing -> {

                    throw new ConflictException("Bạn đã gửi chào giá cho yêu cầu này rồi. Vui lòng chỉnh sửa giá thầu hiện tại.");

                });



        Bid bid = new Bid(

                UUID.randomUUID(),

                quoteId,

                artisan.id(),

                pricePerUnit,

                totalPrice != null ? totalPrice : pricePerUnit.multiply(BigDecimal.valueOf(quote.quantity())),

                estimatedDays,

                note,

                deliveryTerms,

                BidStatus.PENDING,

                Instant.now(),

                Instant.now()

        );

        Bid savedBid = bidRepository.save(bid);



        if (quote.status() == QuoteStatus.SENT) {

            QuoteRequest updatedQuote = new QuoteRequest(

                    quote.id(), quote.buyerId(), quote.categoryId(), quote.title(), quote.description(),

                    quote.quantity(), quote.unit(), quote.deadline(), QuoteStatus.BIDDING,

                    quote.targetArtisanIds(), quote.deliveryNote(), quote.deliveryImages(),

                    quote.acceptedBidId(), quote.version() + 1, quote.createdAt(), Instant.now()

            );

            quoteRepository.save(updatedQuote);

        }

        if (notificationService != null) {
            notificationService.notify(
                    quote.buyerId(),
                    "Có chào giá mới từ xưởng gốm",
                    "Xưởng \"" + artisan.workshopName() + "\" vừa gửi báo giá cho yêu cầu \"" + quote.title() + "\".",
                    "BID",
                    quoteId,
                    "/quote/" + quoteId
            );
        }

        return savedBid;

    }



    public Bid updateBid(Caller caller, UUID quoteId, UUID bidId, BigDecimal pricePerUnit,

                         Integer estimatedDays, String note) {

        Bid current = bidRepository.findById(bidId)

                .orElseThrow(() -> new NotFoundException("Không tìm thấy giá thầu"));



        checkArtisanOwnership(caller, current.artisanId());



        if (current.status() != BidStatus.PENDING) {

            throw new ConflictException("Không thể sửa giá thầu đã được chấp thuận hoặc từ chối");

        }



        QuoteRequest quote = getQuote(quoteId);

        BigDecimal newTotal = pricePerUnit != null ? pricePerUnit.multiply(BigDecimal.valueOf(quote.quantity())) : current.totalPrice();



        Bid updated = new Bid(

                current.id(),

                current.quoteRequestId(),

                current.artisanId(),

                pricePerUnit != null ? pricePerUnit : current.pricePerUnit(),

                newTotal,

                estimatedDays != null ? estimatedDays : current.estimatedDays(),

                note != null ? note : current.note(),

                current.deliveryTerms(),

                current.status(),

                current.createdAt(),

                Instant.now()

        );

        return bidRepository.save(updated);

    }



    public void acceptBid(Caller caller, UUID quoteId, UUID bidId) {

        QuoteRequest quote = getQuote(quoteId);

        checkBuyerOwnership(caller, quote.buyerId());



        if (quote.status() != QuoteStatus.SENT && quote.status() != QuoteStatus.BIDDING) {

            throw new ConflictException("Yêu cầu báo giá đã chốt hoặc không ở trạng thái nhận thầu");

        }



        Bid bid = bidRepository.findById(bidId)

                .orElseThrow(() -> new NotFoundException("Không tìm thấy giá thầu được chọn"));



        if (!bid.quoteRequestId().equals(quoteId)) {

            throw new InvalidInputException("Giá thầu không thuộc về yêu cầu báo giá này");

        }



        // Chấp thuận bid này

        Bid accepted = new Bid(

                bid.id(), bid.quoteRequestId(), bid.artisanId(), bid.pricePerUnit(),

                bid.totalPrice(), bid.estimatedDays(), bid.note(), bid.deliveryTerms(),

                BidStatus.ACCEPTED, bid.createdAt(), Instant.now()

        );

        bidRepository.save(accepted);



        // Từ chối tất cả các bid khác

        bidRepository.updateStatusForOtherBids(quoteId, bidId, BidStatus.REJECTED);



        // Chuyển QuoteRequest sang IN_PRODUCTION

        QuoteRequest updatedQuote = new QuoteRequest(

                quote.id(), quote.buyerId(), quote.categoryId(), quote.title(), quote.description(),

                quote.quantity(), quote.unit(), quote.deadline(), QuoteStatus.IN_PRODUCTION,

                quote.targetArtisanIds(), quote.deliveryNote(), quote.deliveryImages(),

                bidId, quote.version() + 1, quote.createdAt(), Instant.now()

        );

        quoteRepository.save(updatedQuote);

        if (notificationService != null) {
            artisanRepository.findById(bid.artisanId()).ifPresent(winArt ->
                    notificationService.notify(
                            winArt.userId(),
                            "Chào giá của bạn đã được chấp thuận",
                            "Khách hàng đã chọn xưởng của bạn cho yêu cầu \"" + quote.title() + "\". Đơn chuyển sang Đang sản xuất.",
                            "BID",
                            quoteId,
                            "/quote/" + quoteId
                    )
            );
            bidRepository.findByQuoteRequestId(quoteId).stream()
                    .filter(b -> !b.id().equals(bidId))
                    .forEach(other -> artisanRepository.findById(other.artisanId()).ifPresent(otherArt ->
                            notificationService.notify(
                                    otherArt.userId(),
                                    "Yêu cầu báo giá đã chốt xưởng khác",
                                    "Khách hàng đã chọn đơn vị khác cho yêu cầu \"" + quote.title() + "\".",
                                    "BID",
                                    quoteId,
                                    "/quote/" + quoteId
                            )
                    ));
        }

    }



    public void rejectBid(Caller caller, UUID quoteId, UUID bidId) {

        QuoteRequest quote = getQuote(quoteId);

        checkBuyerOwnership(caller, quote.buyerId());



        Bid bid = bidRepository.findById(bidId)

                .orElseThrow(() -> new NotFoundException("Không tìm thấy giá thầu"));



        Bid rejected = new Bid(

                bid.id(), bid.quoteRequestId(), bid.artisanId(), bid.pricePerUnit(),

                bid.totalPrice(), bid.estimatedDays(), bid.note(), bid.deliveryTerms(),

                BidStatus.REJECTED, bid.createdAt(), Instant.now()

        );

        bidRepository.save(rejected);

    }



    public QuoteRequest markDelivered(Caller caller, UUID quoteId, String deliveryNote, List<String> deliveryImages) {

        QuoteRequest quote = getQuote(quoteId);

        if (quote.status() != QuoteStatus.IN_PRODUCTION) {

            throw new ConflictException("Đơn hàng không ở trạng thái Đang sản xuất (InProduction)");

        }



        // Kiểm tra xem nghệ nhân trúng thầu có phải là caller này không

        if (quote.acceptedBidId() != null) {

            Bid bid = bidRepository.findById(quote.acceptedBidId()).orElse(null);

            if (bid != null) {

                checkArtisanOwnership(caller, bid.artisanId());

            }

        }



        QuoteRequest updated = new QuoteRequest(

                quote.id(), quote.buyerId(), quote.categoryId(), quote.title(), quote.description(),

                quote.quantity(), quote.unit(), quote.deadline(), QuoteStatus.DELIVERED,

                quote.targetArtisanIds(), deliveryNote, deliveryImages != null ? deliveryImages : List.of(),

                quote.acceptedBidId(), quote.version() + 1, quote.createdAt(), Instant.now()

        );

        QuoteRequest saved = quoteRepository.save(updated);
        if (notificationService != null) {
            notificationService.notify(
                    quote.buyerId(),
                    "Đơn hàng báo giá đã được giao",
                    "Xưởng đã đánh dấu hoàn thành và giao hàng cho yêu cầu \"" + quote.title() + "\". Vui lòng xác nhận nhận hàng.",
                    "QUOTE",
                    quoteId,
                    "/quote/" + quoteId
            );
        }
        return saved;

    }



    public QuoteRequest confirmDelivery(Caller caller, UUID quoteId) {

        QuoteRequest quote = getQuote(quoteId);

        checkBuyerOwnership(caller, quote.buyerId());



        if (quote.status() != QuoteStatus.DELIVERED) {

            throw new ConflictException("Đơn hàng chưa được nghệ nhân đánh dấu giao hàng");

        }



        QuoteRequest updated = new QuoteRequest(

                quote.id(), quote.buyerId(), quote.categoryId(), quote.title(), quote.description(),

                quote.quantity(), quote.unit(), quote.deadline(), QuoteStatus.CLOSED,

                quote.targetArtisanIds(), quote.deliveryNote(), quote.deliveryImages(),

                quote.acceptedBidId(), quote.version() + 1, quote.createdAt(), Instant.now()

        );

        QuoteRequest saved = quoteRepository.save(updated);
        completeLinkedOrders(quoteId);
        if (notificationService != null && quote.acceptedBidId() != null) {
            bidRepository.findById(quote.acceptedBidId()).ifPresent(bid ->
                    artisanRepository.findById(bid.artisanId()).ifPresent(art ->
                            notificationService.notify(
                                    art.userId(),
                                    "Khách hàng đã xác nhận nhận hàng",
                                    "Đơn báo giá \"" + quote.title() + "\" đã hoàn tất (CLOSED).",
                                    "QUOTE",
                                    quoteId,
                                    "/quote/" + quoteId
                            )
                    )
            );
        }
        return saved;

    }



    /**
     * Khách xác nhận nhận hàng cho yêu cầu: các đơn đã giao (DELIVERED) gắn với lô của yêu cầu này chuyển sang COMPLETED.
     */
    private void completeLinkedOrders(UUID quoteId) {
        if (batchRepository == null || orderRepository == null) {
            return;
        }
        batchRepository.findByQuoteRequestId(quoteId).forEach(batch ->
                orderRepository.findByBatchId(batch.id()).stream()
                        .filter(order -> order.status() == OrderStatus.DELIVERED)
                        .forEach(order -> orderRepository.save(order.withStatus(OrderStatus.COMPLETED)))
        );
    }

    private QuoteRequest getQuote(UUID quoteId) {

        return quoteRepository.findById(quoteId)

                .orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu báo giá"));

    }



    private void checkBuyerOwnership(Caller caller, UUID buyerId) {

        if (caller.isAdmin()) return;

        if (!caller.requireUserId().equals(buyerId)) {

            throw new ForbiddenException("Bạn không phải người tạo yêu cầu báo giá này");

        }

    }



    private void checkArtisanOwnership(Caller caller, UUID artisanId) {

        if (caller.isAdmin()) return;

        UUID userId = caller.requireUserId();

        ArtisanProfile artisan = artisanRepository.findByUserId(userId)

                .orElseThrow(() -> new ForbiddenException("Không tìm thấy hồ sơ xưởng gốm"));

        if (!artisan.id().equals(artisanId)) {

            throw new ForbiddenException("Bạn không có quyền thao tác trên giá thầu của xưởng khác");

        }

    }



    private QuoteStatus parseStatus(String status) {

        if (status == null || status.isBlank()) return null;

        try {

            return QuoteStatus.valueOf(status.toUpperCase());

        } catch (Exception e) {

            return null;

        }

    }

}

