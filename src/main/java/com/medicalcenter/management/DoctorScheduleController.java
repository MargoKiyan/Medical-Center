package com.medicalcenter.management;

import jakarta.validation.Valid;
import java.net.URI;
import java.time.LocalDate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/schedules")
public class DoctorScheduleController {
    private final DoctorScheduleService schedules;
    public DoctorScheduleController(DoctorScheduleService schedules) { this.schedules=schedules; }
    @GetMapping public Object list(@RequestParam(required=false) Long doctorId,@RequestParam LocalDate from,@RequestParam LocalDate to) {return schedules.list(doctorId,from,to);}
    @GetMapping("/{id}") public Object get(@PathVariable Long id) {return schedules.get(id);}
    @PostMapping public ResponseEntity<DoctorScheduleService.Info> create(@Valid @RequestBody DoctorScheduleService.Input input) {var s=schedules.create(input);return ResponseEntity.created(URI.create("/api/schedules/"+s.id())).body(s);}
    @PutMapping("/{id}") public Object update(@PathVariable Long id,@Valid @RequestBody DoctorScheduleService.Input input) {return schedules.update(id,input);}
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) {schedules.delete(id);return ResponseEntity.noContent().build();}
}
