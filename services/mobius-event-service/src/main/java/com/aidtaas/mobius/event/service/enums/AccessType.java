//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.aidtaas.mobius.event.service.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum AccessType {
  READ("READ"),
  WRITE("WRITE"),
  EXECUTE("EXECUTE"),
  APPROVAL("APPROVAL");

  private String value;

  private AccessType(String value) {
    this.value = value;
  }

  @JsonValue
  private String value() {
    return this.value;
  }
}
