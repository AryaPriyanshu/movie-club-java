package com.movieclub.api.club.watchnight;

import com.movieclub.api.club.ClubRepository;
import com.movieclub.api.notification.NotificationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Component
public class WatchNightReminderJob {
    private final ClubWatchNightRepository watchNights;
    private final ClubMovieNominationRepository nominations;
    private final ClubRepository clubs;
    private final NotificationService notifications;
    public WatchNightReminderJob(ClubWatchNightRepository watchNights,ClubMovieNominationRepository nominations,ClubRepository clubs,NotificationService notifications){this.watchNights=watchNights;this.nominations=nominations;this.clubs=clubs;this.notifications=notifications;}

    @Scheduled(fixedDelay = 60000, initialDelay = 15000)
    @Transactional
    public void sendUpcomingReminders(){
        Instant now=Instant.now(), soon=now.plusSeconds(30*60);
        for(ClubWatchNight event:watchNights.findByStatusAndScheduledForBetweenAndReminderSentAtIsNull("SCHEDULED",now,soon)){
            clubs.findById(event.getClubId()).ifPresent(club->{
                String movie=nominations.findById(event.getNominationId()).map(ClubMovieNomination::getTitle).orElse("Watch Night");
                notifications.notifyClub(event.getClubId(),null,"WATCH_NIGHT_REMINDER","Watch Night starts soon",movie+" starts within 30 minutes in "+club.getName()+".","/clubs/"+club.getSlug()+"/watch-room");
                event.markReminderSent(); watchNights.save(event);
            });
        }
    }
}
