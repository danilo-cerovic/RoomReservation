package com.university.room.reservation;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "spring.ai.openai.api-key=test")
@Import(MySqlTestConfiguration.class)
class RoomReservationApplicationTests {

    @Test
    void contextLoads() {
    }

}
