package microarch.delivery.adapters.in.http.mappers;

import microarch.delivery.core.application.queries.dto.CourierDto;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface CourierMapper {
    CourierMapper INSTANCE = Mappers.getMapper(CourierMapper.class);

    microarch.delivery.adapters.in.http.model.Courier toHttp(CourierDto courier);

    List<microarch.delivery.adapters.in.http.model.Courier> toHttp(List<CourierDto> couriers);
}
