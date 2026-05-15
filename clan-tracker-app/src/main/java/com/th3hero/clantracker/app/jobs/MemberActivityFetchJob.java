package com.th3hero.clantracker.app.jobs;

import com.kseth.development.quartz.job.JobConfiguration;
import com.th3hero.clantracker.app.services.ClanTrackerService;
import com.th3hero.clantracker.app.utils.DateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.quartz.*;

import java.time.LocalDate;

@Slf4j
@RequiredArgsConstructor
@JobConfiguration(
    name = MemberActivityFetchJob.JOB_NAME,
    group = MemberActivityFetchJob.MEMBER_ACTIVITY_FETCH_GROUP,
    description = "Fetches member activity for a clan"
)
public class MemberActivityFetchJob implements Job {
    static final String JOB_NAME = "member_activity_fetch";
    public static final String CLAN_ID = "clan_id";
    public static final JobKey JOB_KEY = JobKey.jobKey(JOB_NAME);
    public static final String MEMBER_ACTIVITY_FETCH_GROUP = "member_activity_fetch_group";

    private final ClanTrackerService clanTrackerService;

    @Override
    public void execute(JobExecutionContext executionContext) {
        Long clanId = executionContext.getTrigger().getJobDataMap().getLong(CLAN_ID);
        LocalDate effectiveDate = executionContext.getScheduledFireTime().toInstant()
            .atZone(DateUtils.ZONE_ID)
            .minusHours(3L)
            .toLocalDate();
        clanTrackerService.fetchMemberDetails(clanId, effectiveDate);
    }
}