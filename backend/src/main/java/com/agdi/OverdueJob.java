package com.agdi;

import java.time.Clock;
import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class OverdueJob {
    private static final Logger LOGGER = LoggerFactory.getLogger(OverdueJob.class);

    private final ClientProfileRepository clients;
    private final BillingService billing;
    private final Clock clock;

    OverdueJob(ClientProfileRepository clients, BillingService billing, Clock clock) {
        this.clients = clients;
        this.billing = billing;
        this.clock = clock;
    }

    @Scheduled(cron = "${agdi.billing.cron:0 0 * * * *}", zone = "${agdi.business-zone}")
    void refreshMemberships() {
        LocalDate today = LocalDate.now(clock);
        for (Long clientId : clients.findIdsByMembershipStatusNot(MembershipStatus.INACTIVE)) {
            try {
                billing.refresh(clientId, today);
            } catch (RuntimeException exception) {
                LOGGER.error("Could not refresh membership for client {}", clientId, exception);
            }
        }
    }
}
