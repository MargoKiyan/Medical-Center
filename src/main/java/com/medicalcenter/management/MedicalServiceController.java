package com.medicalcenter.management;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/services")
public class MedicalServiceController {
    private final MedicalServiceManagementService service;
    public MedicalServiceController(MedicalServiceManagementService service) {this.service=service;}
    @GetMapping public Object list(@RequestParam(required=false) String name,@RequestParam(required=false) Boolean active,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="name") String sort,@RequestParam(defaultValue="false") boolean descending) {return service.search(name,active,page,size,sort,descending);}
    @PostMapping public ResponseEntity<MedicalServiceManagementService.Info> create(@Valid @RequestBody MedicalServiceManagementService.Input input) {var x=service.create(input);return ResponseEntity.created(URI.create("/api/services/"+x.id())).body(x);}
    @PutMapping("/{id}") public Object update(@PathVariable Long id,@Valid @RequestBody MedicalServiceManagementService.Input input) {return service.update(id,input);}
    @PatchMapping("/{id}/active") public Object active(@PathVariable Long id,@Valid @RequestBody UserController.ActiveChange input) {return service.setActive(id,input.active());}
}
