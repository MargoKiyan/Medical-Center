package com.medicalcenter.management;

import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/statistics")
public class StatisticsController {
    private final StatisticsService service;
    public StatisticsController(StatisticsService service){this.service=service;}
    @GetMapping("/summary") public Object summary(@RequestParam LocalDate from,@RequestParam LocalDate to){return service.summary(from,to);}
    @GetMapping("/appointment-statuses") public Object statuses(@RequestParam LocalDate from,@RequestParam LocalDate to){return service.statuses(from,to);}
    @GetMapping("/doctors") public Object doctors(@RequestParam LocalDate from,@RequestParam LocalDate to,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.doctors(from,to,page,size);}
    @GetMapping("/services") public Object services(@RequestParam LocalDate from,@RequestParam LocalDate to,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.services(from,to,page,size);}
    @GetMapping("/completed-value") public Object value(@RequestParam LocalDate from,@RequestParam LocalDate to){return service.completedValue(from,to);}
    @GetMapping("/monthly") public Object monthly(@RequestParam LocalDate from,@RequestParam LocalDate to){return service.monthly(from,to);}
    @GetMapping("/patients-without-completed-visits") public Object patients(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return service.patientsWithoutCompleted(page,size);}
}
