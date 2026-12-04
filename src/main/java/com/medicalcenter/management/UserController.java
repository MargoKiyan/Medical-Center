package com.medicalcenter.management;

import com.medicalcenter.enums.UserRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/users")
public class UserController {
    public record RoleChange(@NotNull UserRole role) { }
    public record ActiveChange(@NotNull Boolean active) { }
    private final UserManagementService service;
    public UserController(UserManagementService service) { this.service=service; }
    @GetMapping public Object list(@RequestParam(required=false) String username,@RequestParam(required=false) UserRole role,@RequestParam(required=false) Boolean active,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="username") String sort,@RequestParam(defaultValue="false") boolean descending) {return service.search(username,role,active,page,size,sort,descending);}
    @PostMapping public ResponseEntity<UserManagementService.UserInfo> create(@Valid @RequestBody UserManagementService.CreateUser input) {var u=service.create(input);return ResponseEntity.created(URI.create("/api/users/"+u.id())).body(u);}
    @PatchMapping("/{id}/role") public Object role(@PathVariable Long id,@Valid @RequestBody RoleChange input) {return service.changeRole(id,input.role());}
    @PatchMapping("/{id}/active") public Object active(@PathVariable Long id,@Valid @RequestBody ActiveChange input) {return service.setActive(id,input.active());}
}
