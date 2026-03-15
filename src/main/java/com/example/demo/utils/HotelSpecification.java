package com.example.demo.utils;

import com.example.demo.entity.Hotel;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA Specification для динамического поиска отелей: по имени/городу, городу, стране, рейтингу, цене, удобствам, активности и т.д.
 */
public class HotelSpecification {

    /** Условие: имя или город отеля содержат подстроку query (без учёта регистра). */
    public static Specification<Hotel> hasNameOrCity(String query) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            if (query == null || query.isEmpty()) {
                return criteriaBuilder.conjunction();
            }
            String pattern = "%" + query.toLowerCase() + "%";
            return criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("city")), pattern)
            );
        };
    }

    /** Условие: город отеля равен заданному. */
    public static Specification<Hotel> hasCity(String city) {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("city"), city);
    }

    /** Условие: имя отеля содержит подстроку (без учёта регистра). */
    public static Specification<Hotel> hasNameLike(String name) {
        return (root, query, cb) -> {
            if (name == null || name.isEmpty()) {
                return cb.conjunction();
            }
            String pattern = "%" + name.toLowerCase() + "%";
            return cb.like(cb.lower(root.get("name")), pattern);
        };
    }

    /** Условие: адрес содержит подстроку (без учёта регистра). */
    public static Specification<Hotel> hasAddressLike(String address) {
        return (root, query, cb) -> {
            if (address == null || address.isEmpty()) {
                return cb.conjunction();
            }
            String pattern = "%" + address.toLowerCase() + "%";
            return cb.like(cb.lower(root.get("address")), pattern);
        };
    }

    /** Условие: страна равна заданной. */
    public static Specification<Hotel> hasCountry(String country) {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("country"), country);
    }

    /** Условие: звёздность не меньше minRating. */
    public static Specification<Hotel> hasMinRating(Integer minRating) {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.greaterThanOrEqualTo(root.get("starRating"), minRating);
    }

    /** Условие: разрешены животные. */
    public static Specification<Hotel> petsAllowed() {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.isTrue(root.get("petsAllowed"));
    }

    /** Условие: есть парковка. */
    public static Specification<Hotel> parkingAvailable() {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.isTrue(root.get("parkingAvailable"));
    }

    /** Условие: есть SPA. */
    public static Specification<Hotel> hasSpa() {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.isTrue(root.get("hasSpa"));
    }

    /** Условие: бесплатная отмена. */
    public static Specification<Hotel> hasFreeCancellation() {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.isTrue(root.get("freeCancellation"));
    }

    /** Условие: год постройки не меньше minYear. */
    public static Specification<Hotel> hasMinYearBuilt(Integer minYear) {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.greaterThanOrEqualTo(root.get("yearBuilt"), minYear);
    }

    /** Условие: цена в диапазоне [minPrice, maxPrice] (null означает без границы). */
    public static Specification<Hotel> hasPriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            if (minPrice == null && maxPrice == null) {
                return criteriaBuilder.conjunction();
            }
            if (minPrice != null && maxPrice != null) {
                return criteriaBuilder.between(
                        root.get("price"), minPrice, maxPrice
                );
            }
            if (minPrice != null) {
                return criteriaBuilder.greaterThanOrEqualTo(
                        root.get("price"), minPrice
                );
            }
            return criteriaBuilder.lessThanOrEqualTo(
                    root.get("price"), maxPrice
            );
        };
    }

    /** Условие: количество номеров (roomsCount) не меньше guests. */
    public static Specification<Hotel> hasCapacity(Integer guests) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            if (guests == null) {
                return criteriaBuilder.conjunction();
            }
            // Используем roomsCount для проверки вместимости отеля
            return criteriaBuilder.greaterThanOrEqualTo(
                    root.get("roomsCount"), guests
            );
        };
    }

    /** Условие: отель активен (isActive = true). */
    public static Specification<Hotel> isActive() {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.isTrue(root.get("isActive"));
    }

    /** Условие: отель неактивен (isActive = false). */
    public static Specification<Hotel> isInactive() {
        return (root, criteriaQuery, criteriaBuilder) ->
                criteriaBuilder.isFalse(root.get("isActive"));
    }

    /** Объединяет список спецификаций: AND от первой (остальные не используются в текущей реализации). */
    public static Specification<Hotel> combine(List<Specification<Hotel>> specs) {
        return Specification.where(specs.get(0));
    }
}
