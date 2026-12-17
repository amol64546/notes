package com.aidtaas.mobius.event.service.exceptions;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatusCode;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder
public class Error implements Serializable {

  private static final long serialVersionUID = 1L;

  private String origin;

  private HttpStatusCode httpStatusCode;
  private int errorCode;
  private String errorMessage;
  private String actionRequired;

  private Object rootCause;

  private long timestamp;

  public Error(HttpStatusCode httpStatusCode, int errorCode, String errorMessage,
      String actionRequired) {
    this.httpStatusCode = httpStatusCode;
    this.errorCode = errorCode;
    this.errorMessage = errorMessage;
    this.actionRequired = actionRequired;
  }


}
