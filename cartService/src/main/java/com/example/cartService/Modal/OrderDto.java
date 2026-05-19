package com.example.cartService.Modal;

import java.util.List;

import lombok.Data;

@Data

public class OrderDto {

    private Status status;
    private List<OrderItemDto> orderItems;
}
