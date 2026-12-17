package com.aidtaas.mobius.event.service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.config.EnableReactiveMongoAuditing;
import org.springframework.data.mongodb.repository.config.EnableReactiveMongoRepositories;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableReactiveMongoAuditing
@EnableKafka
@EnableReactiveMongoRepositories(basePackages = "com.aidtaas.mobius.event.service.repository")
public class StreamingApplication {

  public static void main(String[] args) {
    SpringApplication.run(StreamingApplication.class, args);
  }
}