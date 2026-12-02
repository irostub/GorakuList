package me.nirobase.goraku.web;

import lombok.RequiredArgsConstructor;
import me.nirobase.goraku.machine.MachineService;
import me.nirobase.goraku.store.StoreService;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** sitemap.xml, robots.txt. 이 컨트롤러는 /api 밖이라 API 명세(springdoc)에 들어가지 않는다. */
@RestController
@RequiredArgsConstructor
public class SeoController {
    private final StoreService storeService;
    private final MachineService machineService;
    private final SiteInfo site;

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public ResponseEntity<String> sitemap() {
        StringBuilder sb = new StringBuilder(4096);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
                .append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        loc(sb, site.abs("/"));
        for (Long id : storeService.getAllStoreIds()) {
            loc(sb, site.abs("/store/" + id));
        }
        String lastCity1 = null;
        for (String[] region : storeService.getRegions()) {
            if (region[0].isBlank() || region[1].isBlank()) {
                continue;
            }
            if (!region[0].equals(lastCity1)) {
                loc(sb, site.abs("/region/" + pathSeg(region[0])));
                lastCity1 = region[0];
            }
            loc(sb, site.abs("/region/" + pathSeg(region[0]) + "/" + pathSeg(region[1])));
        }
        for (Long id : machineService.getMachineIdsWithStores()) {
            loc(sb, site.abs("/machine/" + id));
        }
        sb.append("</urlset>\n");
        return ResponseEntity.ok().cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic())
                .contentType(new MediaType(MediaType.APPLICATION_XML, StandardCharsets.UTF_8))
                .body(sb.toString());
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> robots() {
        String body = "User-agent: *\nAllow: /\nDisallow: /api/\n\nSitemap: " + site.abs("/sitemap.xml") + "\n";
        return ResponseEntity.ok()
                .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                .body(body);
    }

    private static void loc(StringBuilder sb, String url) {
        sb.append("  <url><loc>").append(xml(url)).append("</loc></url>\n");
    }

    private static String pathSeg(String v) {
        return UriUtils.encodePathSegment(v, StandardCharsets.UTF_8);
    }

    private static String xml(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
