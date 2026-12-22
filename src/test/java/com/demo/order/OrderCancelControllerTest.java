package com.demo.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    @InjectMocks
    OrderCancelController controller;

    @Test
    void delegatesCancelToOrderService() {
        CancelRequest request = new CancelRequest(7L, "단순 변심");
        Map<String, Object> expected = Map.of("refundAmount", 26000);
        when(orderService.cancelOrder(1L, request)).thenReturn(expected);

        assertThat(controller.cancelOrder(1L, request)).isEqualTo(expected);
        verify(orderService).cancelOrder(1L, request);
    }
}
