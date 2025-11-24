package com.api.Slotik.repository;

import com.api.Slotik.model.Phantom.Payment;
import org.springframework.data.repository.CrudRepository;


public interface PaymentRepository extends CrudRepository<Payment, String> {
}
