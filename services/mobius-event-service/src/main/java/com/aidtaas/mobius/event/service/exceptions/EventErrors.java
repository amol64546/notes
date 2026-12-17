package com.aidtaas.mobius.event.service.exceptions;

import org.springframework.http.HttpStatus;

public class EventErrors {


  // 400 Bad Request
  public static final Error STREAM_NOT_INITIALIZED = new Error(HttpStatus.BAD_REQUEST, 400001,
      "Invalid nodeType for stream initialization.",
      "Please ensure the nodeType is valid and try again.");


  // 401
  public static final Error INVALID_TOKEN = new Error(HttpStatus.UNAUTHORIZED, 401001,
      "The token provided is invalid. Please ensure you enter a valid token.",
      "The token you provided is not recognized. Kindly supply a correct token to proceed.");

  public static final Error EMPTY_TOKEN = new Error(HttpStatus.UNAUTHORIZED, 401002,
      "The API execution cannot proceed without a provided token.",
      "Please ensure the token is included to execute the API request.");

  // 403
  public static final Error TENANT_NOT_AUTHORIZED = new Error(HttpStatus.FORBIDDEN, 403001,
      "You're not authorized to access the resource",
      "Kindly request appropriate access required for your needs to its owner");

  public static final Error ACCESS_VIOLATION = new Error(HttpStatus.FORBIDDEN, 403002,
      "You're not authorized to perform the action.",
      "Only the owner of the resource can perform this action.");



  // 404 NOT FOUND
  public static final Error NOT_FOUND = new Error(HttpStatus.NOT_FOUND, 404001,
      "Entity not found.",
      "Please check the entity ID and try again.");


  // 409
  public static final Error EVENT_NOT_ACTIVE = new Error(HttpStatus.CONFLICT, 409001,
      "The event is not active.",
      "Please ensure the event is active before proceeding with the operation.");

  public static final Error EVENT_EXISTS = new Error(HttpStatus.CONFLICT, 409002,
      "Event exists with same name.",
      "Please verify the event name and try again with a different name.");


  // 503
  public static final Error SERVICE_UNAVAILABLE = new Error(HttpStatus.SERVICE_UNAVAILABLE, 503001,
      "On or more service(s) are not up and running ",
      "Kindly verify your request or contact the support team");


}
