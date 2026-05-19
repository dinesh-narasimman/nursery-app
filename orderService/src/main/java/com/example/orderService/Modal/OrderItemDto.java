package com.example.orderService.Modal;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

@Data
public class OrderItemDto {

    private long productId;
    private int quantity;
}

