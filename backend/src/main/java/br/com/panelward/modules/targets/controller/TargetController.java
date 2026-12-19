package br.com.panelward.modules.targets.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.panelward.modules.targets.schema.CreateTargetRequest;
import br.com.panelward.modules.targets.schema.TargetResponse;
import br.com.panelward.modules.targets.schema.UpdateTargetRequest;
import br.com.panelward.modules.targets.service.TargetService;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;



@RestController
@RequestMapping("api/targets")
public class TargetController {

    private final TargetService service;

    public TargetController (TargetService service) {
        this.service = service;
    }

    @GetMapping
    public List<TargetResponse> list (
        @RequestParam("year") @Min(2023) @Max(2029) int year) {
        return service.list(year);
    }

    @PostMapping()
    public ResponseEntity<TargetResponse> create(
        @Valid @RequestBody CreateTargetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                    .body(service.create(request));
    }
    
    @PutMapping("/{id")
    public TargetResponse update(@PathVariable("id") UUID id,
        @Valid @RequestBody UpdateTargetRequest request){
        return service.update(id,request);
    }   
    
    @DeleteMapping("/{id")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") UUID id) {
        service.delete(id);
    }

}
