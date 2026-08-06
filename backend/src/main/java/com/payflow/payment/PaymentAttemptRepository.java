package com.payflow.payment;

import com.payflow.payment.domain.PaymentAttempt;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, UUID> {

    List<PaymentAttempt> findByPaymentIdOrderByAttemptNo(UUID paymentId);

    int countByPaymentId(UUID paymentId);
}
