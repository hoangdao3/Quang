package com.clinic;

import com.service.sys_srv.chat.service.PresenceService;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class PresenceServiceTest {
    @Test
    void doctorRemainsOnlineUntilTheLastSessionDisconnects() {
        var presence = new PresenceService();
        presence.markDoctorOnline("doctor", "laptop");
        presence.markDoctorOnline("doctor", "phone");
        presence.markDoctorOffline("doctor", "laptop");
        assertThat(presence.isDoctorOnline("doctor")).isTrue();
        assertThat(presence.listOnlineDoctors()).containsExactly("doctor");
        presence.markDoctorOffline("doctor", "phone");
        presence.markDoctorOffline("doctor", "phone");
        assertThat(presence.listOnlineDoctors()).isEmpty();
    }
}
