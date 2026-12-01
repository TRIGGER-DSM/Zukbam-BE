package com.example.zukbambe.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

// 2026-11-25(수) 10:00 한국 시간. 이번 주는 11-23(월)부터 11-29(일)까지다
@TestConfiguration
public class FixedClockConfig {

    public static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 25, 10, 0);

    @Bean
    @Primary
    Clock fixedClock() {
        return Clock.fixed(NOW.atZone(SEOUL).toInstant(), SEOUL);
    }
}
