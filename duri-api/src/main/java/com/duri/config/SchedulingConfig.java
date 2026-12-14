package com.duri.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 스케줄러 설정. 서버를 여러 대로 늘리면 ShedLock 으로 한 대에서만 돌게 한다
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
