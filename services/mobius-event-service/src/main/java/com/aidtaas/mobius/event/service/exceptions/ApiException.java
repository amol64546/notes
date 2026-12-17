package com.aidtaas.mobius.event.service.exceptions;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class ApiException extends RuntimeException {

  protected Error error;
  protected RootCause rootCause;

  public ApiException(Error error) {
    this.error = error;
  }

  public ApiException(Error error, RootCause rootCause) {
    this.error = error;
    this.rootCause = rootCause;

  }

}
