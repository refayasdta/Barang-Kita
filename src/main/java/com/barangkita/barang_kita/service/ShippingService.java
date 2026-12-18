package com.barangkita.barang_kita.service;

import com.barangkita.barang_kita.entity.ShippingCacheEntry;
import com.barangkita.barang_kita.repository.ShippingCacheRepository;
import com.barangkita.barang_kita.security.ShippingRateLimiter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ShippingService {

    private static final String BASE_URL = "https://rajaongkir.komerce.id/api/v1";
    private static final Pattern ZIP_PATTERN = Pattern.compile("\\b(\\d{5})\\b");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");

    public static final int MAX_QUERY_LENGTH = 60;
    public static final int MIN_WEIGHT_GRAMS = 1000;
    public static final int MAX_WEIGHT_GRAMS = 30000;
    public static final int WEIGHT_STEP_GRAMS = 1000;
    public static final int MAX_ADDRESS_CANDIDATES = 3;
    private static final int MAX_MEMORY_CACHE_ENTRIES = 500;

    private static final Duration DESTINATION_POSITIVE_TTL = Duration.ofDays(7);
    private static final Duration DESTINATION_NEGATIVE_TTL = Duration.ofHours(1);
    private static final Duration ORIGIN_TTL = Duration.ofDays(30);

    private static final TypeReference<List<Map<String, Object>>> LIST_OF_MAPS_TYPE = new TypeReference<>() {};
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    @Value("${rajaongkir.api-key:}")
    private String apiKey;

    @Value("${rajaongkir.origin-search:bandung}")
    private String originSearch;

    @Value("${rajaongkir.origin-id:}")
    private String configuredOriginId;

    @Value("${rajaongkir.couriers:jne:jnt:sicepat:anteraja:pos}")
    private String defaultCouriers;

    @Value("${shipping.cache.cost-ttl-hours:24}")
    private long costCacheTtlHours = 24;

    @Autowired(required = false)
    private ShippingRateLimiter rateLimiter;

    @Autowired(required = false)
    private ShippingCacheRepository cacheRepository;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Bounded L1 in-memory LRU caches backed by L2 PostgreSQL shipping_cache
    private volatile CachedValue<Map<String, Object>> cachedOrigin = null;
    private final Map<String, CachedValue<List<Map<String, Object>>>> destinationCache = createBoundedLruMap();
    private final Map<String, CachedValue<List<Map<String, Object>>>> costCache = createBoundedLruMap();

    public boolean isConfigured() {
        return apiKey != null && !apiKey.trim().isEmpty() && !apiKey.trim().equals("YOUR_RAJAONGKIR_API_KEY");
    }

    public static String normalizeQuery(String query) {
        if (query == null) return "";
        String collapsed = MULTI_SPACE.matcher(query.trim()).replaceAll(" ");
        if (collapsed.length() > MAX_QUERY_LENGTH) {
            collapsed = collapsed.substring(0, MAX_QUERY_LENGTH).trim();
        }
        return collapsed;
    }

    /**
     * Clamps weight to [1kg..30kg] and rounds up to 1,000g increments to match courier billing
     * and prevent gram-by-gram cache busting.
     */
    public static int normalizeWeightGrams(int weightGrams) {
        int clamped = Math.max(100, Math.min(MAX_WEIGHT_GRAMS, weightGrams));
        int rounded = ((clamped + WEIGHT_STEP_GRAMS - 1) / WEIGHT_STEP_GRAMS) * WEIGHT_STEP_GRAMS;
        return Math.max(MIN_WEIGHT_GRAMS, Math.min(MAX_WEIGHT_GRAMS, rounded));
    }

    public List<Map<String, Object>> searchDestinations(String query) throws Exception {
        return searchDestinations(query, null, null);
    }

    public List<Map<String, Object>> searchDestinations(String query, String userKey, String ipKey) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("RajaOngkir API key belum diatur.");
        }
        String cleanQuery = normalizeQuery(query);
        if (cleanQuery.length() < 2) {
            return Collections.emptyList();
        }

        String cacheKey = "DEST:" + cleanQuery.toLowerCase(Locale.ROOT);
        List<Map<String, Object>> cached = getListFromCache(destinationCache, cacheKey);
        if (cached != null) {
            return cached;
        }

        // Cache miss -> enforce per-user, per-IP, and global daily upstream quota BEFORE calling RajaOngkir
        if (rateLimiter != null) {
            rateLimiter.consumeUpstreamQuota(userKey, ipKey);
        }

        String encoded = URLEncoder.encode(cleanQuery, StandardCharsets.UTF_8);
        String url = BASE_URL + "/destination/domestic-destination?search=" + encoded + "&limit=10&offset=0";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(12))
                .header("key", apiKey.trim())
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = executeHttpRequest(request);
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException(extractApiError(response.body(), "Gagal mencari tujuan pengiriman (HTTP " + response.statusCode() + ")"));
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode dataNode = root.path("data");

        List<Map<String, Object>> results = new ArrayList<>();
        if (dataNode.isArray()) {
            for (JsonNode item : dataNode) {
                String id = nodeText(item.path("id"));
                if (id.isEmpty()) continue;

                String label = nodeText(item.path("label"));
                String subdistrict = nodeText(item.path("subdistrict_name"));
                String district = nodeText(item.path("district_name"));
                String city = nodeText(item.path("city_name"));
                String province = nodeText(item.path("province_name"));
                String zipCode = nodeText(item.path("zip_code"));

                if (label.isEmpty()) {
                    List<String> parts = new ArrayList<>();
                    if (!subdistrict.isEmpty()) parts.add(subdistrict);
                    if (!district.isEmpty()) parts.add(district);
                    if (!city.isEmpty()) parts.add(city);
                    if (!province.isEmpty()) parts.add(province);
                    label = String.join(", ", parts);
                }

                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("id", id);
                entry.put("label", label);
                entry.put("subdistrict", subdistrict);
                entry.put("district", district);
                entry.put("city", city);
                entry.put("province", province);
                entry.put("zipCode", zipCode);
                results.add(entry);
            }
        }

        // Negative-cache empty results too (1h TTL) so invalid searches cannot bypass cache and drain quota
        Duration ttl = results.isEmpty() ? DESTINATION_NEGATIVE_TTL : DESTINATION_POSITIVE_TTL;
        putListInCache(destinationCache, cacheKey, results, ttl);
        return results;
    }

    public Map<String, Object> getOrigin() throws Exception {
        return getOrigin(null, null);
    }

    public Map<String, Object> getOrigin(String userKey, String ipKey) throws Exception {
        Instant now = Instant.now();
        CachedValue<Map<String, Object>> currentOrigin = cachedOrigin;
        if (currentOrigin != null && currentOrigin.expiresAt.isAfter(now)) {
            return currentOrigin.value;
        }
        if (configuredOriginId != null && !configuredOriginId.trim().isEmpty()) {
            Map<String, Object> origin = new LinkedHashMap<>();
            origin.put("id", configuredOriginId.trim());
            origin.put("label", "Bandung");
            cachedOrigin = new CachedValue<>(origin, now.plus(ORIGIN_TTL));
            return origin;
        }

        String originKey = "ORIGIN:" + normalizeQuery(originSearch).toLowerCase(Locale.ROOT);
        Map<String, Object> persistedOrigin = readMapFromDbCache(originKey, now);
        if (persistedOrigin != null && persistedOrigin.get("id") != null) {
            cachedOrigin = new CachedValue<>(persistedOrigin, now.plus(ORIGIN_TTL));
            return persistedOrigin;
        }

        List<Map<String, Object>> found = searchDestinations(originSearch, userKey, ipKey);
        if (found.isEmpty()) {
            throw new RuntimeException("Gagal menemukan ID asal Bandung di RajaOngkir.");
        }
        // Prefer Kota Bandung match if available
        Map<String, Object> best = found.stream()
                .filter(d -> String.valueOf(d.getOrDefault("city", "")).toLowerCase(Locale.ROOT).contains("bandung"))
                .findFirst()
                .orElse(found.get(0));
        cachedOrigin = new CachedValue<>(best, now.plus(ORIGIN_TTL));
        writeToDbCache(originKey, best, now.plus(ORIGIN_TTL));
        return best;
    }

    public Map<String, Object> resolveDestinationFromAddress(String rawAddress) throws Exception {
        return resolveDestinationFromAddress(rawAddress, null, null);
    }

    public Map<String, Object> resolveDestinationFromAddress(String rawAddress, String userKey, String ipKey) throws Exception {
        if (rawAddress == null || rawAddress.trim().isEmpty()) {
            return null;
        }
        String trimmed = rawAddress.trim();
        List<String> candidates = new ArrayList<>();

        // 1. 5-digit Indonesian postal code is the most accurate lookup
        Matcher zipMatcher = ZIP_PATTERN.matcher(trimmed);
        if (zipMatcher.find()) {
            candidates.add(zipMatcher.group(1));
        }

        // 2. Comma-separated chunks from right to left (usually city/district/province)
        String[] commaParts = trimmed.split(",");
        for (int i = commaParts.length - 1; i >= 0; i--) {
            String part = commaParts[i].trim()
                    .replaceAll("(?i)^(kota|kab\\.?|kabupaten|kec\\.?|kecamatan|prov\\.?|provinsi)\\s+", "")
                    .trim();
            if (part.length() >= 3 && !part.matches("(?i)^(jl\\.?|jalan|no\\.?|rt|rw|indonesia).*")) {
                candidates.add(part);
            }
        }

        // 3. Full address if short enough
        if (trimmed.length() <= 45) {
            candidates.add(trimmed);
        }

        // Deduplicate preserving order and cap lookup attempts to prevent 1-to-many amplification
        Set<String> tried = new LinkedHashSet<>(candidates);
        int attempts = 0;
        for (String candidate : tried) {
            if (attempts >= MAX_ADDRESS_CANDIDATES) {
                break;
            }
            attempts++;
            List<Map<String, Object>> matches = searchDestinations(candidate, userKey, ipKey);
            if (!matches.isEmpty()) {
                return matches.get(0);
            }
        }
        return null;
    }

    public Map<String, Object> calculateShipping(String destinationId, String destinationLabel, String destinationSearch, int weightGrams) throws Exception {
        return calculateShipping(destinationId, destinationLabel, destinationSearch, weightGrams, null, null);
    }

    public Map<String, Object> calculateShipping(
            String destinationId,
            String destinationLabel,
            String destinationSearch,
            int weightGrams,
            String userKey,
            String ipKey) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("RajaOngkir API key belum diatur.");
        }

        int safeWeight = normalizeWeightGrams(weightGrams);
        Map<String, Object> origin = getOrigin(userKey, ipKey);
        String originId = String.valueOf(origin.get("id"));

        Map<String, Object> destination = null;
        if (destinationId != null && !destinationId.trim().isEmpty()) {
            String cleanDestId = destinationId.trim();
            if (cleanDestId.length() > 32) {
                cleanDestId = cleanDestId.substring(0, 32);
            }
            destination = new LinkedHashMap<>();
            destination.put("id", cleanDestId);
            destination.put("label", destinationLabel != null && !destinationLabel.trim().isEmpty()
                    ? destinationLabel.trim()
                    : (destinationSearch != null ? destinationSearch.trim() : ""));
        } else if (destinationSearch != null && !destinationSearch.trim().isEmpty()) {
            destination = resolveDestinationFromAddress(destinationSearch, userKey, ipKey);
        }

        if (destination == null) {
            Map<String, Object> emptyResult = new LinkedHashMap<>();
            emptyResult.put("origin", origin);
            emptyResult.put("destination", null);
            emptyResult.put("weight", safeWeight);
            emptyResult.put("options", Collections.emptyList());
            emptyResult.put("message", "Kota/kecamatan tujuan tidak ditemukan otomatis. Silakan cari kecamatan/kota tujuan Anda.");
            return emptyResult;
        }

        String destId = String.valueOf(destination.get("id"));
        String couriers = defaultCouriers != null && !defaultCouriers.trim().isEmpty()
                ? defaultCouriers.trim()
                : "jne:jnt:sicepat:anteraja:pos";

        String cacheKey = "COST:" + originId + "|" + destId + "|" + safeWeight + "|" + couriers;
        List<Map<String, Object>> options = getListFromCache(costCache, cacheKey);
        if (options == null) {
            // Cache miss -> consume upstream quota before calling RajaOngkir
            if (rateLimiter != null) {
                rateLimiter.consumeUpstreamQuota(userKey, ipKey);
            }
            options = fetchDomesticCosts(originId, destId, safeWeight, couriers);
            Duration ttl = options.isEmpty()
                    ? DESTINATION_NEGATIVE_TTL
                    : Duration.ofHours(Math.max(1L, costCacheTtlHours));
            putListInCache(costCache, cacheKey, options, ttl);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("origin", origin);
        result.put("destination", destination);
        result.put("weight", safeWeight);
        result.put("options", options);
        return result;
    }

    protected HttpResponse<String> executeHttpRequest(HttpRequest request) throws Exception {
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private List<Map<String, Object>> fetchDomesticCosts(String originId, String destId, int weight, String couriers) throws Exception {
        String formBody = "origin=" + URLEncoder.encode(originId, StandardCharsets.UTF_8)
                + "&destination=" + URLEncoder.encode(destId, StandardCharsets.UTF_8)
                + "&weight=" + weight
                + "&courier=" + URLEncoder.encode(couriers, StandardCharsets.UTF_8);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/calculate/domestic-cost"))
                .timeout(Duration.ofSeconds(15))
                .header("key", apiKey.trim())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(formBody))
                .build();

        HttpResponse<String> response = executeHttpRequest(request);
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new RuntimeException(extractApiError(response.body(), "Gagal menghitung ongkos kirim (HTTP " + response.statusCode() + ")"));
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode dataNode = root.path("data");

        List<Map<String, Object>> options = new ArrayList<>();
        if (dataNode.isArray()) {
            for (JsonNode item : dataNode) {
                String code = nodeText(item.path("code")).toUpperCase(Locale.ROOT);
                String courierName = nodeText(item.path("name"));
                if (courierName.isEmpty()) courierName = code;

                // Handle nested format: data[].costs[]
                JsonNode nestedCosts = item.path("costs");
                if (nestedCosts.isArray()) {
                    for (JsonNode c : nestedCosts) {
                        addOptionIfValid(options, code, courierName,
                                nodeText(c.path("service")),
                                nodeText(c.path("description")),
                                c.path("cost").asDouble(0),
                                nodeText(c.path("etd")));
                    }
                } else {
                    // Handle Komerce flat format: data[] with service, description, cost, etd directly
                    addOptionIfValid(options, code, courierName,
                            nodeText(item.path("service")),
                            nodeText(item.path("description")),
                            item.path("cost").asDouble(0),
                            nodeText(item.path("etd")));
                }
            }
        }

        options.sort(Comparator.comparingDouble(o -> ((Number) o.get("cost")).doubleValue()));
        return options;
    }

    private List<Map<String, Object>> getListFromCache(
            Map<String, CachedValue<List<Map<String, Object>>>> memoryCache,
            String key) {
        Instant now = Instant.now();
        CachedValue<List<Map<String, Object>>> mem = memoryCache.get(key);
        if (mem != null) {
            if (mem.expiresAt.isAfter(now)) {
                return mem.value;
            }
            memoryCache.remove(key);
        }

        if (cacheRepository != null) {
            try {
                Optional<ShippingCacheEntry> dbEntry = cacheRepository.findById(key);
                if (dbEntry.isPresent() && dbEntry.get().getExpiresAt().isAfter(now)) {
                    List<Map<String, Object>> parsed = objectMapper.readValue(dbEntry.get().getPayloadJson(), LIST_OF_MAPS_TYPE);
                    memoryCache.put(key, new CachedValue<>(parsed, dbEntry.get().getExpiresAt()));
                    return parsed;
                }
            } catch (Exception ignored) {
                // Fall back gracefully if persistent cache read fails
            }
        }
        return null;
    }

    private void putListInCache(
            Map<String, CachedValue<List<Map<String, Object>>>> memoryCache,
            String key,
            List<Map<String, Object>> value,
            Duration ttl) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(ttl);
        memoryCache.put(key, new CachedValue<>(value, expiresAt));
        writeToDbCache(key, value, expiresAt);
    }

    private Map<String, Object> readMapFromDbCache(String key, Instant now) {
        if (cacheRepository == null) return null;
        try {
            Optional<ShippingCacheEntry> dbEntry = cacheRepository.findById(key);
            if (dbEntry.isPresent() && dbEntry.get().getExpiresAt().isAfter(now)) {
                return objectMapper.readValue(dbEntry.get().getPayloadJson(), MAP_TYPE);
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private void writeToDbCache(String key, Object value, Instant expiresAt) {
        if (cacheRepository == null || key.length() > 255) return;
        try {
            String json = objectMapper.writeValueAsString(value);
            cacheRepository.save(new ShippingCacheEntry(key, json, expiresAt, Instant.now()));
        } catch (Exception ignored) {
            // Persistent cache failure must never break shipping lookup
        }
    }

    private static <T> Map<String, CachedValue<T>> createBoundedLruMap() {
        return Collections.synchronizedMap(new LinkedHashMap<>(64, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CachedValue<T>> eldest) {
                return size() > MAX_MEMORY_CACHE_ENTRIES;
            }
        });
    }

    private void addOptionIfValid(List<Map<String, Object>> options, String code, String courierName,
                                  String service, String description, double cost, String etd) {
        if (cost <= 0) return;
        String cleanEtd = etd == null ? "" : etd.trim();
        if (!cleanEtd.isEmpty() && !cleanEtd.toLowerCase(Locale.ROOT).contains("hari") && !cleanEtd.toLowerCase(Locale.ROOT).contains("day")) {
            cleanEtd = cleanEtd + " hari";
        }
        String shortCourier = formatShortCourierName(code, courierName);
        String displayName = service != null && !service.isEmpty()
                ? shortCourier + " - " + service
                : shortCourier;

        Map<String, Object> opt = new LinkedHashMap<>();
        opt.put("code", code);
        opt.put("courierName", shortCourier);
        opt.put("fullCourierName", courierName);
        opt.put("service", service);
        opt.put("description", description);
        opt.put("cost", cost);
        opt.put("etd", cleanEtd);
        opt.put("displayName", displayName);
        options.add(opt);
    }

    private String formatShortCourierName(String code, String fullName) {
        if (code == null) return fullName;
        switch (code.toUpperCase(Locale.ROOT)) {
            case "JNE": return "JNE";
            case "JNT": return "J&T Express";
            case "SICEPAT": return "SiCepat";
            case "ANTERAJA": return "Anteraja";
            case "POS": return "Pos Indonesia";
            case "TIKI": return "TIKI";
            case "NINJA": return "Ninja Xpress";
            case "IDEXPRESS": return "ID Express";
            case "WAHANA": return "Wahana";
            case "LION": return "Lion Parcel";
            default: return fullName != null && !fullName.isEmpty() ? fullName : code;
        }
    }

    private String nodeText(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) return "";
        return node.isString() ? node.stringValue() : node.toString();
    }

    private String extractApiError(String body, String fallback) {
        try {
            JsonNode root = objectMapper.readTree(body);
            String msg = nodeText(root.path("meta").path("message"));
            if (!msg.isEmpty()) return msg;
            String err = nodeText(root.path("message"));
            if (!err.isEmpty()) return err;
        } catch (Exception ignored) {}
        return fallback;
    }

    private record CachedValue<T>(T value, Instant expiresAt) {}
}
