package microarch.delivery.adapters.in.http.mappers;

import microarch.delivery.core.application.queries.dto.OrderDto;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface OrderMapper {
    OrderMapper INSTANCE = Mappers.getMapper(OrderMapper.class);

    microarch.delivery.adapters.in.http.model.Order toHttp(OrderDto order);

    List<microarch.delivery.adapters.in.http.model.Order> toHttp(List<OrderDto> orders);
}
