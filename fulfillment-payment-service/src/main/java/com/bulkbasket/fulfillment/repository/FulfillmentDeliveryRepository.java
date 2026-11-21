package com.bulkbasket.fulfillment.repository;

import com.bulkbasket.fulfillment.model.FulfillmentDelivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FulfillmentDeliveryRepository extends JpaRepository<FulfillmentDelivery, Long> {
    Optional<FulfillmentDelivery> findByWindowId(Long windowId);
}
