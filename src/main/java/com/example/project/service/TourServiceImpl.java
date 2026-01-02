package com.example.project.service;

import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.entity.Tour;
import com.example.project.entity.TourCacheModel;
import com.example.project.enums.*;
import com.example.project.event.AuthEvent;
import com.example.project.event.LogEvent;
import com.example.project.event.TourBookingEvent;
import com.example.project.exceptions.TourNotFoundException;
import com.example.project.exceptions.UnknownUserException;
import com.example.project.interfaces.TourService;
import com.example.project.mapper.TourMapper;
import com.example.project.repository.TourRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import jakarta.persistence.criteria.Predicate;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;


@Slf4j
@Service
@RequiredArgsConstructor
public class TourServiceImpl implements TourService {

    private final TourRepository tourRepository;
    private final TourMapper tourMapper;
    private final RabbitTemplate rabbitTemplate;
    private final LogRabbitMsgServiceImpl logRabbitMsgService;

    @Override
    public List<TourDto> getAllTours() {
        log.info("Попытка получить все туры");
        List<TourDto> tours = tourRepository.findAll()
                .stream()
                .map(tourMapper::toDto)
                .collect(Collectors.toList());
        log.info("✅ Успешно получено {} туров", tours.size());
        return tours;
    }

    @Override
    public TourDto getTourById(UUID id) {
        log.info("Попытка получить тур по ID: {}", id);
        Tour tour = tourRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Тур с ID: {} не найден", id);
                    return new TourNotFoundException("Тур с ID: " + id + " не найден.");
                });

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username;
        if (auth != null) {
            username = auth.getName();
        } else {
            throw new UnknownUserException("Authentication is null");
        }
        String email = extractEmailFromAuth(auth);


        AuthEvent event = new AuthEvent();
        event.setId(tour.getId());
        event.setUsername(username);
        event.setEmail(email);
        event.setTourId(tour.getId());
        event.setTourName(tour.getName());
        event.setActionType(UserActionType.GETBYID);


        LogEvent logEvent = new LogEvent();
        logEvent.setId(UUID.randomUUID());
        logEvent.setEventType(EventType.READ_EVENT);
        logEvent.setUserId(username);
        logEvent.setServiceType(ServiceType.TOUR_SERVICE);
        logEvent.setDetails("User " + username + " retrieved tour ID " + tour.getId());


        logRabbitMsgService.sendLogEvent(logEvent);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.getbyid", event);
        rabbitTemplate.convertAndSend("home.exchange", "home.tour.getbyid", event);

        log.info("✅ Успешно получен тур: ID={}, Name={}", id, tour.getName());
        return tourMapper.toDto(tour);
    }

    @Override
    public TourDto createTour(TourDto tourDto) {
        log.info("Попытка создать новый тур: Name={}", tourDto.getName());

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : "Unknown";
        String email = extractEmailFromAuth(auth);

        Tour tour = tourMapper.toEntity(tourDto);
        Tour saved = tourRepository.save(tour);

        AuthEvent event = new AuthEvent();
        event.setId(saved.getId());
        event.setUsername(username);
        event.setEmail(email);
        event.setTourId(saved.getId());
        event.setTourName(saved.getName());
        event.setActionType(UserActionType.CREATED);

        LogEvent logEvent = new LogEvent();
        logEvent.setId(UUID.randomUUID());
        logEvent.setEventType(EventType.CREATE_EVENT);
        logEvent.setUserId(username);
        logEvent.setServiceType(ServiceType.TOUR_SERVICE);
        logEvent.setDetails("User " + username + " created tour with ID " + saved.getId());

        logRabbitMsgService.sendLogEvent(logEvent);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.created", event);
        rabbitTemplate.convertAndSend("home.exchange", "home.tour.created", event);

        TourCacheModel cacheModel = mapToCacheModel(saved);
        TourBookingEvent bookingEvent = TourBookingEvent.builder()
                .tour(cacheModel)
                .actionType("CREATED")
                .username(username)
                .userId(UUID.fromString("00000000-0000-0000-0000-000000000000"))
                .email(email)
                .build();

        rabbitTemplate.convertAndSend("home.exchange", "home.tour.created", bookingEvent);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.created", bookingEvent);

        log.info("✅ Тур успешно создан: ID={}, Name={}, Creator={}",
                saved.getId(), saved.getName(), username);
        return tourMapper.toDto(saved);
    }


    @Override
    public TourDto updateTour(UUID id, TourDto tourDto) {
        log.info("Попытка обновить тур ID: {}, New Name={}", id, tourDto.getName());
        Tour existing = tourRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("Обновление отклонено: Тур с ID: {} не найден", id);
                    return new TourNotFoundException("Тур с ID: " + id + " не найден для обновления.");
                });

        existing.setName(tourDto.getName());
        existing.setDescription(tourDto.getDescription());
        existing.setPrice(tourDto.getPrice());
        if (tourDto.getTourType() != null) {
            existing.setTourType(
                    tourMapper.stringToTourType(tourDto.getTourType())
            );
        }

        if (tourDto.getTransferType() != null) {
            existing.setTransferType(
                    tourMapper.stringToTransferType(tourDto.getTransferType())
            );
        }

        if (tourDto.getHotelType() != null) {
            existing.setHotelType(
                    tourMapper.stringToHotelType(tourDto.getHotelType())
            );
        }
        
        existing.setNewTour(tourDto.isNewTour());
        existing.setHotTour(tourDto.isHotTour());
        existing.setDepartureDate(tourDto.getDepartureDate());
        existing.setReturnDate(tourDto.getReturnDate());
        existing.setDepartureCity(tourDto.getDepartureCity());
        existing.setArrivalCity(tourDto.getArrivalCity());
        existing.setImageUrl(tourDto.getImageUrl());

        Tour updated = tourRepository.save(existing);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username;
        if (auth != null) {
            username = auth.getName();
        } else {
            throw new UnknownUserException("Authentication is null");
        }
        String email = extractEmailFromAuth(auth);

        AuthEvent event = new AuthEvent();
        event.setId(updated.getId());
        event.setUsername(username);
        event.setEmail(email);
        event.setTourId(updated.getId());
        event.setTourName(updated.getName());
        event.setActionType(UserActionType.UPDATED);

        LogEvent logEvent = new LogEvent();
        logEvent.setId(UUID.randomUUID());
        logEvent.setEventType(EventType.UPDATE_EVENT);
        logEvent.setUserId(username);
        logEvent.setServiceType(ServiceType.TOUR_SERVICE);
        logEvent.setDetails("User " + username + " updated tour with ID " + updated.getId());

        logRabbitMsgService.sendLogEvent(logEvent);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.updated", event);
        rabbitTemplate.convertAndSend("home.exchange", "home.tour.updated", event);

        TourCacheModel cacheModel = mapToCacheModel(updated);
        TourBookingEvent bookingEvent = TourBookingEvent.builder()
                .tour(cacheModel)
                .actionType("UPDATED")
                .username(username)
                .userId(UUID.fromString("00000000-0000-0000-0000-000000000000"))
                .email(email)
                .build();

        rabbitTemplate.convertAndSend("home.exchange", "home.tour.updated", bookingEvent);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.updated", bookingEvent);

        log.info("✅ Тур успешно обновлен: ID={}, Name={}, Price={}",
                updated.getId(), updated.getName(), updated.getPrice());

        return tourMapper.toDto(updated);
    }

    @Override
    public void deleteTour(UUID id) {
        log.info("Попытка удалить тур ID: {}", id);

        Tour tour = tourRepository.findById(id)
                .orElseThrow(() -> new TourNotFoundException("Тур с ID: " + id + " не найден"));

        tourRepository.deleteById(id);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : "Unknown";
        String email = extractEmailFromAuth(auth);

        AuthEvent event = new AuthEvent();
        event.setId(UUID.randomUUID());
        event.setUsername(username);
        event.setEmail(email);
        event.setTourId(tour.getId());
        event.setTourName(tour.getName());
        event.setActionType(UserActionType.DELETED);

        LogEvent logEvent = new LogEvent();
        logEvent.setId(UUID.randomUUID());
        logEvent.setEventType(EventType.DELETE_EVENT);
        logEvent.setUserId(username);
        logEvent.setServiceType(ServiceType.TOUR_SERVICE);
        logEvent.setDetails("User " + username + " deleted tour ID " + tour.getId());

        logRabbitMsgService.sendLogEvent(logEvent);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.deleted", event);
        rabbitTemplate.convertAndSend("home.exchange", "home.tour.deleted", event);

        TourCacheModel cacheModel = mapToCacheModel(tour);
        TourBookingEvent bookingEvent = TourBookingEvent.builder()
                .tour(cacheModel)
                .actionType("DELETED")
                .username(username)
                .userId(UUID.fromString("00000000-0000-0000-0000-000000000000"))
                .email(email)
                .build();

        rabbitTemplate.convertAndSend("home.exchange", "home.tour.deleted", bookingEvent);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.deleted", bookingEvent);

        log.info("📨 Отправлено событие об удалении тура в RabbitMQ: User={}, TourID={}, Name={}",
                username, tour.getId(), tour.getName());
    }



    @Override
    public Page<TourDto> searchTours(String type,
                                     String transferType,
                                     String hotelType,
                                     BigDecimal minPrice,
                                     BigDecimal maxPrice,
                                     String search,
                                     String sort,
                                     int page,
                                     int size) {
        log.info("Попытка поиска туров: Type={}, Price range={}-{}$, Search='{}', Page={}/{}",
                type, minPrice, maxPrice, search, page, size);

        Sort sortObj = getSortObject(sort);
        Pageable pageable = PageRequest.of(page, size, sortObj);
        Specification<Tour> spec = createSpecification(type, transferType, hotelType, minPrice, maxPrice, search);

        Page<Tour> toursPage = tourRepository.findAll(spec, pageable);


        log.info("✅ Поиск завершен. Найдено {} туров, всего элементов: {}",
                toursPage.getNumberOfElements(), toursPage.getTotalElements());
        return toursPage.map(tourMapper::toDto);
    }

    @Override
    public List<TourDto> getHotTours() {
        log.info("Попытка получить 'горячие' туры");
        List<TourDto> hotTours = tourRepository.findByHotTourTrue()
                .stream()
                .map(tourMapper::toDto)
                .collect(Collectors.toList());
        log.info("✅ Получено {} 'горячих' туров", hotTours.size());
        return hotTours;
    }

    @Override
    public Page<TourDto> getFilteredTours(int page, int size, String sort, FilterDto filterDto) {

        Sort sortObj = getSort(sort);
        Pageable pageable = PageRequest.of(page, size, sortObj);

        Specification<Tour> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (filterDto.getSearch() != null && !filterDto.getSearch().isBlank()) {
                String like = "%" + filterDto.getSearch().toLowerCase() + "%";
                predicates.add(cb.like(cb.lower(root.get("name")), like));
            }

            if (filterDto.getType() != null && !filterDto.getType().isBlank()) {
                predicates.add(cb.equal(
                        root.get("tourType"),
                        TourType.valueOf(filterDto.getType())
                ));
            }

            if (filterDto.getTransferType() != null && !filterDto.getTransferType().isBlank()) {
                predicates.add(cb.equal(
                        root.get("transferType"),
                        TransferType.valueOf(filterDto.getTransferType())
                ));
            }

            if (filterDto.getHotelType() != null && !filterDto.getHotelType().isBlank()) {
                predicates.add(cb.equal(
                        root.get("hotelType"),
                        HotelType.valueOf(filterDto.getHotelType())
                ));
            }

            if (filterDto.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), filterDto.getMinPrice()));
            }

            if (filterDto.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), filterDto.getMaxPrice()));
            }

            if (filterDto.getDepartureCity() != null && !filterDto.getDepartureCity().isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("departureCity")),
                        filterDto.getDepartureCity().toLowerCase()
                ));
            }

            if (filterDto.getArrivalCity() != null && !filterDto.getArrivalCity().isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("arrivalCity")),
                        filterDto.getArrivalCity().toLowerCase()
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Tour> pageResult = tourRepository.findAll(spec, pageable);
        return pageResult.map(tourMapper::toDto);
    }


    public Sort getSortObject(String sort) {
        log.debug("Определение объекта Sort для параметра: {}", sort);
        if (sort == null || sort.isBlank()) {
            sort = "hot";
        }

        return switch (sort.toLowerCase()) {
            case "price_asc", "priceasc" -> Sort.by("price").ascending();
            case "price_desc", "pricedesc" -> Sort.by("price").descending();
            case "date_asc", "dateasc" -> Sort.by("departureDate").ascending();
            case "date_desc", "datedesc" -> Sort.by("departureDate").descending();
            case "name_asc", "nameasc" -> Sort.by("name").ascending();
            case "name_desc", "namedesc" -> Sort.by("name").descending();
            default -> Sort.by("hotTour").descending();
        };
    }

    public Specification<Tour> createSpecification(String tourType,
                                                   String transferType,
                                                   String hotelType,
                                                   BigDecimal minPrice,
                                                   BigDecimal maxPrice,
                                                   String search) {
        log.debug("Создание спецификации для поиска: Type={}, Price={}-{}, Search='{}'",
                tourType, minPrice, maxPrice, search);
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (tourType != null && !tourType.isBlank()) {
                predicates.add(cb.equal(root.get("tourType"), tourType));
            }
            if (transferType != null && !transferType.isBlank()) {
                predicates.add(cb.equal(root.get("transferType"), transferType));
            }
            if (hotelType != null && !hotelType.isBlank()) {
                predicates.add(cb.equal(root.get("hotelType"), hotelType));
            }
            if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) > 0) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) > 0) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            if (search != null && !search.isBlank()) {
                String likePattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), likePattern),
                        cb.like(cb.lower(root.get("description")), likePattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    public Specification<Tour> createSpecificationFromFilterDto(FilterDto filterDto) {
        log.debug("Создание спецификации на основе FilterDto: {}", filterDto);
        return createSpecification(
                filterDto.getType(),
                filterDto.getTransferType(),
                filterDto.getHotelType(),
                filterDto.getMinPrice(),
                filterDto.getMaxPrice(),
                filterDto.getSearch()
        );
    }

    public void updateTour(Tour tour) {
        log.info("Попытка сохранить/обновить сущность Tour: ID={}, Name={}", tour.getId(), tour.getName());
        tourRepository.save(tour);
        log.info("✅ Сущность Tour успешно сохранена/обновлена: ID={}", tour.getId());
    }


    @Override
    public List<String> getAllDepartureCities() {
        log.info("Попытка получить список всех городов отправления");
        List<String> cities = tourRepository.findAll().stream()
                .map(Tour::getDepartureCity)
                .filter(city -> city != null && !city.isBlank())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        log.info("✅ Получено {} уникальных городов отправления", cities.size());
        return cities;
    }

    @Override
    public List<String> getAllArrivalCities() {
        log.info("Попытка получить список всех городов прибытия");
        List<String> cities = tourRepository.findAll().stream()
                .map(Tour::getArrivalCity)
                .filter(city -> city != null && !city.isBlank())
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        log.info("✅ Получено {} уникальных городов прибытия", cities.size());
        return cities;
    }

    private String extractEmailFromAuth(Authentication auth) {
        if (auth != null && auth.getPrincipal() != null) {
            Object principal = auth.getPrincipal();
            if (principal instanceof org.springframework.security.core.userdetails.UserDetails) {
                return ((org.springframework.security.core.userdetails.UserDetails) principal).getUsername();
            }

            return principal.toString();
        }
        return "Unknown";
    }



    private TourCacheModel mapToCacheModel(Tour tour) {
        return TourCacheModel.builder()
                .id(tour.getId())
                .name(tour.getName())
                .description(tour.getDescription())
                .departureCity(tour.getDepartureCity())
                .arrivalCity(tour.getArrivalCity())
                .departureDate(tour.getDepartureDate())
                .returnDate(tour.getReturnDate())
                .tourType(tour.getTourType().name())
                .transferType(tour.getTransferType().name())
                .hotelType(tour.getHotelType().name())
                .price(tour.getPrice())
                .imageUrl(tour.getImageUrl())
                .newTour(tour.isNewTour())
                .hotTour(tour.isHotTour())
                .build();
    }

    private Sort getSort(String sort) {
        if (sort == null) return Sort.by("hotTour").descending();

        return switch (sort) {
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            case "name_asc" -> Sort.by("name").ascending();
            case "name_desc" -> Sort.by("name").descending();
            case "date_asc" -> Sort.by("departureDate").ascending();
            case "date_desc" -> Sort.by("departureDate").descending();
            default -> Sort.by("hotTour").descending();
        };
    }




}