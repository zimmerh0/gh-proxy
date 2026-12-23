package com.zimmerh0.githubservice.config;

import com.zimmerh0.githubservice.client.GitHubErrorDecoder;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;

public class GitHubFeignConfig {

    @Bean
    public Retryer gitHubRetryer() {
        return new Retryer.Default(200L, 1000L, 3);
    }

    @Bean
    public ErrorDecoder gitHubErrorDecoder() {
        return new GitHubErrorDecoder();
    }
}
