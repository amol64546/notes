package com.aidtaas.mobius.event.service.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Direction {

  DESC("DESC"),
  ASC("ASC");

  private String value;

  Direction(String value) {
    this.value = value;
  }

  @JsonValue
  private String value() {
    return this.value;
  }

}
