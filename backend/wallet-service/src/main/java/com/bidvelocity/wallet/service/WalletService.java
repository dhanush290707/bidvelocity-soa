package com.bidvelocity.wallet.service;

import com.bidvelocity.wallet.dto.*;
import com.bidvelocity.wallet.entity.*;
import com.bidvelocity.wallet.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class WalletService {

    private static final Logger log = LoggerFactory.getLogger(WalletService.class);

    private final WalletAccountRepository walletAccountRepository;
    private final EscrowLockRepository escrowLockRepository;
    private final WalletTransactionRepository transactionRepository;
    private final SettlementRecordRepository settlementRepository;

    public WalletService(WalletAccountRepository walletAccountRepository,
                         EscrowLockRepository escrowLockRepository,
                         WalletTransactionRepository transactionRepository,
                         SettlementRecordRepository settlementRepository) {
        this.walletAccountRepository = walletAccountRepository;
        this.escrowLockRepository = escrowLockRepository;
        this.transactionRepository = transactionRepository;
        this.settlementRepository = settlementRepository;
    }

    @Transactional
    public WalletAccount getOrCreateWallet(Long userId) {
        return walletAccountRepository.findByUserId(userId)
                .orElseGet(() -> walletAccountRepository.save(new WalletAccount(userId, BigDecimal.ZERO)));
    }

    @Transactional
    public WalletSummaryResponse getWalletSummary(Long userId) {
        WalletAccount account = getOrCreateWallet(userId);
        List<EscrowLock> locks = escrowLockRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<WalletTransaction> txs = transactionRepository.findByUserIdOrderByCreatedAtDesc(userId);

        Map<Long, SettlementRecord> combinedSettlements = new LinkedHashMap<>();
        settlementRepository.findByWinnerIdOrderByCreatedAtDesc(userId)
                .forEach(s -> combinedSettlements.put(s.getSettlementId(), s));
        settlementRepository.findBySellerIdOrderByCreatedAtDesc(userId)
                .forEach(s -> combinedSettlements.put(s.getSettlementId(), s));

        return WalletSummaryResponse.of(account, locks, txs, new ArrayList<>(combinedSettlements.values()));
    }

    @Transactional
    public WalletSummaryResponse deposit(Long userId, DepositRequest request) {
        String key = (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank())
                ? request.getIdempotencyKey().trim()
                : "deposit-" + userId + "-" + UUID.randomUUID();

        Optional<WalletTransaction> existingTx = transactionRepository.findByIdempotencyKey(key);
        if (existingTx.isPresent()) {
            log.info("Idempotent wallet deposit replay for key {}", key);
            return getWalletSummary(userId);
        }

        WalletAccount account = getOrCreateWallet(userId);
        account.setAvailableBalance(account.getAvailableBalance().add(request.getAmount()));
        account.setUpdatedAt(LocalDateTime.now());
        walletAccountRepository.save(account);

        transactionRepository.save(new WalletTransaction(
                key,
                userId,
                null,
                TransactionType.DEPOSIT,
                request.getAmount(),
                account.getAvailableBalance(),
                "Wallet top-up deposit"
        ));

        return getWalletSummary(userId);
    }

    @Transactional
    public EscrowLock lockEscrow(Long userId, EscrowLockRequest request) {
        Optional<EscrowLock> existingLock = escrowLockRepository.findByAuctionIdAndUserId(request.getAuctionId(), userId);
        if (existingLock.isPresent()) {
            EscrowLock lock = existingLock.get();
            if (lock.getStatus() == EscrowStatus.LOCKED) {
                return lock;
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Escrow for auction " + request.getAuctionId() + " is already in state " + lock.getStatus());
        }

        String key = (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank())
                ? request.getIdempotencyKey().trim()
                : "lock-" + request.getAuctionId() + "-" + userId;

        if (transactionRepository.findByIdempotencyKey(key).isPresent()) {
            return escrowLockRepository.findByAuctionIdAndUserId(request.getAuctionId(), userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Escrow lock not found"));
        }

        WalletAccount account = getOrCreateWallet(userId);
        if (account.getAvailableBalance().compareTo(request.getAmount()) < 0) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED,
                    "Insufficient wallet balance. Available: " + account.getAvailableBalance()
                            + ", required participation deposit: " + request.getAmount());
        }

        account.setAvailableBalance(account.getAvailableBalance().subtract(request.getAmount()));
        account.setLockedBalance(account.getLockedBalance().add(request.getAmount()));
        account.setUpdatedAt(LocalDateTime.now());
        walletAccountRepository.save(account);

        EscrowLock lock = escrowLockRepository.save(new EscrowLock(request.getAuctionId(), userId, request.getAmount()));

        transactionRepository.save(new WalletTransaction(
                key,
                userId,
                request.getAuctionId(),
                TransactionType.ESCROW_LOCK,
                request.getAmount(),
                account.getAvailableBalance(),
                "Participation escrow locked for Auction #" + request.getAuctionId()
        ));

        log.info("Locked {} escrow for user {} on auction {}", request.getAmount(), userId, request.getAuctionId());
        return lock;
    }

    public boolean hasActiveEscrow(Long auctionId, Long userId) {
        return escrowLockRepository.findByAuctionIdAndUserId(auctionId, userId)
                .map(lock -> lock.getStatus() == EscrowStatus.LOCKED)
                .orElse(false);
    }

    public Optional<EscrowLock> getEscrowForAuctionAndUser(Long auctionId, Long userId) {
        return escrowLockRepository.findByAuctionIdAndUserId(auctionId, userId);
    }

    public Optional<SettlementRecord> getSettlementByAuction(Long auctionId) {
        return settlementRepository.findByAuctionId(auctionId);
    }

    /**
     * Event handler invoked when an auction closes.
     * - Winner's locked deposit is adjusted against final payable amount.
     * - Non-winners' locks are queued as REFUND_PENDING for the scheduled refund worker.
     */
    @Transactional
    public SettlementRecord handleAuctionClosed(AuctionClosedEventRequest event) {
        List<EscrowLock> locks = escrowLockRepository.findByAuctionId(event.getAuctionId());
        BigDecimal winnerEscrowApplied = BigDecimal.ZERO;

        for (EscrowLock lock : locks) {
            if (lock.getStatus() != EscrowStatus.LOCKED) {
                continue;
            }

            boolean isWinner = event.isReserveMet()
                    && event.getWinnerId() != null
                    && lock.getUserId().equals(event.getWinnerId());

            if (isWinner) {
                WalletAccount winnerAccount = getOrCreateWallet(lock.getUserId());
                BigDecimal releaseFromLocked = winnerAccount.getLockedBalance().min(lock.getAmount());
                winnerAccount.setLockedBalance(winnerAccount.getLockedBalance().subtract(releaseFromLocked));
                winnerAccount.setUpdatedAt(LocalDateTime.now());
                walletAccountRepository.save(winnerAccount);

                lock.setStatus(EscrowStatus.APPLIED_TO_SETTLEMENT);
                lock.setUpdatedAt(LocalDateTime.now());
                escrowLockRepository.save(lock);

                winnerEscrowApplied = lock.getAmount();

                String adjustKey = "adjust-" + event.getAuctionId() + "-" + lock.getUserId();
                if (transactionRepository.findByIdempotencyKey(adjustKey).isEmpty()) {
                    transactionRepository.save(new WalletTransaction(
                            adjustKey,
                            lock.getUserId(),
                            event.getAuctionId(),
                            TransactionType.SETTLEMENT_ADJUSTMENT,
                            lock.getAmount(),
                            winnerAccount.getAvailableBalance(),
                            "Winner escrow deposit applied to Auction #" + event.getAuctionId() + " final settlement"
                    ));
                }
            } else {
                lock.setStatus(EscrowStatus.REFUND_PENDING);
                lock.setUpdatedAt(LocalDateTime.now());
                escrowLockRepository.save(lock);
            }
        }

        if (!event.isReserveMet() || event.getWinnerId() == null || event.getWinningAmount() == null) {
            return null;
        }

        final BigDecimal appliedAmount = winnerEscrowApplied;
        BigDecimal gross = event.getWinningAmount();
        BigDecimal netPayable = gross.subtract(appliedAmount).max(BigDecimal.ZERO);

        SettlementRecord settlement = settlementRepository.findByAuctionId(event.getAuctionId())
                .orElseGet(() -> new SettlementRecord(
                        event.getAuctionId(),
                        event.getWinnerId(),
                        event.getSellerId(),
                        gross,
                        appliedAmount,
                        netPayable
                ));
        settlement.setGrossAmount(gross);
        settlement.setEscrowAppliedAmount(appliedAmount);
        settlement.setNetPayableAmount(netPayable);
        if (netPayable.compareTo(BigDecimal.ZERO) == 0) {
            settlement.setStatus(SettlementStatus.AWAITING_DELIVERY_CONFIRMATION);
        }
        return settlementRepository.save(settlement);
    }

    /**
     * Scheduled refund worker action: moves REFUND_PENDING escrow locks back to buyer available balance.
     */
    @Transactional
    public int processPendingRefunds() {
        List<EscrowLock> pendingLocks = escrowLockRepository.findByStatus(EscrowStatus.REFUND_PENDING);
        int refundedCount = 0;

        for (EscrowLock lock : pendingLocks) {
            String refundKey = "refund-" + lock.getLockId();
            if (transactionRepository.findByIdempotencyKey(refundKey).isPresent()) {
                lock.setStatus(EscrowStatus.REFUNDED);
                lock.setUpdatedAt(LocalDateTime.now());
                escrowLockRepository.save(lock);
                continue;
            }

            WalletAccount account = getOrCreateWallet(lock.getUserId());
            BigDecimal toUnlock = account.getLockedBalance().min(lock.getAmount());
            account.setLockedBalance(account.getLockedBalance().subtract(toUnlock));
            account.setAvailableBalance(account.getAvailableBalance().add(lock.getAmount()));
            account.setUpdatedAt(LocalDateTime.now());
            walletAccountRepository.save(account);

            lock.setStatus(EscrowStatus.REFUNDED);
            lock.setUpdatedAt(LocalDateTime.now());
            escrowLockRepository.save(lock);

            transactionRepository.save(new WalletTransaction(
                    refundKey,
                    lock.getUserId(),
                    lock.getAuctionId(),
                    TransactionType.ESCROW_REFUND,
                    lock.getAmount(),
                    account.getAvailableBalance(),
                    "Automatic escrow refund for Auction #" + lock.getAuctionId()
            ));
            refundedCount++;
            log.info("Refunded escrow lock {} (amount {}) to user {}", lock.getLockId(), lock.getAmount(), lock.getUserId());
        }

        return refundedCount;
    }

    /**
     * Event handler invoked when Payment Service completes winner's remaining payment.
     * Holds funds in AWAITING_DELIVERY_CONFIRMATION until buyer confirms delivery.
     */
    @Transactional
    public SettlementRecord handlePaymentCleared(PaymentClearedEventRequest event) {
        SettlementRecord settlement = settlementRepository.findByAuctionId(event.getAuctionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Settlement record not found for auction " + event.getAuctionId()));

        if (settlement.getStatus() == SettlementStatus.AWAITING_PAYMENT) {
            settlement.setStatus(SettlementStatus.AWAITING_DELIVERY_CONFIRMATION);
            settlement = settlementRepository.save(settlement);
            log.info("Auction {} settlement moved to AWAITING_DELIVERY_CONFIRMATION", event.getAuctionId());
        }
        return settlement;
    }

    /**
     * Confirms delivery and releases full gross amount to the seller's wallet.
     */
    @Transactional
    public SettlementRecord confirmDeliveryAndRelease(Long auctionId, Long actorUserId, String actorRole) {
        SettlementRecord settlement = settlementRepository.findByAuctionId(auctionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Settlement record not found for auction " + auctionId));

        boolean isWinner = settlement.getWinnerId().equals(actorUserId);
        boolean isAdmin = "ROLE_ADMIN".equals(actorRole);
        if (!isWinner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Only the winning buyer or an admin can confirm delivery and release seller payout");
        }

        if (settlement.getStatus() == SettlementStatus.RELEASED_TO_SELLER) {
            return settlement;
        }
        if (settlement.getStatus() != SettlementStatus.AWAITING_DELIVERY_CONFIRMATION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Settlement is not ready for delivery confirmation. Current status: " + settlement.getStatus());
        }

        String payoutKey = "payout-auction-" + auctionId;
        if (transactionRepository.findByIdempotencyKey(payoutKey).isEmpty()) {
            WalletAccount sellerAccount = getOrCreateWallet(settlement.getSellerId());
            sellerAccount.setAvailableBalance(sellerAccount.getAvailableBalance().add(settlement.getGrossAmount()));
            sellerAccount.setUpdatedAt(LocalDateTime.now());
            walletAccountRepository.save(sellerAccount);

            transactionRepository.save(new WalletTransaction(
                    payoutKey,
                    settlement.getSellerId(),
                    auctionId,
                    TransactionType.SELLER_PAYOUT,
                    settlement.getGrossAmount(),
                    sellerAccount.getAvailableBalance(),
                    "Escrow & settlement released for Auction #" + auctionId + " after delivery confirmation"
            ));
        }

        LocalDateTime now = LocalDateTime.now();
        settlement.setDeliveryConfirmedAt(now);
        settlement.setReleasedAt(now);
        settlement.setStatus(SettlementStatus.RELEASED_TO_SELLER);
        return settlementRepository.save(settlement);
    }
}
