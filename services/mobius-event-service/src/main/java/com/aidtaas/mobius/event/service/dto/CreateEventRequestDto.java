package com.aidtaas.mobius.event.service.dto;

import com.aidtaas.mobius.event.service.enums.NodeType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_EMPTY)
@JsonIgnoreProperties(ignoreUnknown = true)
public class CreateEventRequestDto implements Serializable {

  private static final long serialVersionUID = 1L;

  @NotBlank(message = "Event name is required")
  private String name;

  private String description;

  @NotNull(message = "NodeType is required")
  private NodeType nodeType;

  @NotBlank(message = "NodeId is required")
  private String nodeId;

  @Builder.Default
  private Integer nodeVersion = 1;

  public String toString() {
    return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
  }


}