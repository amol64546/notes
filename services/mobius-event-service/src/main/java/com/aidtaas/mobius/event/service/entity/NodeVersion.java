package com.aidtaas.mobius.event.service.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class NodeVersion implements Serializable {

  private static final long serialVersionUID = 1L;

  @Schema(description = "The unique identifier of the node", example = "wf1")
  private String nodeId;

  @Builder.Default
  @Schema(description = "The version of the node", example = "1")
  private Integer version = 1;

  @Override
  public String toString() {
    return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
  }
}