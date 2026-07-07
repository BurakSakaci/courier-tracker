package com.sakaci.couriertracking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class CourierTrackerApplicationTests {

	@Test
	void contextLoads() {
	}

}
