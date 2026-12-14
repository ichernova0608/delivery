package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.Result;
import microarch.delivery.core.domain.model.courier.Courier;
import microarch.delivery.core.domain.model.kernel.Location;
import microarch.delivery.core.ports.CourierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
public class CreateCourierCommandHandlerImpl implements CreateCourierCommandHandler {
    private static final Location INITIAL_LOCATION = Location.mustCreate(1, 1);

    private final CourierRepository courierRepository;

    public CreateCourierCommandHandlerImpl(CourierRepository courierRepository) {
        this.courierRepository = courierRepository;
    }

    @Override
    @Transactional
    public Result<UUID, Error> handle(CreateCourierCommand command) {
        Objects.requireNonNull(command, "command");

        var courierResult = Courier.create(command.getName(), INITIAL_LOCATION);
        if (courierResult.isFailure())
            return Result.failure(courierResult.getError());

        var courier = courierResult.getValue();
        courierRepository.add(courier);
        return Result.success(courier.getId());
    }
}
