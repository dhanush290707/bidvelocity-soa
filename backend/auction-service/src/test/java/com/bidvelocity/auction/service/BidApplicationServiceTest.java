package com.bidvelocity.auction.service;

import com.bidvelocity.auction.dto.ApplyBidInternalRequest;
import com.bidvelocity.auction.entity.Auction;
import com.bidvelocity.auction.entity.AuctionStatus;
import com.bidvelocity.auction.repository.AuctionRepository;
import com.bidvelocity.auction.repository.ProcessedBidRequestRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BidApplicationServiceTest {

    private final AuctionRepository auctions = mock(AuctionRepository.class);
    private final ProcessedBidRequestRepository processedRequests = mock(ProcessedBidRequestRepository.class);
    private final BidApplicationService service = new BidApplicationService(auctions, processedRequests);

    @Test
    void validBidInFinalMinuteExtendsClosingTime() {
        Auction auction = activeAuction(LocalDateTime.now().plusSeconds(30));
        when(auctions.findById(1L)).thenReturn(Optional.of(auction));
        when(auctions.saveAndFlush(auction)).thenReturn(auction);

        service.apply(1L, new ApplyBidInternalRequest("request-1", 22L, new BigDecimal("1500.00")));

        assertEquals(new BigDecimal("1500.00"), auction.getCurrentHighestBid());
        assertEquals(22L, auction.getWinnerId());
        assertEquals(1, auction.getFairCloseExtensions());
        verify(processedRequests).save(any());
    }

    @Test
    void validBidOutsideFinalMinuteDoesNotExtendClosingTime() {
        LocalDateTime endTime = LocalDateTime.now().plusMinutes(5);
        Auction auction = activeAuction(endTime);
        when(auctions.findById(1L)).thenReturn(Optional.of(auction));
        when(auctions.saveAndFlush(auction)).thenReturn(auction);

        service.apply(1L, new ApplyBidInternalRequest("request-2", 22L, new BigDecimal("1500.00")));

        assertEquals(endTime, auction.getEndTime());
        assertEquals(0, auction.getFairCloseExtensions());
    }

    private Auction activeAuction(LocalDateTime endTime) {
        Auction auction = new Auction("Camera", "", "", "", "", "", new BigDecimal("1000.00"),
                new BigDecimal("1200.00"), LocalDateTime.now().minusMinutes(5), endTime, 10L);
        auction.setAuctionId(1L);
        auction.setStatus(AuctionStatus.ACTIVE);
        return auction;
    }
}
