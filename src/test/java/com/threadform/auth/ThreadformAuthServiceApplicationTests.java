package com.threadform.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "JWT_SECRET=MDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDAwMDA=")
@AutoConfigureMockMvc
class ThreadformAuthServiceApplicationTests {

	@Autowired
	private MockMvc mvc;

	@Test
	void contextLoads() {
	}

	@Test
	void registrationRejectsRequestsWithoutTermsAcceptance() throws Exception {
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "email": "terms-check@example.com",
						  "password": "correct horse battery",
						  "firstName": "Test",
						  "lastName": "User",
						  "phone": "+919876543210",
						  "address": {
						    "addressLine1": "10 Main Street",
						    "city": "Bengaluru",
						    "state": "Karnataka",
						    "postalCode": "560001",
						    "country": "India"
						  },
						  "termsAccepted": false
						}
						"""))
				.andExpect(status().isBadRequest());
	}

}
