package com.bidvelocity.wallet.dto;

import com.bidvelocity.wallet.entity.EscrowLock;
import com.bidvelocity.wallet.entity.SettlementRecord;
import com.bidvelocity.wallet.entity.WalletAccount;
import com.bidvelocity.wallet.entity.WalletTransaction;

import java.math.BigDecimal;
import java.util.List;

public record WalletSummaryResponse(
        Long userId,
        BigDecimal availableBalance,
        BigDecimal lockedBalance,
        List<EscrowLock> escrowLocks,
        List<WalletTransaction> transactions,
        List<SettlementRecord> settlements
) {
    public static WalletSummaryResponse of(WalletAccount account,
                                           List<EscrowLock> escrowLocks,
                                           List<WalletTransaction> transactions,
                                           List<SettlementRecord> settlements) {
        return new WalletSummaryResponse(
                account.getUserId(),
                account.getAvailableBalance(),
                account.getLockedBalance(),
                escrowLocks,
                transactions,
                settlements
        );
    }
}
