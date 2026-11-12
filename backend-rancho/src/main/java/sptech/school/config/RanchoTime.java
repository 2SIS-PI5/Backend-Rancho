package sptech.school.config;

import java.time.Clock;
import java.time.ZoneId;

public final class RanchoTime {
    public static final ZoneId ZONE_ID = ZoneId.of("America/Sao_Paulo");
    public static final Clock CLOCK = Clock.system(ZONE_ID);

    private RanchoTime() {
    }
}
