package com.bidvelocity.wallet.controller;

import com.bidvelocity.wallet.dto.AuctionClosedEventRequest;
import com.bidvelocity.wallet.dto.PaymentClearedEventRequest;
import com.bidvelocity.wallet.entity.SettlementRecord;
import com.bidvelocity.wallet.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.util.Map;

@RestController
@RequestMapping("/internal/wallets")
public class InternalWalletController {

    private final WalletService walletService;

    @Value("${bidvelocity.security.internal-secret:bidvelocity-internal-secure-secret-2026}")
    private String internalSecret;

    public InternalWalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    private void verifyInternalSecret(String secretHeader) {
        if (secretHeader == null || !MessageDigest.isEqual(secretHeader.getBytes(), internalSecret.getBytes())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: invalid internal service secret");
        }
    }

    @GetMapping("/escrow/check")
    public ResponseEntity<Map<String, Object>> checkEscrow(
            @RequestParam Long auctionId,
            @RequestParam Long userId,
            @RequestHeader(value = "X-Internal-Secret", required = false) String secretHeader) {
        verifyInternalSecret(secretHeader);
        boolean active = walletService.hasActiveEscrow(auctionId, userId);
        return ResponseEntity.ok(Map.of(
                "auctionId", auctionId,
                "userId", userId,
                "hasActiveEscrow", active
        ));
    }

    @PostMapping("/events/auction-closed")
    public ResponseEntity<Map<String, Object>> onAuctionClosed(
            @Valid @RequestBody AuctionClosedEventRequest event,
            @RequestHeader(value = "X-Internal-Secret", required = false) String secretHeader) {
        verifyInternalSecret(secretHeader);
        SettlementRecord settlement = walletService.handleAuctionClosed(event);
        if (settlement == null) {
            return ResponseEntity.ok(Map.of(
                    "auctionId", event.getAuctionId(),
                    "escrowAppliedAmount", BigDecimal.ZERO,
                    "netPayableAmount", BigDecimal.ZERO
            ));
        }
        return ResponseEntity.ok(Map.of(
                "auctionId", settlement.getAuctionId(),
                "settlementId", settlement.getSettlementId(),
                "escrowAppliedAmount", settlement.getEscrowAppliedAmount(),
                "netPayableAmount", settlement.getNetPayableAmount(),
                "status", settlement.getStatus().name()
        ));
    }

    @PostMapping("/events/payment-cleared")
    public ResponseEntity<Map<String, Object>> onPaymentCleared(
            @Valid @RequestBody PaymentClearedEventRequest event,
            @RequestHeader(value = "X-Internal-Secret", required = false) String secretHeader) {
        verifyInternalSecret(secretHeader);
        SettlementRecord settlement = walletService.handlePaymentCleared(event);
        return ResponseEntity.ok(Map.of(
                "auctionId", settlement.getAuctionId(),
                "status", settlement.getStatus().name()
        ));
    }
}
