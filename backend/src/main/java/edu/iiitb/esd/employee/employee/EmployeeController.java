package edu.iiitb.esd.employee.employee;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Reads are open to ADMIN and USER; writes are ADMIN only.
 * Create and update use multipart/form-data with two parts:
 *   "data"  -> application/json (EmployeeRequest)
 *   "photo" -> the image file (required on create, optional on update)
 */
@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService service;

    public EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @GetMapping
    public List<EmployeeResponse> list(@RequestParam(name = "q", required = false) String q) {
        return service.list(q);
    }

    @GetMapping("/{employeeId}")
    public EmployeeResponse get(@PathVariable String employeeId) {
        return service.get(employeeId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse register(@Valid @RequestPart("data") EmployeeRequest data,
                                     @RequestPart(name = "photo", required = false) MultipartFile photo) {
        return service.register(data, photo);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping(path = "/{employeeId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EmployeeResponse update(@PathVariable String employeeId,
                                   @Valid @RequestPart("data") EmployeeRequest data,
                                   @RequestPart(name = "photo", required = false) MultipartFile photo) {
        return service.update(employeeId, data, photo);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String employeeId) {
        service.delete(employeeId);
    }
}
