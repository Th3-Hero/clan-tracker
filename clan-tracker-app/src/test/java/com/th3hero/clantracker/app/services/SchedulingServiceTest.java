package com.th3hero.clantracker.app.services;

import com.kseth.development.quartz.scheduling.QuartzScheduler;
import com.th3hero.clantracker.app.TestEntities;
import com.th3hero.clantracker.app.jobs.MemberActivityFetchJob;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.TriggerBuilder;
import org.quartz.TriggerKey;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchedulingServiceTest {
    @Mock
    private QuartzScheduler quartzScheduler;
    @Mock
    private ConfigService configService;

    @InjectMocks
    private SchedulingService schedulingService;

    @Test
    void scheduleMemberActivityFetchJob() {
        final var clanId = 1L;
        final var config = TestEntities.configJpa();

        when(configService.getConfigJpa())
            .thenReturn(config);

        schedulingService.scheduleMemberActivityFetchJob(clanId);

        verify(quartzScheduler).scheduleJobExecution(argThat(plan ->
                plan.getTrigger().getJobDataMap().get(MemberActivityFetchJob.CLAN_ID).equals(clanId)
            ),
            eq(true)
        );
    }


    @Test
    void updateMemberActivityFetchJobInterval() {
        final Long clanId = 1L;
        final var config = TestEntities.configJpa();
        final var triggerKey = TriggerKey.triggerKey(clanId.toString(), MemberActivityFetchJob.MEMBER_ACTIVITY_FETCH_GROUP);
        final var trigger = TriggerBuilder.newTrigger()
            .withIdentity(triggerKey)
            .forJob(MemberActivityFetchJob.JOB_KEY)
            .startNow()
            .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                .withIntervalInHours(config.getMemberActivityUpdateInterval())
                .withMisfireHandlingInstructionIgnoreMisfires()
                .repeatForever())
            .build();

        when(quartzScheduler.getTrigger(clanId.toString(), MemberActivityFetchJob.MEMBER_ACTIVITY_FETCH_GROUP))
            .thenReturn(Optional.of(trigger));
        when(configService.getConfigJpa())
            .thenReturn(config);

        schedulingService.updateMemberActivityFetchJobInterval(clanId);

        verify(quartzScheduler).scheduleJobExecution(argThat(plan ->
                plan.getTrigger().getJobDataMap().get(MemberActivityFetchJob.CLAN_ID).equals(clanId)
            ),
            eq(false)
        );
    }

    @Test
    void removeMemberActivityFetchJob() {
        final Long clanId = 1L;

        schedulingService.removeMemberActivityFetchJob(clanId);

        verify(quartzScheduler).removeTriggers(List.of(clanId.toString()), MemberActivityFetchJob.MEMBER_ACTIVITY_FETCH_GROUP);
    }
}
