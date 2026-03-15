package com.example.demo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Загружает список городов России из внешнего JSON (russia-cities) и отдаёт подсказки для автодополнения.
 * Загрузка выполняется на сервере (без CORS), кэш в памяти.
 * GitHub raw отдаёт файл с Content-Type text/plain, поэтому запрашиваем тело как String и парсим вручную.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RussiaCitiesService {

    private static final String CITIES_JSON_URL =
            "https://raw.githubusercontent.com/arbaev/russia-cities/refs/heads/master/russia-cities.json";
    private static final int MAX_SUGGESTIONS = 40;

    @Qualifier("restTemplateLong")
    private final RestTemplate restTemplate;

    private final ObjectMapper objectMapper;

    /** Кэш: отсортированный список уникальных названий городов. */
    private volatile List<String> cityNames = null;

    /**
     * Возвращает список названий городов (загружает JSON при первом вызове, затем из кэша).
     */
    public List<String> getAllCityNames() {
        if (cityNames != null) {
            return cityNames;
        }
        synchronized (this) {
            if (cityNames != null) {
                return cityNames;
            }
            try {
                String url = CITIES_JSON_URL;
                // GitHub raw возвращает text/plain, не application/json — запрашиваем строку и парсим сами
                String body = restTemplate.getForObject(url, String.class);
                if (body == null || body.isBlank()) {
                    log.warn("Russia cities JSON: empty response");
                    cityNames = Collections.emptyList();
                    return cityNames;
                }
                JsonNode root = objectMapper.readTree(body);
                if (!root.isArray()) {
                    log.warn("Russia cities JSON: expected array, got {}", root.getNodeType());
                    cityNames = Collections.emptyList();
                    return cityNames;
                }
                Set<String> seen = new HashSet<>();
                List<String> list = new ArrayList<>();
                for (JsonNode item : root) {
                    JsonNode nameNode = item != null ? item.get("name") : null;
                    if (nameNode != null && nameNode.isTextual()) {
                        String name = nameNode.asText().trim();
                        if (!name.isEmpty() && seen.add(name)) {
                            list.add(name);
                        }
                    }
                }
                list.sort(String.CASE_INSENSITIVE_ORDER);
                cityNames = Collections.unmodifiableList(list);
                log.info("Russia cities loaded: {} names", cityNames.size());
            } catch (Exception e) {
                log.error("Failed to load russia-cities JSON from {}", CITIES_JSON_URL, e);
                cityNames = Collections.emptyList();
            }
            return cityNames;
        }
    }

    /**
     * Подсказки для автодополнения: при пустом q — первые MAX_SUGGESTIONS городов,
     * иначе — города, название которых начинается с введённой строки (по первой букве, затем по двум и т.д.), без учёта регистра.
     * Формат: список Map с ключом "city" (название города).
     */
    public List<Map<String, String>> getSuggestions(String q) {
        List<String> all = getAllCityNames();
        if (all.isEmpty()) {
            return Collections.emptyList();
        }
        String query = q != null ? q.trim().toLowerCase() : "";
        List<String> filtered;
        if (query.isEmpty()) {
            filtered = all.stream().limit(MAX_SUGGESTIONS).collect(Collectors.toList());
        } else {
            filtered = all.stream()
                    .filter(city -> city.toLowerCase().startsWith(query))
                    .limit(MAX_SUGGESTIONS)
                    .collect(Collectors.toList());
        }
        List<Map<String, String>> result = new ArrayList<>(filtered.size());
        for (String name : filtered) {
            Map<String, String> entry = new HashMap<>();
            entry.put("city", name);
            result.add(entry);
        }
        return result;
    }
}
