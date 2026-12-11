package com.library.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;

import java.time.Clock;

import static org.springframework.data.web.config.EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO;

@Configuration
@EnableConfigurationProperties(LibraryProperties.class)
// Return paged lists as a stable JSON shape: { "content": [...], "page": { size, number, totalElements, totalPages } }
@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)
public class AppConfig {

    /**
     * We ask Spring for a Clock instead of calling LocalDate.now() directly.
     * In tests we can pass a fixed Clock, so "today" is predictable.
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
