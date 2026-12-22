package com.demo.order;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderCancelController {

    private final OrderService orderService;

    public OrderCancelController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/{id}/cancel")
    public Map<String, Object> cancelOrder(@PathVariable Long id, @RequestBody CancelRequest request) {
        return orderService.cancelOrder(id, request);
    }

    @GetMapping("/cancelable")
    public List<OrderResponse> getCancelableOrders(@RequestParam Long memberId,
            @RequestParam(defaultValue = "o.id DESC") String sort) {
        return orderService.findCancelableOrders(memberId, sort);
    }
}
