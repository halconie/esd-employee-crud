package edu.iiitb.esd.employee.storage;

import java.time.Duration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Serves photos to signed-in users only (the whole /api/** is behind OAuth). */
@RestController
public class PhotoController {

    private final PhotoStorageService storage;

    public PhotoController(PhotoStorageService storage) {
        this.storage = storage;
    }

    @GetMapping("/api/photos/{name}")
    public ResponseEntity<Resource> photo(@PathVariable String name) {
        Resource file = storage.load(name);
        return ResponseEntity.ok()
                .contentType(storage.mediaTypeOf(name))
                // Safe to cache: a replaced photo always gets a new file name.
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                .body(file);
    }
}
