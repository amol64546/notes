//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.aidtaas.mobius.event.service.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum RequesterType {
  TENANT("TENANT"),
  CONSUMER("CONSUMER"),
  TENANT_USER("TENANT_USER"),
  AGENT_TENANT("AGENT_TENANT"),
  AGENT_USER("AGENT_USER");

  private String value;

  private RequesterType(String value) {
    this.value = value;
  }

  @JsonValue
  public String getValue() {
    return this.value;
  }
}
