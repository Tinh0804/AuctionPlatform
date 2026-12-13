package com.ecommerce.auctionplatform;

import com.ecommerce.auctionplatform.modules.auction.application.port.in.AuctionUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuctionplatformApplicationTests {
	@Autowired
	private Environment environment;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private AuctionUseCase auctionUseCase;

	@Test
	void contextLoads() {
	}

	@Test
	void backendUsesPort8080ByDefault() {
		assertThat(environment.getProperty("server.port")).isEqualTo("8080");
	}

	@Test
	void healthEndpointIsPublic() throws Exception {
		mockMvc.perform(get("/actuator/health/liveness"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}

	@Test
	void stuckEntitiesSweepExecutesWithoutQueryBindingErrors() {
		assertThatCode(() -> auctionUseCase.processAllStuckEntities()).doesNotThrowAnyException();
	}

}
