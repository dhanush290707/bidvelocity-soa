package com.bidvelocity.wallet.controller;

import com.bidvelocity.wallet.dto.DepositRequest;
import com.bidvelocity.wallet.dto.EscrowLockRequest;
import com.bidvelocity.wallet.dto.WalletSummaryResponse;
import com.bidvelocity.wallet.entity.EscrowLock;
import com.bidvelocity.wallet.entity.SettlementRecord;
import com.bidvelocity.wallet.service.WalletService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/wallets")
@CrossOrigin(origins = "*")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping("/me")
    public ResponseEntity<WalletSummaryResponse> getMyWallet(
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        Long userId = authenticatedUserId(userIdHeader);
        return ResponseEntity.ok(walletService.getWalletSummary(userId));
    }

    @PostMapping("/deposit")
    public ResponseEntity<WalletSummaryResponse> deposit(
            @Valid @RequestBody DepositRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        Long userId = authenticatedUserId(userIdHeader);
        return ResponseEntity.ok(walletService.deposit(userId, request));
    }

    @PostMapping("/escrow/lock")
    public ResponseEntity<EscrowLock> lockEscrow(
            @Valid @RequestBody EscrowLockRequest request,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        Long userId = authenticatedUserId(userIdHeader);
        return ResponseEntity.status(HttpStatus.CREATED).body(walletService.lockEscrow(userId, request));
    }

    @GetMapping("/escrow/auction/{auctionId}")
    public ResponseEntity<Map<String, Object>> getMyEscrowForAuction(
            @PathVariable Long auctionId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader) {
        Long userId = authenticatedUserId(userIdHeader);
        return walletService.getEscrowForAuctionAndUser(auctionId, userId)
                .<ResponseEntity<Map<String, Object>>>map(lock -> ResponseEntity.ok(Map.of(
                        "locked", lock.getStatus().name().equals("LOCKED"),
                        "status", lock.getStatus().name(),
                        "amount", lock.getAmount(),
                        "lockId", lock.getLockId()
                )))
                .orElseGet(() -> ResponseEntity.ok(Map.of(
                        "locked", false,
                        "status", "NONE"
                )));
    }

    @GetMapping("/settlements/auction/{auctionId}")
    public ResponseEntity<SettlementRecord> getSettlementByAuction(@PathVariable Long auctionId) {
        return walletService.getSettlementByAuction(auctionId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No settlement record found for auction " + auctionId));
    }

    @PostMapping("/settlements/{auctionId}/confirm-delivery")
    public ResponseEntity<SettlementRecord> confirmDelivery(
            @PathVariable Long auctionId,
            @RequestHeader(value = "X-User-Id", required = false) String userIdHeader,
            @RequestHeader(value = "X-User-Role", required = false) String userRoleHeader) {
        Long userId = authenticatedUserId(userIdHeader);
        return ResponseEntity.ok(walletService.confirmDeliveryAndRelease(auctionId, userId, userRoleHeader));
    }

    private Long authenticatedUserId(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        try {
            return Long.parseLong(userIdHeader);
        } catch (NumberFormatException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authenticated user identity");
        }
    }
}
