package com.bidvelocity.wallet.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Background worker that processes REFUND_PENDING escrow locks for non-winning
 * bidders and unsuccessful auctions.
 */
@Component
public class EscrowRefundScheduler {

    private static final Logger log = LoggerFactory.getLogger(EscrowRefundScheduler.class);

    private final WalletService walletService;

    public EscrowRefundScheduler(WalletService walletService) {
        this.walletService = walletService;
    }

    @Scheduled(fixedDelay = 5000)
    public void runPendingRefunds() {
        int count = walletService.processPendingRefunds();
        if (count > 0) {
            log.info("EscrowRefundScheduler automatically refunded {} escrow lock(s)", count);
        }
    }
}
