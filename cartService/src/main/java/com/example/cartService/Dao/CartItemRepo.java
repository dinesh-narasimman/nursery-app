package com.example.cartService.Dao;

import com.example.cartService.Modal.CartItems;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CartItemRepo extends JpaRepository<CartItems,Long> {
}
