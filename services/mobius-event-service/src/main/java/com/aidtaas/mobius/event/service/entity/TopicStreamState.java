package com.aidtaas.mobius.event.service.entity;

import lombok.Data;
import reactor.core.Disposable;
import reactor.core.publisher.Sinks;

@Data
public class TopicStreamState {
  private final Sinks.Many<String> sink;
  private final Sinks.One<Boolean> readySignal;
  private final Disposable disposable;

  public TopicStreamState(
    Sinks.Many<String> sink,
    Sinks.One<Boolean> readySignal,
    Disposable disposable
  ) {
    this.sink = sink;
    this.readySignal = readySignal;
    this.disposable = disposable;
  }
}