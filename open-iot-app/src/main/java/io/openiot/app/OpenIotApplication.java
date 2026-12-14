package io.openiot.app;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "io.openiot")
@MapperScan("io.openiot.core.mapper")
public class OpenIotApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpenIotApplication.class, args);
    }
}
