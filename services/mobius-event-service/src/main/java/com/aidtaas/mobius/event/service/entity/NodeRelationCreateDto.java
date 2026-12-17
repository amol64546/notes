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
public class NodeRelationCreateDto implements Serializable {

  private static final long serialVersionUID = 1L;

  @NotNull(message = "From NodeType must not be null or empty")
  @Schema(description =
      "Type of the source node from which the relation is established. Possible values are: "
          + "DATAVERSE, COHORTS, BIGQUERY, CONTEXT, ENTITY, APPLETS, EXPERIENCES, WIDGETS, PLUGINS, "
          + "BRICKS, WORKFLOW, PACKAGES, PRODUCT, TENANT, ALLIANCE, RATECARD, TEMPLATE, INGESTION, "
          + "ACCOUNT, ORGANISATION, PLATFORM, NEGOTIATION, SUBALLIANCE, WALLETUSERDETAILS, LEDGER, CONTENT, PIPELINE.", example = "BIGQUERY")
  private NodeType fromNode;

  @NotEmpty(message = "From NodeId must not be null or empty")
  @Schema(description = "Unique identifier for the source node.", example = "from-node-123")
  private String fromNodeId;

  @Builder.Default
  @Schema(description = "version of fromNodeId", example = "1", defaultValue = "1")
  private Integer fromNodeVersion = 1;

  @NotNull(message = "To NodeType must not be null or empty")
  @Schema(description =
      "Type of the target node to which the relation is established. Possible values are: "
          + "DATAVERSE, COHORTS, BIGQUERY, CONTEXT, ENTITY, APPLETS, EXPERIENCES, WIDGETS, PLUGINS, "
          + "BRICKS, WORKFLOW, PACKAGES, PRODUCT, TENANT, ALLIANCE, RATECARD, TEMPLATE, INGESTION, "
          + "ACCOUNT, ORGANISATION, PLATFORM, NEGOTIATION, SUBALLIANCE, WALLETUSERDETAILS, LEDGER, CONTENT, PIPELINE.", example = "DATAVERSE")
  private NodeType toNode;

  @NotEmpty(message = "To NodeId must not be null or empty")
  @Schema(description = "Unique identifier for the target node.", example = "to-node-456")
  private String toNodeId;

  @Builder.Default
  @Schema(description = "version of toNodeId", example = "1", defaultValue = "1")
  private Integer toNodeVersion = 1;

  @NotEmpty(message = "UniverseId must not be null or empty")
  @Schema(description = "Identifier for the universe to which this node relation belongs.", example = "universe-789")
  private String universeId;

  @Schema(description = "Name of the source node.", example = "Source Node Name")
  private String fromNodeName;

  @Builder.Default
  @Schema(description = "Indicates if permission is required for the relation.", example = "true", defaultValue = "true")
  private boolean permissionRequired = true;

  @Override
  public String toString() {
    return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
  }
}
