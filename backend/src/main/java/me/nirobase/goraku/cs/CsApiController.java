package me.nirobase.goraku.cs;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.nirobase.goraku.cs.discord.DiscordService;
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
        DiscordService.Attachment attachment = null;
        if (image != null && !image.isEmpty()) {
            String type = image.getContentType();
            if (type == null || !type.toLowerCase().startsWith("image/")) {
                return ResponseEntity.badRequest().body("image only");
            }
            try {
                attachment = new DiscordService.Attachment(image.getBytes(), type.toLowerCase());
            } catch (IOException e) {
                log.error("image get error");
                return ResponseEntity.badRequest().body("fail get image");
            }
        }
        return ResponseEntity.status(csService.sendCsRequest(csRequest, attachment)).build();
    }
}
