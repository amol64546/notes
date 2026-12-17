package com.aidtaas.mobius.event.service.exceptions;

import lombok.Builder;

@Builder
public record RootCause(Object message) {

}
