//
// Source code recreated from a .class file by IntelliJ IDEA
// (powered by FernFlower decompiler)
//

package com.aidtaas.mobius.event.service.enums;

import com.fasterxml.jackson.annotation.JsonValue;

public enum AccessibilityStatus {
  APPROVED("APPROVED"),
  REVOKED("REVOKED");

  private String value;

  private AccessibilityStatus(String value) {
    this.value = value;
  }

  @JsonValue
  private String getValue() {
    return this.value;
  }
}
