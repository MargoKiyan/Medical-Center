package com.medicalcenter.patient;

import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patients")
public class PatientController {
    private final PatientService service;
    public PatientController(PatientService service) { this.service = service; }
    @GetMapping public Page<PatientResponse> list(@RequestParam(required=false) String cardNumber,
            @RequestParam(required=false) String lastName, @RequestParam(required=false) Boolean active,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size,
            @RequestParam(defaultValue="lastName") String sort, @RequestParam(defaultValue="false") boolean descending) {
        return service.search(cardNumber,lastName,active,page,size,sort,descending);
    }
    @GetMapping("/{id}") public PatientResponse get(@PathVariable Long id) { return service.get(id); }
    @PostMapping public ResponseEntity<PatientResponse> create(@Valid @RequestBody PatientInput input) {
        var result=service.register(input); return ResponseEntity.created(URI.create("/api/patients/" + result.id())).body(result);
    }
    @PutMapping("/{id}") public PatientResponse update(@PathVariable Long id, @Valid @RequestBody PatientInput input) { return service.update(id,input); }
    @PatchMapping("/{id}/archive") public PatientResponse archive(@PathVariable Long id) { return service.archive(id); }
    @PatchMapping("/{id}/restore") public PatientResponse restore(@PathVariable Long id) { return service.restore(id); }
}
