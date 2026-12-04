package com.medicalcenter.management;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/doctors")
public class DoctorController {
    public record ServiceAssignment(@NotNull Long serviceId) { }
    private final DoctorManagementService doctors; private final DoctorServiceManagementService links;
    public DoctorController(DoctorManagementService doctors,DoctorServiceManagementService links) {this.doctors=doctors;this.links=links;}
    @GetMapping public Object list(@RequestParam(required=false) String lastName,@RequestParam(required=false) Long specialtyId,@RequestParam(required=false) Boolean active,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="lastName") String sort,@RequestParam(defaultValue="false") boolean descending) {return doctors.search(lastName,specialtyId,active,page,size,sort,descending);}
    @GetMapping("/{id}") public Object get(@PathVariable Long id) {return doctors.get(id);}
    @PostMapping public ResponseEntity<DoctorManagementService.Info> create(@Valid @RequestBody DoctorManagementService.Create input) {var x=doctors.create(input);return ResponseEntity.created(URI.create("/api/doctors/"+x.id())).body(x);}
    @PutMapping("/{id}") public Object update(@PathVariable Long id,@Valid @RequestBody DoctorManagementService.Edit input) {return doctors.update(id,input);}
    @PatchMapping("/{id}/active") public Object active(@PathVariable Long id,@Valid @RequestBody UserController.ActiveChange input) {return doctors.setActive(id,input.active());}
    @GetMapping("/{id}/services") public Object listServices(@PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {return links.list(id,page,size);}
    @PostMapping("/{id}/services") public Object assign(@PathVariable Long id,@Valid @RequestBody ServiceAssignment input) {return links.assign(id,input.serviceId());}
    @PatchMapping("/{id}/services/{serviceId}/active") public Object activeService(@PathVariable Long id,@PathVariable Long serviceId,@Valid @RequestBody UserController.ActiveChange input) {return links.setActive(id,serviceId,input.active());}
}
