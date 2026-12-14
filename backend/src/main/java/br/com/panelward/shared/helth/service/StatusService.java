package br.com.panelward.shared.helth.service;

import br.com.panelward.shared.helth.schema.StatusResponse;
import org.springframework.stereotype.Service;;

@Service
public class StatusService {

    public StatusResponse getStatus() {
        return new StatusResponse(
            "panel-ward-api",
            "UP"
        );
    }
}
