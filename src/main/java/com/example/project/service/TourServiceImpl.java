package com.example.project.service;

import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.entity.Tour;
import com.example.project.enums.EventType;
import com.example.project.enums.ServiceType;
import com.example.project.enums.UserActionType;
import com.example.project.event.AuthEvent;
import com.example.project.event.LogEvent;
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

    public TourServiceImpl(TourRepository tourRepository, TourMapper tourMapper, RabbitTemplate rabbitTemplate) {
        this.tourRepository = tourRepository;
        this.tourMapper = tourMapper;
        this.rabbitTemplate = rabbitTemplate;
        this.logRabbitMsgService = null;
    }

    public TourServiceImpl(TourRepository tourRepository, TourMapper tourMapper) {
        this.tourRepository = tourRepository;
        this.tourMapper = tourMapper;
        this.rabbitTemplate = null;
        this.logRabbitMsgService = null;
    }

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
        String username;

        if (auth != null) {
            username = auth.getName();
        } else {
            throw new UnknownUserException("Authentication is null");
        }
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
        logEvent.setDetails("User " + username + " created tour with ID " + tour.getId());


        logRabbitMsgService.sendLogEvent(logEvent);

        rabbitTemplate.convertAndSend("home.exchange", "home.tour.created", event);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.created", event);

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
        existing.setTourType(tourMapper.stringToTourType(tourDto.getTourType()));
        existing.setTransferType(tourMapper.stringToTransferType(tourDto.getTransferType()));
        existing.setHotelType(tourMapper.stringToHotelType(tourDto.getHotelType()));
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
        AuthEvent event = new AuthEvent();
        event.setId(updated.getId());
        event.setUsername(username);
        event.setEmail(extractEmailFromAuth(auth));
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


        log.info("✅ Тур успешно обновлен: ID={}, Name={}, Price={}",
                updated.getId(), updated.getName(), updated.getPrice());
        return tourMapper.toDto(updated);
    }

    @Override
    public void deleteTour(UUID id) {
        log.info("Попытка удалить тур ID: {}", id);

        Optional<Tour> tourOptional = tourRepository.findById(id);
        if (tourOptional.isEmpty()) {
            log.warn("Удаление отклонено: Тур с ID: {} не найден", id);
            throw new TourNotFoundException("Тур с ID: " + id + " не найден для удаления.");
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username;
        if (auth != null) {
            username = auth.getName();
        } else {
            throw new UnknownUserException("Authentication is null");
        }
        String email = extractEmailFromAuth(auth);

        Tour tour = tourOptional.get();
        tourRepository.deleteById(id);

        log.info("✅ Тур ID: {} успешно удален пользователем {}", id, username);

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
        logEvent.setDetails("User " + username + " retrieved tour ID " + tour.getId());


        logRabbitMsgService.sendLogEvent(logEvent);
        rabbitTemplate.convertAndSend("auth.exchange", "auth.tour.deleted", event);
        rabbitTemplate.convertAndSend("home.exchange", "home.tour.deleted", event);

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
        log.info("Попытка отфильтровать туры: Page={}/{}, Sort='{}', Filters: {}", page, size, sort, filterDto);

        Sort sortObj = getSortObject(sort);
        Pageable pageable = PageRequest.of(page, size, sortObj);

        Specification<Tour> spec = Specification.where(null);

        if (filterDto.getSearch() != null && !filterDto.getSearch().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.like(cb.lower(root.get("name")), "%" + filterDto.getSearch().toLowerCase() + "%")
            );
        }

        if (filterDto.getType() != null && !filterDto.getType().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("tourType"), filterDto.getType())
            );
        }

        if (filterDto.getTransferType() != null && !filterDto.getTransferType().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("transferType"), filterDto.getTransferType())
            );
        }

        if (filterDto.getHotelType() != null && !filterDto.getHotelType().isEmpty()) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("hotelType"), filterDto.getHotelType())
            );
        }

        if (filterDto.getMinPrice() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("price"), filterDto.getMinPrice())
            );
        }

        if (filterDto.getMaxPrice() != null) {
            spec = spec.and((root, query, cb) ->
                    cb.lessThanOrEqualTo(root.get("price"), filterDto.getMaxPrice())
            );
        }

        if (filterDto.getDepartureCity() != null && !filterDto.getDepartureCity().isBlank()) {
            String city = filterDto.getDepartureCity().trim();
            log.info("Применяем фильтр по городу отправления (departureCity): [{}]", city);
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("departureCity"), city)
            );
        } else {
            log.debug("Фильтр departureCity не применяется (null или пустая)");
        }

        if (filterDto.getArrivalCity() != null && !filterDto.getArrivalCity().isBlank()) {
            String city = filterDto.getArrivalCity().trim();
            log.info("Применяем фильтр по городу прибытия (arrivalCity): [{}]", city);
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("arrivalCity"), city)
            );
        } else {
            log.debug("Фильтр arrivalCity не применяется (null или пустая)");
        }

        Page<Tour> toursPage = tourRepository.findAll(spec, pageable);
        log.info("✅ Фильтрация завершена. Результат запроса: {} туров", toursPage.getTotalElements());

        return toursPage.map(tourMapper::toDto);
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
            default -> Sort.by("isHot").descending();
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



}