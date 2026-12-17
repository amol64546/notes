package com.aidtaas.mobius.event.service.repository;

import com.aidtaas.mobius.event.service.models.Event;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
public interface EventRepository extends ReactiveMongoRepository<Event, String>, CustomEventRepository {

  Mono<Event> findByName(String name);

}
