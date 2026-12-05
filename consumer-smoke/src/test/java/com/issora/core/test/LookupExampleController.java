package com.issora.core.test;

import com.issora.core.domain.exception.ConflictException;
import com.issora.core.domain.exception.ResourceNotFoundException;
import com.issora.core.infrastructure.dto.response.ResponseStatusDTO;
import com.issora.core.infrastructure.util.BaseResponseUtils;
import com.issora.core.rest.PublicRestException;
import com.issora.core.rest.RestResponse;
import com.issora.core.rest.RestResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
class LookupExampleController {

    record Resource(int id) {}

    @GetMapping("/resources/{id}")
    ResponseEntity<RestResponse<Resource>> lookup(@PathVariable String id) {
        return RestResponses.get(() -> findResource(id));
    }

    private Optional<Resource> findResource(String id) {
        return switch (id) {
            case "17" -> Optional.of(new Resource(17));
            case "known-missing" -> throw new ResourceNotFoundException("private missing diagnostic");
            case "public-missing" -> throw ResourceNotFoundException.withPublicMessage("Check the resource number.");
            case "conflict" -> throw new ConflictException("The resource is already closed.");
            case "invalid-fields" -> throw PublicRestException.of(HttpStatus.BAD_REQUEST, "Invalid fields",
                    List.of("Fix name.", "Fix email."), "INVALID_FIELDS");
            case "restricted" -> throw PublicRestException.of(HttpStatus.FORBIDDEN, "This resource is restricted.",
                    List.of());
            case "unexpected" -> throw new IllegalStateException("private database diagnostic");
            case "null-result" -> null;
            case "spring-error" -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "private Spring diagnostic");
            default -> Optional.empty();
        };
    }

    @GetMapping("/legacy/resources/{id}")
    ResponseEntity<ResponseStatusDTO<Object>> legacyLookup(@PathVariable String id) {
        return BaseResponseUtils.responseCore(() -> switch (id) {
            case "17" -> Map.of("id", 17);
            case "optional" -> Optional.empty();
            case "known-missing" -> throw new ResourceNotFoundException("fixture");
            case "conflict" -> throw new ConflictException("fixture");
            case "unexpected" -> throw new IllegalStateException("fixture");
            default -> null;
        });
    }
}
