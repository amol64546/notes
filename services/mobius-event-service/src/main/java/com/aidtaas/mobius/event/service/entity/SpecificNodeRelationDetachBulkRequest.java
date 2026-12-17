package com.aidtaas.mobius.event.service.entity;

import com.aidtaas.mobius.event.service.enums.NodeType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class SpecificNodeRelationDetachBulkRequest implements Serializable {

  private static final long serialVersionUID = 1L;

  @NotEmpty(message = "fromNodeId must not be null or empty")
  @Schema(description = "The unique identifier for the node.", example = "6464-564-5646464-48465")
  private String fromNodeId;

  @Schema(description = "fromNodeVersion to be deleted", example = "1", defaultValue = "1")
  @Builder.Default
  private Integer fromNodeVersion = 1;

  @NotNull(message = "fromNodeType Id must not be null or empty")
  @Schema(description = "The type of the node. This defines the category or classification of the node.", example = "TENANT")
  private NodeType fromNode;

  @NotEmpty(message = "toNodeId must not be null or empty")
  @Schema(description = "The unique identifier for the node.", example = "6464-564-5646464-48465")
  private String toNodeId;

  @Schema(description = "toNodeVersion to be deleted", example = "1", defaultValue = "1")
  @Builder.Default
  private Integer toNodeVersion = 1;

  @NotNull(message = "toNodeType Id must not be null or empty")
  @Schema(description = "The type of the node. This defines the category or classification of the node.", example = "TENANT")
  private NodeType toNode;


  @Override
  public String toString() {
    return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
  }
}
