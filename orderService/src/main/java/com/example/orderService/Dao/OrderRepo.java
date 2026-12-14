package com.example.orderService.Dao;
import com.example.orderService.Modal.Order;
import com.example.orderService.Modal.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderRepo extends JpaRepository<Order,Long> {
    List<Order> findByUserId(Long id);
    List<Order> findByStatusAndOrderDateBefore(Status status, LocalDateTime cutoff);
}
