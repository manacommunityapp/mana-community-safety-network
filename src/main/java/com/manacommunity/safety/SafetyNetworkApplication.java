package com.manacommunity.safety;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import com.manacommunity.common.util.SecurityErrorWriter;

@SpringBootApplication(scanBasePackages = {
    "com.manacommunity.safety",
    "com.manacommunity.common.security"
})
@EntityScan(basePackages = {
    "com.manacommunity.safety.domain.entities",
    "com.manacommunity.common.model",
    "com.manacommunity.common.user.model"
})
@EnableJpaRepositories(basePackages = {
    "com.manacommunity.safety.repository",
    "com.manacommunity.common.repository",
    "com.manacommunity.common.user.repository"
})
@EnableAsync
@EnableScheduling
public class SafetyNetworkApplication {

    @Bean
    public SecurityErrorWriter securityErrorWriter() {
        return new SecurityErrorWriter();
    }

    public static void main(String[] args) {
        SpringApplication.run(SafetyNetworkApplication.class, args);
    }
}
