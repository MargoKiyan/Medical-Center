package com.medicalcenter.management;

import com.medicalcenter.enums.AppointmentStatus;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service;
    public AppointmentController(AppointmentService service){this.service=service;}
    @GetMapping public Object list(@RequestParam(required=false) Long doctorId,@RequestParam(required=false) Long patientId,@RequestParam(required=false) Long serviceId,@RequestParam(required=false) AppointmentStatus status,@RequestParam(required=false) Instant from,@RequestParam(required=false) Instant to,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="startAt") String sort,@RequestParam(defaultValue="false") boolean descending){return service.search(doctorId,patientId,serviceId,status,from,to,page,size,sort,descending);}
    @GetMapping("/{id}") public Object get(@PathVariable Long id){return service.get(id);}
    @GetMapping("/availability") public Object availability(@RequestParam Long doctorId,@RequestParam Long serviceId,@RequestParam Long patientId,@RequestParam LocalDate date){return service.availability(doctorId,serviceId,patientId,date);}
    @PostMapping public ResponseEntity<AppointmentService.Info> create(@Valid @RequestBody AppointmentService.Create input){var a=service.create(input);return ResponseEntity.created(URI.create("/api/appointments/"+a.id())).body(a);}
    @PatchMapping("/{id}/reschedule") public Object reschedule(@PathVariable Long id,@Valid @RequestBody AppointmentService.Reschedule input){return service.reschedule(id,input);}
    @PatchMapping("/{id}/cancel") public Object cancel(@PathVariable Long id,@Valid @RequestBody AppointmentService.Cancel input){return service.cancel(id,input);}
    @PatchMapping("/{id}/arrive") public Object arrive(@PathVariable Long id){return service.arrive(id);}
    @PatchMapping("/{id}/no-show") public Object noShow(@PathVariable Long id){return service.noShow(id);}
    @PatchMapping("/{id}/start") public Object start(@PathVariable Long id){return service.start(id);}
}
