package microarch.delivery.adapters.in.jobs;

import libs.errs.UnitResult;
import microarch.delivery.core.application.commands.AssignOrdersCommand;
import microarch.delivery.core.application.commands.AssignOrdersCommandHandler;
import org.junit.jupiter.api.Test;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.SimpleTrigger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AssignOrdersJobTest {
    private final AssignOrdersCommandHandler handler = mock(AssignOrdersCommandHandler.class);
    private final AssignOrdersJob job = new AssignOrdersJob(handler);

    @Test
    void shouldRunAssignOrdersUseCase() {
        when(handler.handle(any())).thenReturn(UnitResult.success());

        job.execute(null);

        verify(handler).handle(any(AssignOrdersCommand.class));
    }

    @Test
    void shouldConfigureJobToRunEverySecond() {
        var config = new QuartzConfig();
        var jobDetail = config.assignOrdersJobDetail();
        var trigger = (SimpleTrigger) config.assignOrdersTrigger(jobDetail);

        assertThat(jobDetail.getJobClass()).isEqualTo(AssignOrdersJob.class);
        assertThat(trigger.getJobKey()).isEqualTo(jobDetail.getKey());
        assertThat(trigger.getRepeatInterval()).isEqualTo(1000);
        assertThat(trigger.getRepeatCount()).isEqualTo(SimpleTrigger.REPEAT_INDEFINITELY);
        assertThat(AssignOrdersJob.class).hasAnnotation(DisallowConcurrentExecution.class);
    }
}
