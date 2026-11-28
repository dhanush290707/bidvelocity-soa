package com.bidvelocity.wallet.repository;

import com.bidvelocity.wallet.entity.SettlementRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SettlementRecordRepository extends JpaRepository<SettlementRecord, Long> {
    Optional<SettlementRecord> findByAuctionId(Long auctionId);
    List<SettlementRecord> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    List<SettlementRecord> findByWinnerIdOrderByCreatedAtDesc(Long winnerId);
}
