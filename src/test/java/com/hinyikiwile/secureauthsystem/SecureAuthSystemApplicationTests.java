package com.hinyikiwile.secureauthsystem;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "jwt.secret=ThisIsAValidTestSecretKeyForHS256Only123456",
        "jwt.expiration=3600000"
})
class SecureAuthSystemApplicationTests {

    @Test
    void contextLoads() {
    }

}