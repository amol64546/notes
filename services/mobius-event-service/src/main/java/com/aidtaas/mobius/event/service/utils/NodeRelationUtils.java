package com.aidtaas.mobius.event.service.utils;

import com.aidtaas.mobius.event.service.config.Properties;
import com.aidtaas.mobius.event.service.entity.NodeRelationCreateDto;
import com.aidtaas.mobius.event.service.entity.NodeRelationDetachBulkRequest;
import com.aidtaas.mobius.event.service.entity.SpecificNodeRelationDetachBulkRequest;
import com.aidtaas.mobius.event.service.enums.NodeType;
import com.aidtaas.mobius.event.service.models.Event;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NodeRelationUtils {

  private final ApiClientUtils apiClientUtils;
  private final Properties properties;

  // create node relation
  public void createNodeRelation(Event event) {

    NodeRelationCreateDto nodeRelationCreateDto =
        NodeRelationCreateDto.builder()
            .fromNode(NodeType.EVENT)
            .fromNodeId(event.getId())
            .fromNodeName(event.getName())
            .fromNodeVersion(event.getVersion())
            .toNode(event.getNodeType())
            .toNodeId(event.getNodeId())
            .toNodeVersion(event.getNodeVersion())
            .universeId("123")
            .build();

    log.info("Creating node relation with details: {}", nodeRelationCreateDto);
    apiClientUtils.makeApiCall(HttpMethod.POST, properties.getCreateNodeRelationUrl(),
            nodeRelationCreateDto)
        .doOnSuccess(
            response -> log.info("Node relation creation completed for event: {}", event.getId()))
        .doOnError(
            error -> log.error("Node relation creation failed for event: {}", event.getId(), error))
        .subscribe(); // fire-and-forget
  }

  // update node relation
  public void deleteNodeToNodeRelation(Event event) {
    SpecificNodeRelationDetachBulkRequest specificNodeRelationDetachBulkRequest =
        SpecificNodeRelationDetachBulkRequest.builder()
            .fromNode(NodeType.EVENT)
            .fromNodeId(event.getId())
            .fromNodeVersion(event.getVersion())
            .toNode(event.getNodeType())
            .toNodeId(event.getNodeId())
            .toNodeVersion(event.getNodeVersion())
            .build();
    log.info("Deleting node to node relation with details: {}",
        specificNodeRelationDetachBulkRequest);

    apiClientUtils.makeApiCall(HttpMethod.DELETE,
            properties.getDeleteBulkNodeToNodeRelationUrl(),
            specificNodeRelationDetachBulkRequest)
        .doOnSuccess(response -> log.info("Node to node relation deletion completed for event: {}",
            event.getId()))
        .doOnError(
            error -> log.error("Node to node relation deletion failed for event: {}", event.getId(),
                error))
        .subscribe(); // fire-and-forget
  }

  // delete node relation
  public void deleteNodeRelation(Event event) {

    NodeRelationDetachBulkRequest nodeRelationDetachBulkRequest =
        NodeRelationDetachBulkRequest.builder()
            .nodeType(NodeType.EVENT)
            .nodeId(event.getId())
            .version(event.getVersion())
            .build();
    log.info("Deleting node relation with details: {}", nodeRelationDetachBulkRequest);

    apiClientUtils.makeApiCall(HttpMethod.DELETE, properties.getDeleteBulkNodeRelationUrl(),
            List.of(nodeRelationDetachBulkRequest))
        .doOnSuccess(
            response -> log.info("Node relation deletion completed for event: {}", event.getId()))
        .doOnError(
            error -> log.error("Node relation deletion failed for event: {}", event.getId(), error))
        .subscribe(); // fire-and-forget
  }


}
