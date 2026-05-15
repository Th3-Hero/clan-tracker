package com.th3hero.clantracker.app.services;

import com.kseth.development.quartz.job.BasicJobExecutionPlan;
import com.kseth.development.quartz.job.JobExecutionPlan;
import com.kseth.development.quartz.scheduling.QuartzScheduler;
import com.th3hero.clantracker.app.jobs.MemberActivityFetchJob;
import com.th3hero.clantracker.app.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;
import org.springframework.scheduling.SchedulingException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.th3hero.clantracker.app.jobs.MemberActivityFetchJob.MEMBER_ACTIVITY_FETCH_GROUP;

@Slf4j
@Component
@RequiredArgsConstructor
public class SchedulingService {
    private final QuartzScheduler quartzScheduler;
    private final ConfigService configService;

    /**
     * Schedules a job to fetch member activity for a clan.
     * @param clanId The id of the clan to schedule the job for
     */
    public void scheduleMemberActivityFetchJob(Long clanId) {
        int interval = configService.getConfigJpa().getMemberActivityUpdateInterval();

        TriggerKey key = TriggerKey.triggerKey(clanId.toString(), MEMBER_ACTIVITY_FETCH_GROUP);
        Trigger trigger = TriggerBuilder.newTrigger()
            .withIdentity(key)
            .forJob(MemberActivityFetchJob.JOB_KEY)
            .usingJobData(MemberActivityFetchJob.CLAN_ID, clanId)
            .startAt(DateUtils.toDate(nextExecutionTime(interval)))
            .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                .withIntervalInHours(interval)
                .withMisfireHandlingInstructionIgnoreMisfires()
                .repeatForever())
            .build();

        JobExecutionPlan plan = new BasicJobExecutionPlan(trigger, MemberActivityFetchJob.class);

        quartzScheduler.scheduleJobExecution(plan, true);
        log.info("Scheduled new trigger for member activity fetch of clan: {}", clanId);
    }

    /**
     * Updates the interval of the job that fetches member activity for a clan based on the config. This is used when the interval is changed in the config.
     * @param clanId The id of the clan to update the job for.
     */
    public void updateMemberActivityFetchJobInterval(Long clanId) {
        Trigger olderTrigger = quartzScheduler.getTrigger(clanId.toString(), MEMBER_ACTIVITY_FETCH_GROUP)
            .orElseThrow(() -> new SchedulingException("Could not find trigger for clanId: " + clanId));

        int interval = configService.getConfigJpa().getMemberActivityUpdateInterval();

        Trigger newTrigger = TriggerBuilder.newTrigger()
            .withIdentity(olderTrigger.getKey())
            .forJob(MemberActivityFetchJob.JOB_KEY)
            .usingJobData(MemberActivityFetchJob.CLAN_ID, clanId)
            .startAt(DateUtils.toDate(nextExecutionTime(interval)))
            .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                .withIntervalInHours(interval)
                .withMisfireHandlingInstructionIgnoreMisfires()
                .repeatForever())
            .build();

        JobExecutionPlan plan = new BasicJobExecutionPlan(newTrigger, MemberActivityFetchJob.class);
        quartzScheduler.scheduleJobExecution(plan, false);

        log.info("Changed interval for member activity fetch of clan: {}", clanId);
    }

    /**
     * Removes the job that fetches member activity for a clan. The clan will no longer be tracked.
     * @param clanId The id of the clan to remove the job for.
     */
    public void removeMemberActivityFetchJob(Long clanId) {
        quartzScheduler.removeTriggers(List.of(clanId.toString()), MEMBER_ACTIVITY_FETCH_GROUP);

        log.info("Removed trigger for member activity fetch of clan: {}", clanId);
    }

    private LocalDateTime nextExecutionTime(int interval) {
        var date = LocalDate.now().atStartOfDay();
        while (date.isBefore(LocalDateTime.now())) {
            date = date.plusHours(interval);
        }
        return date;
    }

}
