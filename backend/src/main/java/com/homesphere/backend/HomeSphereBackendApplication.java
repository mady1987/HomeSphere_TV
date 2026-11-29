package com.homesphere.backend;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class HomeSphereBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(HomeSphereBackendApplication.class, args);
    }

    @Bean
    ApplicationRunner printEnrollmentCode(BootstrapEnrollment enrollment, DeviceRegistry devices) {
        return args -> {
            if (!devices.hasEnrolledDevice()) {
                System.out.println("HomeSphere one-time TV enrollment code (valid 15 minutes): " + enrollment.currentCode());
                System.out.println("Enter this code only on the HomeSphere TV configuration screen.");
            }
        };
    }
}
