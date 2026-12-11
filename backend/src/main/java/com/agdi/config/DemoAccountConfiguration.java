package com.agdi.config;

import com.agdi.service.AuthService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
class DemoAccountConfiguration {
    @Bean
    ApplicationRunner enableDemoAccounts(AuthService auth, Environment environment) {
        return args -> {
            auth.enableSeedAccount("sofia.mora@vidafitness.example", environment.getProperty("agdi.demo.admin-password", ""));
            auth.enableSeedAccount("diego.solano@vidafitness.example", environment.getProperty("agdi.demo.trainer-password", ""));
            auth.enableSeedAccount("andrea.chaves@vidafitness.example", environment.getProperty("agdi.demo.nutritionist-password", ""));
            auth.enableSeedAccount("mariana.jimenez@example.com", environment.getProperty("agdi.demo.client-password", ""));
        };
    }
}
