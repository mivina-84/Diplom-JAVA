package com.example.demo.service;

import com.example.demo.dto.request.HotelRequest;
import com.example.demo.dto.response.HotelResponse;
import com.example.demo.entity.Hotel;
import com.example.demo.entity.HotelPhoto;
import com.example.demo.entity.User;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.AmenityRepository;
import com.example.demo.repository.BookingRepository;
import com.example.demo.repository.HotelPhotoRepository;
import com.example.demo.repository.HotelRepository;
import com.example.demo.utils.HotelSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Сервис отелей: CRUD, поиск с фильтрами (город, цена, удобства и т.д.), маппинг в DTO и генерация тестовых данных.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class HotelService {

    private final HotelRepository hotelRepository;
    private final HotelPhotoRepository hotelPhotoRepository;
    private final BookingRepository bookingRepository;
    private final AmenityRepository amenityRepository;
    private final com.github.javafaker.Faker faker;

    /** Максимальная длина названия отеля (ограничение в БД и валидации). */
    private static final int HOTEL_NAME_MAX_LENGTH = 20;

    /**
     * Короткие названия для генерации (все ≤ 20 символов).
     * Варианты: фиксированный список, «Город + Отель», «Отель №N» — см. generateShortHotelName().
     */
    private static final String[] SHORT_HOTEL_NAMES = {
            "Гранд Отель", "Парк Отель", "Северный", "Отель Восток", "Центральный",
            "Морской Бриз", "Уют", "Звезда", "Альфа Отель", "Бета Отель",
            "Отель Парк", "Речной", "Солнечный", "Тихий Двор", "Отель Нева",
            "Восток", "Лотос", "Атлант", "Омега", "Отель Уют"
    };

    /** Возвращает страницу активных отелей в виде DTO. */
    @Transactional(readOnly = true)
    public Page<HotelResponse> getAllHotels(Pageable pageable) {
        Page<Hotel> hotelsPage = hotelRepository.findByIsActiveTrue(pageable);
        return hotelsPage.map(this::mapToResponse);
    }

    /** Возвращает отель по id в виде DTO. Выбрасывает ResourceNotFoundException, если не найден. */
    @Transactional(readOnly = true)
    public HotelResponse getHotelById(Long id) {
        Hotel hotel = getHotelEntityById(id);
        return mapToResponse(hotel);
    }

    /** Создаёт новый отель из запроса и возвращает его DTO. */
    @Transactional
    public HotelResponse createHotel(HotelRequest request) {
        Hotel hotel = new Hotel();
        updateHotelFromRequest(hotel, request);
        Hotel savedHotel = hotelRepository.save(hotel);
        return mapToResponse(savedHotel);
    }

    /** Обновляет отель по id из запроса и возвращает обновлённый DTO. */
    @Transactional
    public HotelResponse updateHotel(Long id, HotelRequest request) {
        Hotel hotel = getHotelEntityById(id);
        updateHotelFromRequest(hotel, request);
        Hotel updatedHotel = hotelRepository.save(hotel);
        return mapToResponse(updatedHotel);
    }

    /** Физическое удаление отеля из БД: сначала удаляются все бронирования этого отеля, затем отель (фото удаляются по cascade). */
    @Transactional
    public void deleteHotel(Long id) {
        Hotel hotel = getHotelEntityById(id);
        log.info("Физическое удаление отеля из БД: id={}, name={}", hotel.getId(), hotel.getName());
        bookingRepository.deleteByHotelId(id);
        hotelRepository.delete(hotel);
        hotelRepository.flush();
        log.info("Отель и связанные бронирования удалены: id={}", id);
    }

    /** Поиск отелей по фильтрам (город, страна, рейтинг, цена, даты, гости, удобства) с пагинацией. */
    @Transactional(readOnly = true)
    public Page<HotelResponse> searchHotels(
            String query,
            String city,
            String country,
            Integer minRating,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            LocalDate checkIn,
            LocalDate checkOut,
            Integer guests,
            Boolean petsAllowed,
            Boolean parking,
            Boolean spa,
            Boolean freeCancellation,
            Integer minYearBuilt,
            Pageable pageable
    ) {
        //только активные отели
        Specification<Hotel> spec = HotelSpecification.isActive();

        if (query != null && query.trim().isEmpty()) {
            query = null;
        }
        if (city != null && city.trim().isEmpty()) {
            city = null;
        }
        if (country != null && country.trim().isEmpty()) {
            country = null;
        }

        if (query != null && !query.isEmpty()) {
            spec = spec.and(HotelSpecification.hasNameOrCity(query));
        }

        if (city != null && !city.isEmpty()) {
            spec = spec.and(HotelSpecification.hasCity(city));
        }

        if (country != null && !country.isEmpty()) {
            spec = spec.and(HotelSpecification.hasCountry(country));
        }

        if (minRating != null) {
            spec = spec.and(HotelSpecification.hasMinRating(minRating));
        }

        if (minPrice != null && maxPrice != null) {
            spec = spec.and(HotelSpecification.hasPriceRange(minPrice, maxPrice));
        }

        if (guests != null && guests > 0) {
            spec = spec.and(HotelSpecification.hasCapacity(guests));
        }

        if (Boolean.TRUE.equals(petsAllowed)) {
            spec = spec.and(HotelSpecification.petsAllowed());
        }

        if (Boolean.TRUE.equals(parking)) {
            spec = spec.and(HotelSpecification.parkingAvailable());
        }

        if (Boolean.TRUE.equals(spa)) {
            spec = spec.and(HotelSpecification.hasSpa());
        }

        if (Boolean.TRUE.equals(freeCancellation)) {
            spec = spec.and(HotelSpecification.hasFreeCancellation());
        }

        if (minYearBuilt != null) {
            spec = spec.and(HotelSpecification.hasMinYearBuilt(minYearBuilt));
        }

        Page<Hotel> hotelsPage = hotelRepository.findAll(spec, pageable);
        return hotelsPage.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<String> getAllCities() {
        return hotelRepository.findAllCities();
    }

    @Transactional(readOnly = true)
    public List<String> getAllCountries() {
        return hotelRepository.findAllCountries();
    }

    @Transactional(readOnly = true)
    public List<Hotel> getAllActiveHotels() {
        return hotelRepository.findByIsActiveTrue();
    }

    @Transactional(readOnly = true)
    public Page<Hotel> getAllActiveHotels(Pageable pageable) {
        return hotelRepository.findByIsActiveTrue(pageable);
    }

    /** Общее количество отелей в БД (без учёта фильтров). */
    @Transactional(readOnly = true)
    public long countAllHotels() {
        return hotelRepository.count();
    }

    /**
     * Поиск отелей для административного списка по названию, городу, адресу и активности.
     * activeFilter:
     *  - null  -> все отели
     *  - true  -> только активные
     *  - false -> только неактивные
     */
    @Transactional(readOnly = true)
    public Page<Hotel> searchHotelsForAdmin(String name,
                                            String city,
                                            String address,
                                            Boolean activeFilter,
                                            Pageable pageable) {
        Specification<Hotel> spec = Specification.where(null);

        if (name != null && !name.trim().isEmpty()) {
            spec = spec.and(HotelSpecification.hasNameLike(name.trim()));
        }
        if (city != null && !city.trim().isEmpty()) {
            spec = spec.and(HotelSpecification.hasCity(city.trim()));
        }
        if (address != null && !address.trim().isEmpty()) {
            spec = spec.and(HotelSpecification.hasAddressLike(address.trim()));
        }
        if (activeFilter != null) {
            if (Boolean.TRUE.equals(activeFilter)) {
                spec = spec.and(HotelSpecification.isActive());
            } else {
                spec = spec.and(HotelSpecification.isInactive());
            }
        }
        return hotelRepository.findAll(spec, pageable);
    }

    @Transactional(readOnly = true)
    public Hotel getHotelEntityById(Long id) {
        return hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Отель не найден с id: " + id
                ));
    }

    @Transactional
    public void activateHotel(Long id) {
        Hotel hotel = getHotelEntityById(id);
        hotel.setActive(true);
        hotelRepository.save(hotel);
    }

    @Transactional
    public void deactivateHotel(Long id) {
        Hotel hotel = getHotelEntityById(id);
        hotel.setActive(false);
        hotelRepository.save(hotel);
    }

    @Transactional
    public Hotel createHotel(Hotel hotel, User owner, Set<Long> amenityIds, List<String> photoUrls) {
        hotel.setActive(true);
        if (owner != null) {
            hotel.setOwner(owner);
        }

        if (hotel.getPhone() == null || hotel.getPhone().isEmpty()) {
            hotel.setPhone(hotel.getContactPhone());
        }
        
        if (amenityIds != null && !amenityIds.isEmpty()) {
            List<String> amenityNames = amenityIds.stream()
                    .map(id -> amenityRepository.findById(id))
                    .filter(Optional::isPresent)
                    .map(opt -> opt.get().getName())
                    .collect(Collectors.toList());
            hotel.setAmenities(amenityNames);
        }
        
        // Сохранение отеля перед добавлением фото
        Hotel savedHotel = hotelRepository.save(hotel);
        
        // Обработка фото
        if (photoUrls != null && !photoUrls.isEmpty()) {
            List<HotelPhoto> photos = new ArrayList<>();
            for (int i = 0; i < photoUrls.size(); i++) {
                String url = photoUrls.get(i);
                if (url != null && !url.trim().isEmpty()) {
                    HotelPhoto photo = new HotelPhoto(savedHotel, url);
                    photo.setIsPrimary(i == 0); 
                    photo.setDisplayOrder(i);
                    photos.add(photo);
                }
            }
            if (!photos.isEmpty()) {
                hotelPhotoRepository.saveAll(photos);
                // Устанавливаем первое фото как mainImageUrl
                savedHotel.setMainImageUrl(photos.get(0).getUrl());
                savedHotel = hotelRepository.save(savedHotel);
            }
        }
        
        return savedHotel;
    }

    @Transactional
    public Hotel updateHotel(Long id, Hotel updatedHotel, Set<Long> amenityIds) {
        Hotel hotel = getHotelEntityById(id);
        hotel.setName(updatedHotel.getName());
        hotel.setDescription(updatedHotel.getDescription());
        hotel.setAddress(updatedHotel.getAddress());
        hotel.setCity(updatedHotel.getCity());
        hotel.setCountry(updatedHotel.getCountry());
        hotel.setStarRating(updatedHotel.getStarRating());
        hotel.setContactEmail(updatedHotel.getContactEmail());
        hotel.setContactPhone(updatedHotel.getContactPhone());
        if (updatedHotel.getPhone() != null && !updatedHotel.getPhone().isEmpty()) {
            hotel.setPhone(updatedHotel.getPhone());
        } else {
            hotel.setPhone(updatedHotel.getContactPhone());
        }
        hotel.setMainImageUrl(updatedHotel.getMainImageUrl());
        hotel.setActive(updatedHotel.isActive());
        
        if (amenityIds != null) {
            if (amenityIds.isEmpty()) {
                hotel.setAmenities(new ArrayList<>());
            } else {
                List<String> amenityNames = amenityIds.stream()
                        .map(amenityId -> amenityRepository.findById(amenityId))
                        .filter(Optional::isPresent)
                        .map(opt -> opt.get().getName())
                        .collect(Collectors.toList());
                hotel.setAmenities(amenityNames);
            }
        }
        
        return hotelRepository.save(hotel);
    }


    private void updateHotelFromRequest(Hotel hotel, HotelRequest request) {
        hotel.setName(request.getName());
        hotel.setDescription(request.getDescription());
        hotel.setAddress(request.getAddress());
        hotel.setCity(request.getCity());
        hotel.setCountry(request.getCountry());
        hotel.setStarRating(request.getStarRating());
        hotel.setAmenities(request.getAmenities());
        hotel.setContactEmail(request.getContactEmail());
        hotel.setContactPhone(request.getContactPhone());
    }

    private HotelResponse mapToResponse(Hotel hotel) {
        HotelResponse response = new HotelResponse();
        response.setId(hotel.getId());
        response.setName(hotel.getName());
        response.setDescription(hotel.getDescription());
        response.setAddress(hotel.getAddress());
        response.setCity(hotel.getCity());
        response.setCountry(hotel.getCountry());
        response.setStarRating(hotel.getStarRating());
        response.setAmenities(hotel.getAmenities());
        response.setContactEmail(hotel.getContactEmail());
        response.setContactPhone(hotel.getContactPhone());
        response.setMainImageUrl(hotel.getMainImageUrl());
        response.setActive(hotel.isActive());
        response.setCreatedAt(hotel.getCreatedAt());

        long totalRooms = 0;
        if (hotel.getRoomsCount() != null) {
            totalRooms = hotel.getRoomsCount();
        }
        if (totalRooms == 0) {
            int sumTypes = 0;
            if (hotel.getRoomsType1() != null) sumTypes += hotel.getRoomsType1();
            if (hotel.getRoomsType2() != null) sumTypes += hotel.getRoomsType2();
            if (hotel.getRoomsType3() != null) sumTypes += hotel.getRoomsType3();
            if (hotel.getRoomsLux() != null) sumTypes += hotel.getRoomsLux();
            totalRooms = sumTypes;
        }

        response.setTotalRooms(totalRooms);

        response.setPrice(hotel.getPrice());

        return response;
    }

    /**
     * Генерирует название отеля длиной не более {@value #HOTEL_NAME_MAX_LENGTH} символов.
     * Варианты: случайное из списка коротких названий, «Город Отель» (обрезано), «Отель №N».
     */
    private String generateShortHotelName(String city) {
        int strategy = ThreadLocalRandom.current().nextInt(0, 3);
        if (strategy == 0) {
            return SHORT_HOTEL_NAMES[ThreadLocalRandom.current().nextInt(SHORT_HOTEL_NAMES.length)];
        }
        if (strategy == 1 && city != null && !city.isBlank()) {
            String suffix = " Отель";
            String c = city.trim();
            if (c.length() + suffix.length() <= HOTEL_NAME_MAX_LENGTH) return c + suffix;
            return c.substring(0, HOTEL_NAME_MAX_LENGTH - suffix.length()) + suffix;
        }
        return "Отель №" + (100 + ThreadLocalRandom.current().nextInt(900));
    }

    /**
     * Генерация нескольких тестовых отелей с номерами и фото
     */
    @Transactional
    public void generateSampleHotels(int count) {
        log.info("=== НАЧАЛО generateSampleHotels: count={} ===", count);
        
        int successCount = 0;
        int errorCount = 0;
        
        for (int i = 0; i < count; i++) {
            try {
                Hotel hotel = new Hotel();
            
            // Генерация данных через Faker
            hotel.setCity(faker.address().city());
            hotel.setName(generateShortHotelName(hotel.getCity()));
            hotel.setDescription("Современный отель для комфортного отдыха. " + faker.lorem().sentence(8));
            hotel.setAddress(faker.address().streetAddress());
            hotel.setCountry("Россия");
            hotel.setStarRating(3 + faker.random().nextInt(0, 2));
            hotel.setContactEmail(faker.internet().emailAddress());
            String phone = faker.phoneNumber().phoneNumber();
            hotel.setContactPhone(phone);
            hotel.setPhone(phone);
            
            // Общие поля (генерируем всегда)
            hotel.setYearBuilt(1980 + faker.random().nextInt(0, 40));
            hotel.setPetsAllowed(faker.bool().bool());
            hotel.setParkingAvailable(faker.bool().bool());
            hotel.setHasSpa(faker.bool().bool());
            hotel.setFreeCancellation(faker.bool().bool());
            hotel.setRoomsType1(faker.random().nextInt(5, 20));
            hotel.setRoomsType2(faker.random().nextInt(5, 20));
            hotel.setRoomsType3(faker.random().nextInt(0, 10));
            hotel.setRoomsLux(faker.random().nextInt(0, 5));
            
            // Базовая цена отеля (примерно как минимальная цена номера)
            hotel.setPrice(java.math.BigDecimal.valueOf(
                    faker.number().numberBetween(2500, 8000)
            ));
            
            // Агрегированное поле roomsCount в БД (колонка rooms, NOT NULL) - сумма по типам
            int sumTypes = 0;
            if (hotel.getRoomsType1() != null) sumTypes += hotel.getRoomsType1();
            if (hotel.getRoomsType2() != null) sumTypes += hotel.getRoomsType2();
            if (hotel.getRoomsType3() != null) sumTypes += hotel.getRoomsType3();
            if (hotel.getRoomsLux()  != null) sumTypes += hotel.getRoomsLux();
            hotel.setRoomsCount(sumTypes);
            hotel.setActive(true);

            // Простейшие amenities (используем изменяемый список, а не Arrays.asList)
            java.util.List<String> amenities = new java.util.ArrayList<>();
            amenities.add("Wi-Fi");
            amenities.add("Завтрак включён");
            amenities.add("Парковка");
            hotel.setAmenities(amenities);

            Hotel saved = hotelRepository.save(hotel);

            // Используем статические изображения из /img/hotels/ с случайным выбором
            List<String> availablePhotos = new java.util.ArrayList<>();
            availablePhotos.add("/img/hotels/1.jpg");
            availablePhotos.add("/img/hotels/2.jpg");
            availablePhotos.add("/img/hotels/3.jpg");
            availablePhotos.add("/img/hotels/4.jpg");
            availablePhotos.add("/img/hotels/5.jpg");
            availablePhotos.add("/img/hotels/6.jpg");
            availablePhotos.add("/img/hotels/7.jpg");
            availablePhotos.add("/img/hotels/8.jpg");
            availablePhotos.add("/img/hotels/9.jpg");
            availablePhotos.add("/img/hotels/10.jpg");
            availablePhotos.add("/img/hotels/11.jpg");
            availablePhotos.add("/img/hotels/12.jpg");
            availablePhotos.add("/img/hotels/13.jpg");
            
            // Перемешиваем список для случайного порядка
            java.util.Collections.shuffle(availablePhotos, new java.util.Random());
            
            // Выбираем случайное количество фотографий для отеля (от 2 до 13)
            int maxPhotos = Math.min(availablePhotos.size(), 13);
            int minPhotos = Math.min(2, maxPhotos);
            int photosCount = faker.random().nextInt(minPhotos, maxPhotos + 1);
            
            // Создаем новый список из выбранных фотографий 
            List<String> selectedPhotos = new java.util.ArrayList<>();
            for (int j = 0; j < photosCount && j < availablePhotos.size(); j++) {
                selectedPhotos.add(availablePhotos.get(j));
            }
            
            log.info("Выбрано {} случайных фотографий для отеля {}", selectedPhotos.size(), saved.getName());
            
            // Сохраняем фотографии
            int savedPhotosCount = 0;
            String firstPhotoUrl = null;
            for (int p = 0; p < selectedPhotos.size(); p++) {
                String photoUrl = selectedPhotos.get(p);
                if (photoUrl != null && !photoUrl.trim().isEmpty()) {
                    try {
                        HotelPhoto photo = new HotelPhoto(saved, photoUrl);
                        photo.setIsPrimary(p == 0);
                        photo.setDisplayOrder(p);
                        hotelPhotoRepository.save(photo);
                        savedPhotosCount++;
                        
                        if (p == 0) {
                            firstPhotoUrl = photoUrl;
                        }
                        log.debug("Сохранена фотография #{} для отеля {}: {}", p + 1, saved.getName(), photoUrl);
                    } catch (Exception e) {
                        log.error("Ошибка при сохранении фотографии #{} для отеля {}: {}", 
                                p + 1, saved.getName(), e.getMessage(), e);
                    }
                }
            }
            
            // Устанавливаем главное изображение, если есть хотя бы одно фото
            if (firstPhotoUrl != null && saved != null) {
                try {
                    saved.setMainImageUrl(firstPhotoUrl);
                    saved = hotelRepository.save(saved);
                } catch (Exception e) {
                    log.error("Ошибка при установке главного изображения для отеля {}: {}", 
                            saved.getName(), e.getMessage(), e);
                }
            }
            
            log.info("Сохранено {} фотографий для отеля {}", savedPhotosCount, saved != null ? saved.getName() : "unknown");

                
            successCount++;
                log.info("Успешно создан отель #{}: {}", i + 1, saved.getName());
            } catch (Exception e) {
                errorCount++;
                log.error("Ошибка при создании отеля #{}: {}", i + 1, e.getMessage(), e);
                // Продолжаем создание остальных отелей
            }
        }
        log.info("=== ЗАВЕРШЕНИЕ generateSampleHotels: успешно={}, ошибок={} ===", successCount, errorCount);
        
        if (errorCount > 0) {
            throw new RuntimeException("При генерации отелей произошло " + errorCount + " ошибок из " + count + " попыток. Успешно создано: " + successCount);
        }
    }
}
