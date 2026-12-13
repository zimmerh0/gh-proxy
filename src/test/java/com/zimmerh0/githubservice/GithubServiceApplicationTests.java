package com.zimmerh0.githubservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:github-startup-tests;DB_CLOSE_ON_EXIT=FALSE")
class GithubServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
