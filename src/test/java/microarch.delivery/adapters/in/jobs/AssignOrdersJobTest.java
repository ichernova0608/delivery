package microarch.delivery.adapters.in.jobs;

import libs.errs.UnitResult;
import microarch.delivery.core.application.commands.AssignOrdersCommand;
import microarch.delivery.core.application.commands.AssignOrdersCommandHandler;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;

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

        job.run();

        verify(handler).handle(any(AssignOrdersCommand.class));
    }

    @Test
    void shouldRunEverySecond() throws NoSuchMethodException {
        var scheduled = AssignOrdersJob.class.getMethod("run").getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.fixedDelay()).isEqualTo(1000);
    }
}
