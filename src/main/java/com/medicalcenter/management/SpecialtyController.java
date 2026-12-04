package com.medicalcenter.management;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/specialties")
public class SpecialtyController {
    private final SpecialtyService service;
    public SpecialtyController(SpecialtyService service) {this.service=service;}
    @GetMapping public Object list(@RequestParam(required=false) String name,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="name") String sort,@RequestParam(defaultValue="false") boolean descending) {return service.search(name,page,size,sort,descending);}
    @PostMapping public ResponseEntity<SpecialtyService.Info> create(@Valid @RequestBody SpecialtyService.Input input) {var x=service.create(input);return ResponseEntity.created(URI.create("/api/specialties/"+x.id())).body(x);}
    @PutMapping("/{id}") public Object update(@PathVariable Long id,@Valid @RequestBody SpecialtyService.Input input) {return service.update(id,input);}
}
