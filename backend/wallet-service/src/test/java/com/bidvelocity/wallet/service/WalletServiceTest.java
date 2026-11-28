package com.bidvelocity.wallet.service;

import com.bidvelocity.wallet.dto.*;
import com.bidvelocity.wallet.entity.*;
import com.bidvelocity.wallet.repository.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WalletServiceTest {

    private final WalletAccountRepository accounts = mock(WalletAccountRepository.class);
    private final EscrowLockRepository locks = mock(EscrowLockRepository.class);
    private final WalletTransactionRepository transactions = mock(WalletTransactionRepository.class);
    private final SettlementRecordRepository settlements = mock(SettlementRecordRepository.class);
    private final WalletService service = new WalletService(accounts, locks, transactions, settlements);

    @Test
    void depositAndLockEscrowMovesFundsToLockedBalance() {
        WalletAccount buyer = new WalletAccount(1L, new BigDecimal("50000.00"));
        when(accounts.findByUserId(1L)).thenReturn(Optional.of(buyer));
        when(accounts.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(locks.findByAuctionIdAndUserId(10L, 1L)).thenReturn(Optional.empty());
        when(locks.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(transactions.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());

        EscrowLock lock = service.lockEscrow(1L, new EscrowLockRequest(10L, new BigDecimal("10000.00"), "lock-10-1"));

        assertEquals(EscrowStatus.LOCKED, lock.getStatus());
        assertEquals(new BigDecimal("40000.00"), buyer.getAvailableBalance());
        assertEquals(new BigDecimal("10000.00"), buyer.getLockedBalance());
    }

    @Test
    void auctionClosedAdjustsWinnerEscrowAndQueuesNonWinnerForRefund() {
        WalletAccount winnerWallet = new WalletAccount(1L, new BigDecimal("20000.00"));
        winnerWallet.setLockedBalance(new BigDecimal("10000.00"));

        EscrowLock winnerLock = new EscrowLock(10L, 1L, new BigDecimal("10000.00"));
        winnerLock.setLockId(101L);
        EscrowLock loserLock = new EscrowLock(10L, 4L, new BigDecimal("10000.00"));
        loserLock.setLockId(102L);

        when(locks.findByAuctionId(10L)).thenReturn(List.of(winnerLock, loserLock));
        when(accounts.findByUserId(1L)).thenReturn(Optional.of(winnerWallet));
        when(accounts.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(locks.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(transactions.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(settlements.findByAuctionId(10L)).thenReturn(Optional.empty());
        when(settlements.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SettlementRecord record = service.handleAuctionClosed(
                new AuctionClosedEventRequest(10L, 2L, 1L, new BigDecimal("100000.00"), true));

        assertEquals(EscrowStatus.APPLIED_TO_SETTLEMENT, winnerLock.getStatus());
        assertEquals(EscrowStatus.REFUND_PENDING, loserLock.getStatus());
        assertEquals(new BigDecimal("10000.00"), record.getEscrowAppliedAmount());
        assertEquals(new BigDecimal("90000.00"), record.getNetPayableAmount());
    }

    @Test
    void refundWorkerReturnsPendingEscrowToAvailableBalance() {
        WalletAccount loserWallet = new WalletAccount(4L, new BigDecimal("5000.00"));
        loserWallet.setLockedBalance(new BigDecimal("10000.00"));
        EscrowLock pending = new EscrowLock(10L, 4L, new BigDecimal("10000.00"));
        pending.setLockId(202L);
        pending.setStatus(EscrowStatus.REFUND_PENDING);

        when(locks.findByStatus(EscrowStatus.REFUND_PENDING)).thenReturn(List.of(pending));
        when(transactions.findByIdempotencyKey("refund-202")).thenReturn(Optional.empty());
        when(accounts.findByUserId(4L)).thenReturn(Optional.of(loserWallet));
        when(accounts.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(locks.save(any())).thenAnswer(inv -> inv.getArgument(0));

        int refunded = service.processPendingRefunds();

        assertEquals(1, refunded);
        assertEquals(EscrowStatus.REFUNDED, pending.getStatus());
        assertEquals(new BigDecimal("15000.00"), loserWallet.getAvailableBalance());
        assertEquals(BigDecimal.ZERO.setScale(2), loserWallet.getLockedBalance());
    }

    @Test
    void confirmDeliveryReleasesGrossPayoutToSeller() {
        WalletAccount sellerWallet = new WalletAccount(2L, BigDecimal.ZERO);
        SettlementRecord settlement = new SettlementRecord(
                10L, 1L, 2L,
                new BigDecimal("100000.00"),
                new BigDecimal("10000.00"),
                new BigDecimal("90000.00"));
        settlement.setStatus(SettlementStatus.AWAITING_DELIVERY_CONFIRMATION);

        when(settlements.findByAuctionId(10L)).thenReturn(Optional.of(settlement));
        when(transactions.findByIdempotencyKey("payout-auction-10")).thenReturn(Optional.empty());
        when(accounts.findByUserId(2L)).thenReturn(Optional.of(sellerWallet));
        when(accounts.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(settlements.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SettlementRecord released = service.confirmDeliveryAndRelease(10L, 1L, "ROLE_BUYER");

        assertEquals(SettlementStatus.RELEASED_TO_SELLER, released.getStatus());
        assertEquals(new BigDecimal("100000.00"), sellerWallet.getAvailableBalance());
    }
}
