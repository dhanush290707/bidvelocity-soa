package com.bidvelocity.wallet.repository;

import com.bidvelocity.wallet.entity.EscrowLock;
import com.bidvelocity.wallet.entity.EscrowStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EscrowLockRepository extends JpaRepository<EscrowLock, Long> {
    Optional<EscrowLock> findByAuctionIdAndUserId(Long auctionId, Long userId);
    List<EscrowLock> findByAuctionId(Long auctionId);
    List<EscrowLock> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<EscrowLock> findByStatus(EscrowStatus status);
}
