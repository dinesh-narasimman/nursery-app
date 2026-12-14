package com.example.orderService.Service;

import com.example.orderService.Dao.OrderRepo;
import com.example.orderService.Exception.OrderNotFoundException;
import com.example.orderService.Exception.OrderStateException;
import com.example.orderService.Exception.ProductNotFoundException;
import com.example.orderService.Feign.CartInterface;
import com.example.orderService.Feign.ProductClient;
import com.example.orderService.Modal.*;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class OrderService {

    @Autowired
    OrderRepo orderRepo;

    @Autowired
    ProductClient productClient;

    @Autowired
    CartInterface cartInterface;

    public Response createOrder(Long userId, OrderDto orderDto) {
        List<OrderItemDto> orderItems= orderDto.getOrderItems();
        List<Long> productIds= new ArrayList<Long>();

        for(OrderItemDto order:orderItems)
        {
            productIds.add(order.getProductId());

        }
        List<ProductDto> products= productClient.getProduct(productIds).getBody();

        double totalPrice=0.00;

        Map<Long,ProductDto> productMap = new HashMap<>();

        for(ProductDto product : products)
        {
            productMap.put(product.getProductId(),product);
        }

        Order order= new Order();


        order.setUserId(userId);
        order.setOrderDate(LocalDateTime.now());
        order.setStatus(Status.PAYMENT_PENDING);

        List<OrderItem> finalOrderItems = new ArrayList<>();
        for(OrderItemDto item:orderItems)
        {
            ProductDto product=productMap.get(item.getProductId());
            // Product was not returned by ProductService
            if (product == null) {
                throw new ProductNotFoundException(
                        "Product not found with id: "
                                + item.getProductId()
                );
            }
            if(product.getStock()<item.getQuantity())
            {
                throw new RuntimeException("Product Stock Not Available");
            }

            OrderItem orderItem = new OrderItem();

            orderItem.setProductId(product.getProductId());
            orderItem.setProductName(product.getName());
            orderItem.setPrice(product.getPrice());
            orderItem.setQuantity(item.getQuantity());

            orderItem.setOrder(order);

            finalOrderItems.add(orderItem);
            totalPrice+=product.getPrice() * item.getQuantity();

        }



        order.setTotalPrice(totalPrice);
        order.setOrderItems(finalOrderItems);
        orderRepo.save(order);

        Response response= new Response();
        response.setOrderId(order.getOrderId());
        response.setTotalPrice(order.getTotalPrice());
        response.setStatus(order.getStatus());
        return response;
    }


    public OrderDto getOrder(Long id) {
        Order order = orderRepo.findById(id)
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Order not found with id: " + id
                        ));
        OrderDto orderDto=new OrderDto();
        orderDto.setOrderItems(
                mapToDto(order.getOrderItems())
        );
        orderDto.setStatus(order.getStatus());
        return orderDto;
    }

    public List<OrderDto> getOrders() {
        List<OrderDto> orderDtos=new ArrayList<>();

        List<Order> orders= orderRepo.findAll();
        for(Order order:orders)
        {
            OrderDto orderDto= new OrderDto();
            orderDto.setOrderItems(
                    mapToDto(order.getOrderItems())
            );
            orderDto.setStatus(order.getStatus());
            orderDtos.add(orderDto);
        }
        return orderDtos;
    }

    public List<OrderDto> getOrderByUserId(Long id) {
        List<OrderDto> orderDtos=new ArrayList<>();

        List<Order> orders= orderRepo.findByUserId(id);
        for(Order order:orders)
        {
            OrderDto orderDto= new OrderDto();
            orderDto.setStatus(order.getStatus());
            orderDto.setOrderItems(
                    mapToDto(order.getOrderItems())
            );
            orderDtos.add(orderDto);
        }
        return orderDtos;
    }

    @Transactional
    public OrderDto updateStatus(Long orderId) {   // confirm
        Order order = findOrder(orderId);

        switch (order.getStatus()) {
            case PAYMENT_PENDING -> {
                order.setStatus(Status.CONFIRMED);
                orderRepo.save(order);
                log.info("Order confirmed: orderId={}", orderId);
            }
            case CONFIRMED, SHIPPED, DELIVERED ->
                    log.info("Confirm ignored, order already {}: orderId={}", order.getStatus(), orderId);
            case CANCELLED ->
                    throw new OrderStateException("Order " + orderId + " is CANCELLED and cannot be confirmed");
        }
        return toDto(order);
    }

    @Transactional
    public OrderDto cancelOrder(Long orderId) {
        Order order = findOrder(orderId);

        switch (order.getStatus()) {
            case PAYMENT_PENDING, CONFIRMED -> {
                order.setStatus(Status.CANCELLED);
                orderRepo.save(order);
                log.info("Order cancelled: orderId={}", orderId);
            }
            case CANCELLED ->
                    log.info("Cancel ignored, order already cancelled: orderId={}", orderId);
            case SHIPPED, DELIVERED ->
                    throw new OrderStateException("Order " + orderId + " is " + order.getStatus() + " and cannot be cancelled");
        }
        return toDto(order);
    }

    private Order findOrder(Long orderId) {
        return orderRepo.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with id: " + orderId));
    }

    private OrderDto toDto(Order order) {
        OrderDto dto = new OrderDto();
        dto.setStatus(order.getStatus());
        dto.setOrderItems(mapToDto(order.getOrderItems()));
        return dto;
    }
    private List<OrderItemDto> mapToDto(List<OrderItem> orderItems)
    {
        List<OrderItemDto> itemDtos = new ArrayList<>();

        for (OrderItem item : orderItems)
        {
            OrderItemDto dto = new OrderItemDto();

            dto.setProductId(item.getProductId());
            dto.setQuantity(item.getQuantity());

            itemDtos.add(dto);
        }

        return itemDtos;
    }
    public OrderSummaryDto getOrderSummary(Long orderId) {
        Order order = findOrder(orderId);
        OrderSummaryDto dto = new OrderSummaryDto();
        dto.setOrderId(order.getOrderId());
        dto.setUserId(order.getUserId());
        dto.setStatus(order.getStatus().name());
        dto.setTotalPrice(order.getTotalPrice());
        return dto;
    }
}
