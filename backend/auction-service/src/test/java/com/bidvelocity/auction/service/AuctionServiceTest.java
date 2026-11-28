package com.bidvelocity.auction.service;

import com.bidvelocity.auction.entity.Auction;
import com.bidvelocity.auction.entity.AuctionStatus;
import com.bidvelocity.auction.repository.AuctionRepository;
import com.bidvelocity.auction.repository.ProcessedBidRequestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuctionServiceTest {

    private final AuctionRepository auctions = mock(AuctionRepository.class);
    private final ProcessedBidRequestRepository processedRequests = mock(ProcessedBidRequestRepository.class);
    private final BidApplicationService bidApplicationService = mock(BidApplicationService.class);
    private final RestTemplate restTemplate = mock(RestTemplate.class);
    private final AuctionService service =
            new AuctionService(auctions, processedRequests, bidApplicationService, restTemplate);

    @Test
    void ownerSellerCanCloseAuctionWhenReserveMet() {
        Auction auction = activeAuction(2L, new BigDecimal("350000.00"), 1L);
        when(auctions.findById(1L)).thenReturn(Optional.of(auction));
        when(auctions.save(any(Auction.class))).thenAnswer(inv -> inv.getArgument(0));

        Auction closed = service.closeAuction(1L, 2L);

        assertEquals(AuctionStatus.PAYMENT_PENDING, closed.getStatus());
    }

    @Test
    void nonOwnerSellerGetsForbiddenWhenClosingAuction() {
        Auction auction = activeAuction(2L, new BigDecimal("350000.00"), 1L);
        when(auctions.findById(1L)).thenReturn(Optional.of(auction));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.closeAuction(1L, 5L)
        );

        assertEquals(403, error.getStatusCode().value());
    }

    private Auction activeAuction(Long sellerId, BigDecimal highestBid, Long winnerId) {
        Auction auction = new Auction(
                "Vintage Watch", "", "Watches", "", "", "",
                new BigDecimal("250000.00"),
                new BigDecimal("320000.00"),
                LocalDateTime.now().minusHours(1),
                LocalDateTime.now().plusHours(12),
                sellerId
        );
        auction.setAuctionId(1L);
        auction.setStatus(AuctionStatus.ACTIVE);
        auction.setCurrentHighestBid(highestBid);
        auction.setWinnerId(winnerId);
        return auction;
    }
}
