package com.bulkbasket.order.repository;

import com.bulkbasket.order.model.OrderingWindow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderingWindowRepository extends JpaRepository<OrderingWindow, Long> {
    List<OrderingWindow> findAllByOrderByCreatedAtDesc();
}
