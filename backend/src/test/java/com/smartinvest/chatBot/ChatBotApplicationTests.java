package com.smartinvest.chatBot;

import com.smartinvest.chatBot.config.PostgresTestConfiguration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class ChatBotApplicationTests {

    @Test
    void contextLoads() {
    }
}