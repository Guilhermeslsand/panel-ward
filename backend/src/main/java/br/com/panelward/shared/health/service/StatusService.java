package br.com.panelward.shared.health.service;

import org.springframework.stereotype.Service;

import br.com.panelward.shared.health.schema.StatusResponse;;

@Service
public class StatusService {

    public StatusResponse getStatus() {
        return new StatusResponse(
            "panel-ward-api",
            "UP"
        );
    }
}
