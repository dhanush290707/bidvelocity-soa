package com.bidvelocity.payment.service;

import com.bidvelocity.payment.dto.WebhookPayload;
import com.bidvelocity.payment.entity.Payment;
import com.bidvelocity.payment.entity.PaymentStatus;
import com.bidvelocity.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    @Test
    void rejectsNewWebhookForCompletedPayment() {
        PaymentRepository payments = mock(PaymentRepository.class);
        MockGatewayService gateway = mock(MockGatewayService.class);
        PaymentService service = new PaymentService(payments, gateway, mock(RestTemplate.class));
        Payment payment = new Payment(17L, 3L, 1, new BigDecimal("6000.00"), "checkout-token", LocalDateTime.now().plusMinutes(10));
        payment.setPaymentId(5L);
        payment.setStatus(PaymentStatus.COMPLETED);
        when(gateway.verifySignature(anyString(), eq("signature"))).thenReturn(true);
        when(payments.findById(5L)).thenReturn(Optional.of(payment));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.processWebhook(
                new WebhookPayload(5L, new BigDecimal("6000.00"), "new-key", "SUCCESS", "UTR-2", System.currentTimeMillis()),
                "signature"));

        assertEquals(409, error.getStatusCode().value());
        verify(payments, never()).save(any());
    }
}
