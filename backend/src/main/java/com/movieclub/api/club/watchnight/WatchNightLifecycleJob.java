package com.movieclub.api.club.watchnight;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class WatchNightLifecycleJob {
    private final ClubWatchNightService service;
    public WatchNightLifecycleJob(ClubWatchNightService service){this.service=service;}

    @Scheduled(fixedDelay = 60000, initialDelay = 20000)
    public void refreshWatchNightStates(){service.refreshAllWatchNightLifecycles();}
}
