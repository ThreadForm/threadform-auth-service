package com.threadform.auth;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;

@Configuration
public class AuthPersistenceConfiguration {

	@Bean
	ApplicationRunner ensureUniqueEmailIndex(MongoTemplate mongoTemplate) {
		return args -> mongoTemplate.indexOps(UserDocument.class)
				.createIndex(new Index().on("email", Sort.Direction.ASC).unique());
	}
}
