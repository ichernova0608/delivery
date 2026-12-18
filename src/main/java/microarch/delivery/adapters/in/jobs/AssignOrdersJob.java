package microarch.delivery.adapters.in.jobs;

import lombok.RequiredArgsConstructor;
import microarch.delivery.core.application.commands.AssignOrdersCommand;
import microarch.delivery.core.application.commands.AssignOrdersCommandHandler;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@DisallowConcurrentExecution
public class AssignOrdersJob implements Job {
    private final AssignOrdersCommandHandler assignOrdersCommandHandler;

    @Override
    public void execute(JobExecutionContext context) {
        assignOrdersCommandHandler.handle(new AssignOrdersCommand());
    }
}
