package microarch.delivery.core.application.commands;

import libs.errs.Error;
import libs.errs.GeneralErrors;
import libs.errs.Guard;
import libs.errs.Result;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import microarch.delivery.core.domain.model.kernel.Location;

import java.util.UUID;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class MoveCourierCommand {
    private final UUID courierId;
    private final Location location;

    public static Result<MoveCourierCommand, Error> create(UUID courierId, Location location) {
        var error = Guard.againstNullOrEmpty(courierId, "courierId");
        if (error != null)
            return Result.failure(error);
        if (location == null)
            return Result.failure(GeneralErrors.valueIsRequired("location"));

        return Result.success(new MoveCourierCommand(courierId, location));
    }
}
