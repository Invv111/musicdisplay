package com.haloclient.client.render;

import net.minecraft.client.Minecraft;
import com.haloclient.client.compat.GlTexture;
import com.haloclient.client.compat.TextureSetup;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Menedżer obrazów obsługujący ładowanie tekstur z trzech źródeł:
 * 1. ResourceLocation (zasoby Minecraft, np. "halo:icon.png")
 * 2. URL (obrazy z internetu, pobierane asynchronicznie)
 * 3. NativeImage (obrazy załadowane bezpośrednio z pamięci)
 *
 * Wszystkie tekstury są cachowane i automatycznie uploadowane na GPU
 * z filtrowaniem LINEAR dla najlepszej jakości skalowania.
 */
public class ImageManager {

    private static final Map<String, CachedImage> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> FAILED_CACHE = new ConcurrentHashMap<>();
    private static final ExecutorService DOWNLOAD_POOL = Executors.newFixedThreadPool(2);
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();



    /**
     * Cached image data zawierająca TextureSetup gotowy do użycia w renderowaniu
     * oraz oryginalne wymiary obrazu potrzebne do poprawnego skalowania.
     */
    public record CachedImage(
        TextureSetup textureSetup,
        int width,
        int height,
        GlTexture texture
    ) {
        public float aspectRatio() {
            return (float) width / (float) height;
        }
    }

    

    // ==========================================
    // === ŁADOWANIE Z IDENTIFIER (ZASOBY MC) ===
    // ==========================================

    /**
     * Ładuje obraz z zasobów Minecraft na podstawie ResourceLocation.
     * Np. fromIdentifier(ResourceLocation.tryBuild("halo", "icon.png"))
     * szuka pliku w assets/halo/icon.png
     *
     * @param id ResourceLocation zasobu (np. "halo:icon.png")
     * @return CachedImage lub null jeśli nie znaleziono
     */
    public static CachedImage fromIdentifier(ResourceLocation id) {
        String key = "id:" + id.toString();
        CachedImage cached = CACHE.get(key);
        if (cached != null) return cached;

        try {
            // Pełna ścieżka do zasobu w assets/<namespace>/textures/<path>
            ResourceLocation texturePath = ResourceLocation.tryBuild(id.getNamespace(), "textures/" + id.getPath());
            var resourceOpt = Minecraft.getInstance().getResourceManager().getResource(texturePath);

            if (resourceOpt.isEmpty()) {
                // Próbuj bez prefiksu textures/
                resourceOpt = Minecraft.getInstance().getResourceManager().getResource(id);
            }

            if (resourceOpt.isEmpty()) return null;

            try (InputStream is = resourceOpt.get().open()) {
                byte[] bytes = is.readAllBytes();
                CachedImage result = uploadFromBytes(id.toString(), bytes);
                if (result != null) CACHE.put(key, result);
                return result;
            }
        } catch (IOException e) {
            System.err.println("[ImageManager] Nie udało się załadować zasobu: " + id + " - " + e.getMessage());
            return null;
        }
    }

    // ================================
    // === ŁADOWANIE Z URL (ASYNC) ===
    // ================================

    /**
     * Pobiera obraz z URL asynchronicznie.
     * Przy pierwszym wywołaniu rozpoczyna pobieranie i zwraca null.
     * Kolejne wywołania zwracają CachedImage po zakończeniu pobierania.
     *
     * @param url URL obrazu do pobrania
     * @return CachedImage lub null jeśli jeszcze nie pobrano
     */
    private static String normalizeUrl(String url) {
        if (url == null) return "";
        if (url.contains("spotifycdn.com/image/")) {
            return url.replaceAll("https?://image-cdn-[a-zA-Z0-9-]+\\.spotifycdn\\.com/image/", "https://i.scdn.co/image/")
                      .replaceAll("https?://image-cdn\\.spotifycdn\\.com/image/", "https://i.scdn.co/image/");
        }
        return url;
    }

    public static CachedImage fromUrl(String url) {
        String normalized = normalizeUrl(url);
        String key = "url:" + normalized;
        CachedImage cached = CACHE.get(key);
        if (cached != null) return cached;

        // Sprawdź czy pobieranie jest w toku
        if (!PENDING_DOWNLOADS.containsKey(key)) {
            PENDING_DOWNLOADS.put(key, true);
            downloadAsync(normalized, key);
        }

        return null; // Jeszcze nie gotowe
    }

    private static final Map<String, Boolean> PENDING_DOWNLOADS = new ConcurrentHashMap<>();

    private static void downloadAsync(String url, String cacheKey) {
        CompletableFuture.runAsync(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(15))
                        .header("Accept", "image/jpeg, image/png")
                        .GET()
                        .build();

                HttpResponse<byte[]> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofByteArray());

                if (response.statusCode() == 200) {
                    byte[] data = response.body();

                    // Planujemy upload na renderThread
                    Minecraft.getInstance().execute(() -> {
                        try {
                            CachedImage result = uploadFromBytes(url, data);
                            if (result != null) {
                                CACHE.put(cacheKey, result);
                            } else {
                                FAILED_CACHE.put(cacheKey, true);
                            }
                            PENDING_DOWNLOADS.remove(cacheKey);
                        } catch (Exception e) {
                            System.err.println("[ImageManager] Błąd parsowania obrazu z URL: " + url + " - " + e.getMessage());
                            FAILED_CACHE.put(cacheKey, true);
                            PENDING_DOWNLOADS.remove(cacheKey);
                        }
                    });
                } else {
                    System.err.println("[ImageManager] HTTP error " + response.statusCode() + " dla URL: " + url);
                    PENDING_DOWNLOADS.remove(cacheKey);
                }
            } catch (Exception e) {
                System.err.println("[ImageManager] Błąd pobierania URL: " + url + " - " + e.getMessage());
                PENDING_DOWNLOADS.remove(cacheKey);
            }
        }, DOWNLOAD_POOL);
    }

    // =====================================
    // === ŁADOWANIE Z NATIVEIMAGE (RAM) ===
    // =====================================

    /**
     * Tworzy CachedImage z surowych bajtów obrazu (PNG/JPG/BMP/GIF).
     *
     * @param name Unikalna nazwa do cachowania
     * @param imageBytes Surowe bajty pliku obrazu
     * @return CachedImage gotowy do renderowania
     */
    public static CachedImage fromBytes(String name, byte[] imageBytes) {
        String key = "native:" + name;
        if (FAILED_CACHE.containsKey(key)) return null;
        CachedImage cached = CACHE.get(key);
        if (cached != null) return cached;

        CachedImage result = uploadFromBytes(name, imageBytes);
        if (result != null) {
            CACHE.put(key, result);
        } else {
            FAILED_CACHE.put(key, true);
        }
        return result;
    }

    // ==============================
    // === UPLOAD NA GPU (RDZEŃ) ===
    // ==============================

    /** Decodes the image and uploads it with mipmaps, so it stays sharp at every size. Null if it is not usable. */
    private static CachedImage uploadFromBytes(String context, byte[] data) {
        try {
            GlTexture texture = GlTexture.decode(data, true, 16); // smaller ones are placeholders
            return new CachedImage(texture.setup(), texture.width(), texture.height(), texture);
        } catch (IOException e) {
            System.err.println("[ImageManager] " + context + ": " + e.getMessage());
            return null;
        }
    }

    /**
     * Usuwa pojedynczy obraz z cache i zwalnia zasoby GPU.
     */
    public static void evict(String key) {
        CachedImage removed = CACHE.remove(key);
        if (removed != null) {
            removed.texture().close();
        }
    }

    /**
     * Czyści cały cache i zwalnia wszystkie zasoby GPU.
     */
    public static void cleanup() {
        for (CachedImage img : CACHE.values()) {
            img.texture().close();
        }
        CACHE.clear();
        PENDING_DOWNLOADS.clear();
    }

    /**
     * Sprawdza czy obraz jest załadowany i gotowy do renderowania.
     */
    public static boolean isLoaded(String url) {
        return CACHE.containsKey("url:" + url);
    }
}
