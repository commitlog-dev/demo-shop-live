package com.demo.order;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OrderMapper {

    OrderResponse selectOrder(Long id);

    void insertOrder(Order order);

    void insertOrderItems(@Param("orderId") Long orderId, @Param("items") List<OrderItem> items);

    List<OrderResponse> selectOrdersByMember(Long memberId);

    void updateStatus(@Param("id") Long id, @Param("status") String status);

    List<OrderResponse> selectOrders(@Param("memberId") Long memberId, @Param("sort") String sort);
}
