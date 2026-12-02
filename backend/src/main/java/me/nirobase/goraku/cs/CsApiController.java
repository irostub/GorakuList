package me.nirobase.goraku.cs;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/cs")
public class CsApiController {
    private final CsService csService;

    @PostMapping(consumes = {MediaType.MULTIPART_FORM_DATA_VALUE})
    public ResponseEntity<?> doCsRequest(@RequestPart CsRequest csRequest, @RequestPart(required = false) MultipartFile image) {
        HttpStatusCode status;
        try {
            status = csService.sendCsRequest(csRequest, image != null ? image.getBytes() : null);
        } catch (IOException e) {
            log.error("image get error");
            return ResponseEntity.badRequest().body("fail get image");
        }
        return ResponseEntity.status(status).build();
    }
}
