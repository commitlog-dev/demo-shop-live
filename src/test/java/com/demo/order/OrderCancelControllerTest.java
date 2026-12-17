package com.demo.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.demo.common.ApiException;
import com.demo.member.MemberResponse;
import com.demo.member.MemberService;
import com.demo.product.ProductMapper;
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
class OrderCancelControllerTest {

    @Mock
    OrderService orderService;

    @Mock
    OrderMapper orderMapper;

    @Mock
    ProductMapper productMapper;

    @Mock
    ProductService productService;

    @Mock
    MemberService memberService;

    @InjectMocks
    OrderCancelController controller;

    private static OrderResponse paidOrder(int couponAmount) {
        OrderResponse order = new OrderResponse();
        order.setId(1L);
        order.setMemberId(7L);
        order.setStatus("PAID");
        order.setCouponAmount(couponAmount);
        order.setItems(List.of(new OrderItem(3L, 2, 12000)));
        return order;
    }

    private static MemberResponse owner() {
        MemberResponse member = new MemberResponse();
        member.setId(7L);
        return member;
    }

    @Test
    void rejectsAlreadyCanceledOrder() {
        OrderResponse order = paidOrder(0);
        order.setStatus("CANCELED");
        when(orderMapper.selectOrder(1L)).thenReturn(order);
        when(memberService.findMember(7L)).thenReturn(owner());

        assertThatThrownBy(() -> controller.cancelOrder(1L, new CancelRequest(7L, "단순 변심")))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void refundMatchesOrderServiceForCouponOrder() {
        OrderResponse order = paidOrder(1000);
        when(orderMapper.selectOrder(1L)).thenReturn(order);
        when(memberService.findMember(7L)).thenReturn(owner());
        when(productMapper.selectProduct(3L)).thenReturn(new ProductResponse());
        when(orderService.findOrder(1L)).thenReturn(order);

        Map<String, Object> result = controller.cancelOrder(1L, new CancelRequest(7L, "단순 변심"));

        assertThat(result.get("refundAmount")).isEqualTo(24000 + 3000 - 1000);
    }
}
