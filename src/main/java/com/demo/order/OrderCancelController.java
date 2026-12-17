package com.demo.order;

import com.demo.common.ApiException;
import com.demo.member.MemberResponse;
import com.demo.member.MemberService;
import com.demo.product.ProductMapper;
import com.demo.product.ProductResponse;
import com.demo.product.ProductService;
import com.demo.product.StockChange;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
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

    private static final int FREE_SHIPPING_MIN = 30000;
    private static final int SHIPPING_FEE = 3000;

    private final OrderService orderService;
    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final ProductService productService;
    private final MemberService memberService;

    public OrderCancelController(OrderService orderService, OrderMapper orderMapper, ProductMapper productMapper,
            ProductService productService, MemberService memberService) {
        this.orderService = orderService;
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.productService = productService;
        this.memberService = memberService;
    }

    @PostMapping("/{id}/cancel")
    @Transactional
    public Map<String, Object> cancelOrder(@PathVariable Long id, @RequestBody CancelRequest request) {
        OrderResponse order = orderMapper.selectOrder(id);
        if (order == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다.");
        }
        MemberResponse member = memberService.findMember(request.memberId());
        if (member == null || !member.getId().equals(order.getMemberId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "본인 주문만 취소할 수 있습니다.");
        }
        if (!OrderStatus.PAID.name().equals(order.getStatus())) {
            if (OrderStatus.CANCELED.name().equals(order.getStatus())) {
                throw new ApiException(HttpStatus.CONFLICT, "이미 취소된 주문입니다.");
            }
            throw new ApiException(HttpStatus.BAD_REQUEST, "결제 완료 주문만 취소할 수 있습니다.");
        }
        if (request.reason() == null || request.reason().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "취소 사유를 입력해 주세요.");
        }

        // 환불 금액 계산
        int itemTotal = 0;
        int itemCount = 0;
        for (OrderItem item : order.getItems()) {
            itemTotal += item.getPrice() * item.getQuantity();
            itemCount += item.getQuantity();
        }
        int shippingFee = itemTotal >= FREE_SHIPPING_MIN ? 0 : SHIPPING_FEE;
        int refund = itemCount == 0 ? 0 : itemTotal + shippingFee;

        // 재고 복구
        List<StockChange> restocks = new ArrayList<>();
        for (OrderItem item : order.getItems()) {
            ProductResponse product = productMapper.selectProduct(item.getProductId());
            if (product != null) {
                if (item.getQuantity() > 0) {
                    restocks.add(new StockChange(product.getId(), item.getQuantity()));
                }
            }
        }
        productService.changeStocks(restocks);
        orderMapper.updateStatus(id, OrderStatus.CANCELED.name());

        return Map.of("order", orderService.findOrder(id), "refundAmount", refund);
    }

    @GetMapping("/cancelable")
    public List<OrderResponse> getCancelableOrders(@RequestParam Long memberId,
            @RequestParam(defaultValue = "o.id DESC") String sort) {
        return orderMapper.selectOrders(memberId, sort);
    }
}
