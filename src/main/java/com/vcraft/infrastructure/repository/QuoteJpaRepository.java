package com.vcraft.infrastructure.repository;

import com.vcraft.infrastructure.entity.QuoteRequestEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuoteJpaRepository extends JpaRepository<QuoteRequestEntity, UUID> {
    @Query("SELECT q FROM QuoteRequestEntity q WHERE q.buyerId = :buyerId AND (:status IS NULL OR q.status = :status)")
    Page<QuoteRequestEntity> findByBuyerIdAndStatus(@Param("buyerId") UUID buyerId, @Param("status") String status, Pageable pageable);

    @Query("SELECT COUNT(q) FROM QuoteRequestEntity q WHERE q.buyerId = :buyerId AND (:status IS NULL OR q.status = :status)")
    long countByBuyerIdAndStatus(@Param("buyerId") UUID buyerId, @Param("status") String status);

    @Query("SELECT q FROM QuoteRequestEntity q WHERE (:status IS NULL OR q.status = :status) AND (q.status IN ('SENT', 'BIDDING') OR (q.status IN ('ACCEPTED', 'IN_PRODUCTION', 'DELIVERED', 'CLOSED') AND EXISTS (SELECT b.id FROM BidEntity b WHERE b.quoteRequestId = q.id AND b.artisanId = :artisanId AND b.status = 'ACCEPTED')))")
    Page<QuoteRequestEntity> findIncomingForArtisans(@Param("artisanId") UUID artisanId, @Param("status") String status, Pageable pageable);

    @Query("SELECT COUNT(q) FROM QuoteRequestEntity q WHERE (:status IS NULL OR q.status = :status) AND (q.status IN ('SENT', 'BIDDING') OR (q.status IN ('ACCEPTED', 'IN_PRODUCTION', 'DELIVERED', 'CLOSED') AND EXISTS (SELECT b.id FROM BidEntity b WHERE b.quoteRequestId = q.id AND b.artisanId = :artisanId AND b.status = 'ACCEPTED')))")
    long countIncomingForArtisans(@Param("artisanId") UUID artisanId, @Param("status") String status);

    @Query("SELECT q FROM QuoteRequestEntity q WHERE (:status IS NULL OR q.status = :status)")
    Page<QuoteRequestEntity> findAllByStatus(@Param("status") String status, Pageable pageable);

    @Query("SELECT COUNT(q) FROM QuoteRequestEntity q WHERE (:status IS NULL OR q.status = :status)")
    long countAllByStatus(@Param("status") String status);
}
