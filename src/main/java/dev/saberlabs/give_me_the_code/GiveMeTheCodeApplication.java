package dev.saberlabs.give_me_the_code;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class GiveMeTheCodeApplication {

    public static void main(String[] args) {
        SpringApplication.run(GiveMeTheCodeApplication.class, args);
    }

}
