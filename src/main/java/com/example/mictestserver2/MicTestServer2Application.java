package com.example.mictestserver2;

import com.example.mictestserver2.config.AppProps;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProps.class)
public class MicTestServer2Application {

    public static void main(String[] args) {
        SpringApplication.run(MicTestServer2Application.class, args);
    }

}
