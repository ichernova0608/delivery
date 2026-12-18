package microarch.delivery.adapters.in.jobs;

import lombok.RequiredArgsConstructor;
import microarch.delivery.core.application.commands.AssignOrdersCommand;
import microarch.delivery.core.application.commands.AssignOrdersCommandHandler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AssignOrdersJob {
    private final AssignOrdersCommandHandler assignOrdersCommandHandler;

    @Scheduled(fixedDelay = 1000)
    public void run() {
        assignOrdersCommandHandler.handle(new AssignOrdersCommand());
    }
}
