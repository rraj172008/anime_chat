package com.animechat.controller;

import com.animechat.dto.StoryDtos.*;
import com.animechat.entity.StoryAsset;
import com.animechat.exception.ApiException;
import com.animechat.repository.StoryAssetRepository;
import com.animechat.service.ImageService;
import com.animechat.service.SceneArtService;
import com.animechat.story.StoryCatalog;
import com.animechat.story.StoryDef;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/** Admin only (SecurityConfig protects /api/admin/**). See, upload, repaint or remove the picture of every story scene. */
@RestController
@RequestMapping("/api/admin/story-assets")
public class StoryAssetController {

    private final StoryAssetRepository assets;
    private final StoryCatalog catalog;
    private final ImageService images;
    private final SceneArtService art;

    public StoryAssetController(StoryAssetRepository assets, StoryCatalog catalog, ImageService images, SceneArtService art) {
        this.assets = assets; this.catalog = catalog; this.images = images; this.art = art;
    }

    @GetMapping
    public AssetPage list() {
        Map<String, StoryAsset> have = new HashMap<>();
        assets.findAll().forEach(a -> have.put(a.getAssetKey(), a));
        List<AssetView> out = new ArrayList<>();
        catalog.assetKeys().forEach((k, d) -> out.add(view(k, d, have.get(k))));
        return new AssetPage(art.ready(), art.status(), art.madeToday(), art.perDay(), out);
    }

    @PutMapping
    public AssetView put(@Valid @RequestBody AssetRequest req) {
        StoryDef d = story(req.key());
        String url = req.url().trim();
        if (!(url.startsWith("https://res.cloudinary.com/") || (url.startsWith("/") && !url.startsWith("//"))))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use a Cloudinary https link or a path on this site.");
        return view(req.key(), d, save(req.key(), url, req.credit()));
    }

    @PostMapping(value = "/{key}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AssetView upload(@PathVariable String key, @RequestPart("file") MultipartFile file,
                            @RequestParam(value = "credit", required = false) String credit) {
        StoryDef d = story(key);
        return view(key, d, save(key, images.store(file, SceneArtService.FOLDER), credit));
    }

    /** Paint this one again: forget the current picture and queue a new one. */
    @PostMapping("/{key}/paint")
    public AssetView paint(@PathVariable String key) {
        StoryDef d = story(key);
        if (!art.ready()) throw new ApiException(HttpStatus.BAD_REQUEST, art.status());
        art.resume();
        delete(key);
        if (!art.request(key, d.images().get(key).prompt()))
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Today's limit of automatic pictures has been reached.");
        return view(key, d, null);
    }

    /** Back to the built-in artwork (or a new automatic picture the next time somebody plays it). */
    @DeleteMapping("/{key}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String key) {
        assets.findByAssetKey(key).ifPresent(a -> { assets.delete(a); images.delete(a.getUrl()); });
    }

    private StoryAsset save(String key, String url, String credit) {
        String c = credit == null || credit.isBlank() ? null : credit.trim();
        StoryAsset a = assets.findByAssetKey(key).orElse(null);
        String old = a == null ? null : a.getUrl();
        if (a == null) a = new StoryAsset(key, url, c); else a.set(url, c);
        assets.save(a);
        if (old != null && !old.equals(url)) images.delete(old);
        return a;
    }

    private AssetView view(String key, StoryDef d, StoryAsset a) {
        StoryDef.Art x = d.images().get(key);
        boolean pending = a == null && art.images(d, false).get(key).pending();
        return new AssetView(key, d.universe(), d.part(), d.title(), x.prompt(), SceneArtService.builtIn(x),
                a == null ? null : a.getUrl(), a == null ? null : a.getCredit(), pending);
    }

    private StoryDef story(String key) {
        StoryDef d = catalog.assetKeys().get(key);
        if (d == null) throw new ApiException(HttpStatus.BAD_REQUEST, "No story uses the image key '" + key + "'.");
        return d;
    }
}
