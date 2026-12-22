package com.demo.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.demo.common.ApiException;
import com.demo.member.MemberResponse;
import com.demo.member.MemberService;
import com.demo.product.ProductResponse;
import com.demo.product.ProductService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    OrderMapper orderMapper;

    @Mock
    ProductService productService;

    @Mock
    MemberService memberService;

    @InjectMocks
    OrderService orderService;

    @Test
    void refundKeepsCouponDiscount() {
        OrderResponse order = new OrderResponse();
        order.setItems(List.of(new OrderItem(1L, 2, 12000)));
        order.setCouponAmount(1000);

        assertThat(orderService.calculateRefund(order)).isEqualTo(24000 + 3000 - 1000);
    }

    @Test
    void refundSkipsShippingFeeOverFreeShippingLine() {
        OrderResponse order = new OrderResponse();
        order.setItems(List.of(new OrderItem(1L, 3, 12000)));

        assertThat(orderService.calculateRefund(order)).isEqualTo(36000);
    }

    @Test
    void createOrderRejectsUnknownProduct() {
        when(productService.findProductsByIds(List.of(9L))).thenReturn(Map.of());
        OrderRequest request = new OrderRequest(1L, null, 0, List.of(new OrderItem(9L, 1, 0)));

        assertThatThrownBy(() -> orderService.createOrder(request)).isInstanceOf(ApiException.class);
    }

    private static OrderResponse paidOrder(int couponAmount) {
        OrderResponse order = new OrderResponse();
        order.setId(1L);
        order.setMemberId(7L);
        order.setStatus("PAID");
        order.setCouponAmount(couponAmount);
        order.setItems(List.of(new OrderItem(3L, 2, 12000), new OrderItem(4L, 1, 5000)));
        return order;
    }

    private static MemberResponse owner() {
        MemberResponse member = new MemberResponse();
        member.setId(7L);
        return member;
    }

    @Test
    void cancelRefundMatchesCalculateRefundForCouponOrder() {
        OrderResponse order = paidOrder(1000);
        when(orderMapper.selectOrder(1L)).thenReturn(order);
        when(memberService.findMember(7L)).thenReturn(owner());
        when(productService.findProductsByIds(List.of(3L, 4L)))
                .thenReturn(Map.of(3L, new ProductResponse(), 4L, new ProductResponse()));

        Map<String, Object> result = orderService.cancelOrder(1L, new CancelRequest(7L, "단순 변심"));

        assertThat(result.get("refundAmount")).isEqualTo(orderService.calculateRefund(order));
    }

    @Test
    void cancelLooksUpProductsOnceForAllItems() {
        OrderResponse order = paidOrder(0);
        when(orderMapper.selectOrder(1L)).thenReturn(order);
        when(memberService.findMember(7L)).thenReturn(owner());
        when(productService.findProductsByIds(List.of(3L, 4L)))
                .thenReturn(Map.of(3L, new ProductResponse(), 4L, new ProductResponse()));

        orderService.cancelOrder(1L, new CancelRequest(7L, "단순 변심"));

        verify(productService, times(1)).findProductsByIds(anyList());
        verify(productService, times(1)).changeStocks(anyList());
    }

    @Test
    void cancelRejectsAlreadyCanceledOrder() {
        OrderResponse order = paidOrder(0);
        order.setStatus("CANCELED");
        when(orderMapper.selectOrder(1L)).thenReturn(order);
        when(memberService.findMember(7L)).thenReturn(owner());

        assertThatThrownBy(() -> orderService.cancelOrder(1L, new CancelRequest(7L, "단순 변심")))
                .isInstanceOf(ApiException.class);
    }
}
