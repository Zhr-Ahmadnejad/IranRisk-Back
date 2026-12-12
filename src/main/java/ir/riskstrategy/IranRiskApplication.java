package ir.riskstrategy;

import ir.riskstrategy.config.IranRiskProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(IranRiskProperties.class)
public class IranRiskApplication {

    public static void main(String[] args) {
        SpringApplication.run(IranRiskApplication.class, args);
    }
}
