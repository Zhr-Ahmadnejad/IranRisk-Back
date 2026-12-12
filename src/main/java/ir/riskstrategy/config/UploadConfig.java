package ir.riskstrategy.config;

import ir.riskstrategy.file.LocalFileStorage;
import jakarta.servlet.MultipartConfigElement;
import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.unit.DataSize;

@Configuration
public class UploadConfig {

    @Bean
    public MultipartConfigElement multipartConfigElement(IranRiskProperties properties, LocalFileStorage storage) {
        MultipartConfigFactory factory = new MultipartConfigFactory();
        long limit = properties.getStorage().getApkMaxBytes() + (1024L * 1024L);
        factory.setMaxFileSize(DataSize.ofBytes(limit));
        factory.setMaxRequestSize(DataSize.ofBytes(limit));
        factory.setFileSizeThreshold(DataSize.ofMegabytes(2));
        factory.setLocation(storage.temporaryDirectory().toString());
        return factory.createMultipartConfig();
    }
}
