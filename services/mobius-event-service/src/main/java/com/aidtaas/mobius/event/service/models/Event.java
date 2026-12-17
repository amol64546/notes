package com.aidtaas.mobius.event.service.models;

import com.aidtaas.mobius.event.service.enums.NodeType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import java.io.Serializable;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(Include.NON_DEFAULT)
@JsonIgnoreProperties(ignoreUnknown = true)
@Document
public class Event implements Serializable {

  private static final long serialVersionUID = 1L;

  @Id
  private String id;

  @Builder.Default
  private Integer version = 1;

  private String name;
  private String description;
  private String tenantId;

  private NodeType nodeType;
  private String nodeId;

  private Integer nodeVersion;

  @Builder.Default
  private Set<String> tenantsWithExecuteAccess = new HashSet<>();

  @Builder.Default
  private Set<String> tenantsWithReadAccess = new HashSet<>();

  @Builder.Default
  private Set<String> tenantsWithWriteAccess = new HashSet<>();

  @Builder.Default
  private Set<String> tenantUsersWithExecuteAccess = new HashSet<>();

  @Builder.Default
  private Set<String> tenantUsersWithReadAccess = new HashSet<>();

  @Builder.Default
  private Set<String> tenantUsersWithWriteAccess = new HashSet<>();


  @CreatedDate
  private Date createdAt;

  @LastModifiedDate
  private Date updatedAt;

  @Builder.Default
  private boolean active = true;

  @Override
  public String toString() {
    return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
  }
}