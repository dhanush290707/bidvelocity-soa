# BidVelocity — Rubric Evidence Guide

This guide maps the implemented application to the review criteria. Cloud deployment is deliberately excluded until the local end-to-end workflow is approved.

## Architecture, service discovery, and gateway

The platform has six independently runnable Spring Boot modules:

- `eureka-server` — service registration and discovery
- `api-gateway` — single browser entry point, JWT validation, request-header sanitisation, and load-balanced routing
- `auth-service` — registration, BCrypt password hashing, JWT issuance and validation
- `auction-service` — listings, lifecycle state machine, atomic highest-bid updates, FairClose, and second-chance handling
- `bidding-service` — idempotent bid intake and bid history
- `payment-service` — payment order, QR checkout, signed webhook, reconciliation, and auction-clearance notification

Every service is registered with Eureka. Calls between services use logical names such as `http://AUCTION-SERVICE/...`; Spring Cloud LoadBalancer resolves an available instance rather than a hard-coded host.

## REST API quality and validation

The gateway exposes `/api/auth/**`, `/api/auctions/**`, `/api/bids/**`, and `/api/payments/**`.

- Resource-specific GET, POST, and PUT endpoints return appropriate `200`, `201`, `400`, `401`, `403`, `404`, and `409` outcomes.
- Bean Validation protects registration, auction creation, bid submission, payment creation, and webhooks.
- Bid amounts must exceed the current high bid. Bid request IDs provide safe retry/idempotency behaviour.
- Seller ownership is required to create, close, or second-chance an auction. Winners alone can access checkout data.

## Security evidence

- Passwords are hashed with BCrypt; they are never returned in API responses.
- Auth Service issues signed JWTs containing user ID and role.
- API Gateway validates JWT signatures and expiry, strips client-supplied identity headers, and injects trusted identity headers downstream.
- Protected endpoints reject missing/invalid authentication. Role and ownership checks prevent cross-user actions.
- Payment webhooks use an HMAC signature, timestamp drift limit, amount verification, and idempotency key.

## Data integrity and concurrent users

- Each domain owns its own PostgreSQL database; no cross-service table access is used.
- Auction uses JPA `@Version` optimistic locking to prevent concurrent highest-bid overwrites.
- `BidApplicationService` executes each bid attempt in a distinct `REQUIRES_NEW` transaction, so an optimistic-lock collision can be retried cleanly.
- The bid request ID is stored in both the bidding and auction domains to prevent duplicate effects from network retries.
- Payment initialization is unique per auction, winner, and payment round.

## Innovative feature: FairClose anti-sniping

FairClose makes the marketplace fairer during the most competitive period:

1. If an accepted bid arrives in the final 60 seconds, the auction end time is extended by two minutes.
2. At most three extensions can be used for a lot, avoiding an unbounded auction.
3. The extension count is persisted with the auction and returned by the Auction API.
4. The live floor and lot-detail UI show the rule and the used-extension count.

This feature is implemented inside the normal transactional bid flow, so it works for every authenticated user and remains safe under concurrent bid attempts.

## Bid-integrity protection: shill-bidding risk scoring

Each accepted bid receives an explainable integrity score. The Bidding Service
reviews the bidder's accepted bids for the same lot during the prior two
minutes and stores a `LOW`, `MEDIUM`, or `HIGH` risk level with a reason.

- A first bid is low risk.
- Three rapid bids by the same bidder are medium risk.
- Four or more rapid bids by the same bidder are high risk.

The marketplace does not automatically ban a bidder; it records the flag for
review and marks medium/high-risk bids in the live audit trail. This keeps the
auction usable while providing an auditable anti-shill safeguard.

## Automated verification

Run from `backend/`:

```bash
mvn test
```

Current tests cover:

- duplicate username rejection and successful JWT-backed registration;
- idempotent bid replay without a second Auction Service call;
- accepted bid state changes;
- FairClose extension inside the final minute;
- no FairClose extension outside that window.
- low-risk first bids and high-risk rapid repeat-bid detection.

Run the frontend production build from the repository root:

```bash
npm run build
```

## Suggested live demo order

1. Start PostgreSQL, then the backend services with `./backend/run-local.sh`, and run the Vite frontend.
2. Show the Eureka dashboard and Gateway health endpoint.
3. Register one seller and two buyers; show that buyer credentials cannot create or close a seller auction.
4. Create a listing, place bids from different buyers, and repeat one bid request ID to demonstrate idempotency.
5. Set an auction to end within one minute, place a valid bid, and show FairClose extending the time and incrementing the displayed count.
6. Close the lot as its owner, open checkout as the winner, and complete the mock signed payment flow.
7. Run `mvn test` and `npm run build` to finish with repeatable verification evidence.
