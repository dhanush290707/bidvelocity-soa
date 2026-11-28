package com.bidvelocity.bidding.service;

import com.bidvelocity.bidding.dto.PlaceBidRequest;
import com.bidvelocity.bidding.entity.Bid;
import com.bidvelocity.bidding.entity.BidStatus;
import com.bidvelocity.bidding.repository.BidRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BiddingServiceTest {

    @Test
    void replayedIdempotencyKeyReturnsOriginalBidWithoutCallingAuctionService() {
        BidRepository bids = mock(BidRepository.class);
        RestTemplate rest = mock(RestTemplate.class);
        BiddingService service = new BiddingService(bids, rest);
        Bid original = new Bid("retry-key", 1L, 2L, new BigDecimal("2500.00"), BidStatus.ACCEPTED);
        original.setBidId(9L);
        when(bids.findByBidRequestId("retry-key")).thenReturn(Optional.of(original));

        var response = service.placeBid(new PlaceBidRequest(1L, new BigDecimal("2500.00"), "retry-key"), 2L);

        assertTrue(response.isIdempotentReplay());
        assertEquals(9L, response.getBidId());
        verifyNoInteractions(rest);
    }
}
