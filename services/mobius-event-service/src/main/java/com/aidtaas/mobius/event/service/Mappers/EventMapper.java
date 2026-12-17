package com.aidtaas.mobius.event.service.Mappers;

import com.aidtaas.mobius.event.service.dto.CreateEventRequestDto;
import com.aidtaas.mobius.event.service.dto.UpdateEventRequestDto;
import com.aidtaas.mobius.event.service.models.Event;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", injectionStrategy = InjectionStrategy.FIELD,
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface EventMapper {


  /**
   * Converts create request to event entity
   */
  Event toEvent(CreateEventRequestDto createRequest);


  /**
   * Updates existing event with non-null values from update request
   * @param updateRequest the update request with potentially null fields
   * @param existingEvent the existing event to update
   */
  void updateEventFromRequest(UpdateEventRequestDto updateRequest,
      @MappingTarget Event existingEvent);


}
