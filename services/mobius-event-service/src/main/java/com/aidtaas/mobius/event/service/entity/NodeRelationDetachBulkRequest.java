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
public class NodeRelationDetachBulkRequest implements Serializable {

  private static final long serialVersionUID = 1L;

  @NotEmpty(message = "nodeId must not be null or empty")
  @Schema(description = "The unique identifier for the node.", example = "6464-564-5646464-48465")
  private String nodeId;

  @Schema(description = "node version to be deleted", example = "1", defaultValue = "1")
  @Builder.Default
  private Integer version = 1;

  @NotNull(message = "nodeType Id must not be null or empty")
  @Schema(description = "The type of the node. This defines the category or classification of the node.", example = "TENANT")
  private NodeType nodeType;

  @Builder.Default
  @Schema(description = "Indicates if permission is required for the relation.", example = "true", defaultValue = "true")
  private boolean removePermission = true;

  @Override
  public String toString() {
    return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
  }
}
