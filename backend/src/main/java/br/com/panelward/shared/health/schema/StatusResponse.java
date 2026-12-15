package br.com.panelward.shared.health.schema;

public record StatusResponse(
    String application,
    String status
) {}
