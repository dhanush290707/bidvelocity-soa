package com.bidvelocity.auction.service;

import com.bidvelocity.auction.dto.ApplyBidInternalRequest;
import com.bidvelocity.auction.dto.ApplyBidInternalResponse;
import com.bidvelocity.auction.entity.Auction;
import com.bidvelocity.auction.entity.AuctionStatus;
import com.bidvelocity.auction.entity.ProcessedBidRequest;
import com.bidvelocity.auction.repository.AuctionRepository;
import com.bidvelocity.auction.repository.ProcessedBidRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

/**
 * Runs one bid attempt in its own transaction. Keeping this in a separate
 * Spring bean ensures {@code REQUIRES_NEW} is applied on every retry rather
 * than being bypassed by a self-invocation inside AuctionService.
 */
@Service
public class BidApplicationService {

    static final int FAIR_CLOSE_WINDOW_SECONDS = 60;
    static final int FAIR_CLOSE_EXTENSION_SECONDS = 120;
    static final int MAX_FAIR_CLOSE_EXTENSIONS = 3;

    private final AuctionRepository auctionRepository;
    private final ProcessedBidRequestRepository processedBidRequestRepository;

    public BidApplicationService(AuctionRepository auctionRepository,
                                 ProcessedBidRequestRepository processedBidRequestRepository) {
        this.auctionRepository = auctionRepository;
        this.processedBidRequestRepository = processedBidRequestRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ApplyBidInternalResponse apply(Long auctionId, ApplyBidInternalRequest request) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Auction not found"));

        if (auction.getStatus() != AuctionStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Auction is not active. Status: " + auction.getStatus());
        }
        if (LocalDateTime.now().isAfter(auction.getEndTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Auction has already ended");
        }
        if (auction.getSellerId().equals(request.getBidderId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sellers cannot bid on their own auctions");
        }
        if (request.getBidAmount().compareTo(auction.getCurrentHighestBid()) <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Bid amount must be strictly greater than current highest bid: " + auction.getCurrentHighestBid());
        }

        auction.setCurrentHighestBid(request.getBidAmount());
        auction.setWinnerId(request.getBidderId());
        applyFairClose(auction);
        // Flush before recording the idempotency key so optimistic-lock failures
        // occur inside this transaction and can be retried by the caller.
        auctionRepository.saveAndFlush(auction);
        processedBidRequestRepository.save(new ProcessedBidRequest(
                request.getBidRequestId(), auctionId, request.getBidAmount()));

        return ApplyBidInternalResponse.success(auctionId, request.getBidAmount(), request.getBidderId(), false);
    }

    private void applyFairClose(Auction auction) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime extensionWindowStart = auction.getEndTime().minusSeconds(FAIR_CLOSE_WINDOW_SECONDS);
        if (!now.isBefore(extensionWindowStart)
                && auction.getFairCloseExtensions() < MAX_FAIR_CLOSE_EXTENSIONS) {
            auction.setEndTime(auction.getEndTime().plusSeconds(FAIR_CLOSE_EXTENSION_SECONDS));
            auction.setFairCloseExtensions(auction.getFairCloseExtensions() + 1);
        }
    }
}
