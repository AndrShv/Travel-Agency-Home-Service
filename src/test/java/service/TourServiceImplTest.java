package service;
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
import com.example.project.mapper.TourMapper;
import com.example.project.repository.TourRepository;
import com.example.project.service.LogRabbitMsgServiceImpl;
import com.example.project.service.TourServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TourService Unit Tests")
class TourServiceImplTest {

    @Mock
    private TourRepository tourRepository;

    @Mock
    private TourMapper tourMapper;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private LogRabbitMsgServiceImpl logRabbitMsgService;

    @Mock
    private Authentication authentication;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private UserDetails userDetails;

    @InjectMocks
    private TourServiceImpl tourService;

    private UUID tourId;
    private Tour tour;
    private TourDto tourDto;

    @BeforeEach
    void setUp() {
        tourId = UUID.randomUUID();

        tour = Tour.builder()
                .id(tourId)
                .name("Paris Adventure")
                .description("Amazing tour to Paris")
                .departureCity("New York")
                .arrivalCity("Paris")
                .departureDate("2024-06-15")
                .returnDate("2024-06-22")
                .tourType(TourType.CULTURAL)
                .transferType(TransferType.PLANE)
                .hotelType(HotelType.FOUR_STARS)
                .price(new BigDecimal("1500.00"))
                .imageUrl("http://example.com/image.jpg")
                .newTour(true)
                .hotTour(false)
                .build();

        // Ensure all enum fields are set for mapToCacheModel
        if (tour.getTourType() == null) {
            tour.setTourType(TourType.CULTURAL);
        }
        if (tour.getTransferType() == null) {
            tour.setTransferType(TransferType.PLANE);
        }
        if (tour.getHotelType() == null) {
            tour.setHotelType(HotelType.FOUR_STARS);
        }

        tourDto = TourDto.builder()
                .id(tourId)
                .name("Paris Adventure")
                .description("Amazing tour to Paris")
                .departureCity("New York")
                .arrivalCity("Paris")
                .departureDate("2024-06-15")
                .returnDate("2024-06-22")
                .tourType("CULTURAL")
                .transferType("PLANE")
                .hotelType("FOUR_STARS")
                .price(new BigDecimal("1500.00"))
                .imageUrl("http://example.com/image.jpg")
                .newTour(true)
                .hotTour(false)
                .build();

        SecurityContextHolder.setContext(securityContext);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getName()).thenReturn("testUser");
        lenient().when(authentication.getPrincipal()).thenReturn(userDetails);
        lenient().when(userDetails.getUsername()).thenReturn("testUser@example.com");
    }

    // ==================== getAllTours Tests ====================
    @Test
    @DisplayName("Should successfully retrieve all tours")
    void testGetAllTours_Success() {
        List<Tour> tours = Arrays.asList(tour);
        when(tourRepository.findAll()).thenReturn(tours);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        List<TourDto> result = tourService.getAllTours();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Paris Adventure", result.get(0).getName());
        verify(tourRepository, times(1)).findAll();
        verify(tourMapper, times(1)).toDto(tour);
    }

    @Test
    @DisplayName("Should return empty list when no tours exist")
    void testGetAllTours_Empty() {
        when(tourRepository.findAll()).thenReturn(Collections.emptyList());

        List<TourDto> result = tourService.getAllTours();

        assertNotNull(result);
        assertEquals(0, result.size());
        verify(tourRepository, times(1)).findAll();
    }

    // ==================== getTourById Tests ====================
    @Test
    @DisplayName("Should successfully retrieve tour by ID")
    void testGetTourById_Success() {
        when(tourRepository.findById(tourId)).thenReturn(Optional.of(tour));
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        TourDto result = tourService.getTourById(tourId);

        assertNotNull(result);
        assertEquals("Paris Adventure", result.getName());
        verify(tourRepository, times(1)).findById(tourId);
        verify(logRabbitMsgService, times(1)).sendLogEvent(any(LogEvent.class));
        verify(rabbitTemplate, times(2)).convertAndSend(
                anyString(),
                anyString(),
                any(AuthEvent.class)
        );
    }

    @Test
    @DisplayName("Should throw TourNotFoundException when tour not found")
    void testGetTourById_NotFound() {
        when(tourRepository.findById(tourId)).thenReturn(Optional.empty());

        assertThrows(TourNotFoundException.class, () -> tourService.getTourById(tourId));
        verify(tourRepository, times(1)).findById(tourId);
    }

    @Test
    @DisplayName("Should throw UnknownUserException when authentication is null")
    void testGetTourById_NullAuthentication() {
        when(tourRepository.findById(tourId)).thenReturn(Optional.of(tour));
        when(securityContext.getAuthentication()).thenReturn(null);

        assertThrows(UnknownUserException.class, () -> tourService.getTourById(tourId));
    }

    // ==================== createTour Tests ====================
    @Test
    @DisplayName("Should successfully create a new tour")
    void testCreateTour_Success() {
        when(tourMapper.toEntity(tourDto)).thenReturn(tour);
        when(tourRepository.save(tour)).thenReturn(tour);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        TourDto result = tourService.createTour(tourDto);

        assertNotNull(result);
        assertEquals("Paris Adventure", result.getName());
        verify(tourRepository, times(1)).save(tour);
        verify(logRabbitMsgService, times(1)).sendLogEvent(any(LogEvent.class));
        verify(rabbitTemplate, atLeastOnce()).convertAndSend(
                anyString(),
                anyString(),
                any(Object.class)
        );
    }

    @Test
    @DisplayName("Should send correct events when creating tour")
    void testCreateTour_EventsAreSent() {
        when(tourMapper.toEntity(tourDto)).thenReturn(tour);
        when(tourRepository.save(tour)).thenReturn(tour);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        tourService.createTour(tourDto);

        ArgumentCaptor<LogEvent> logEventCaptor = ArgumentCaptor.forClass(LogEvent.class);
        verify(logRabbitMsgService).sendLogEvent(logEventCaptor.capture());

        LogEvent logEvent = logEventCaptor.getValue();
        assertEquals(EventType.CREATE_EVENT, logEvent.getEventType());
        assertEquals(ServiceType.TOUR_SERVICE, logEvent.getServiceType());
        assertEquals("testUser", logEvent.getUserId());
    }

    // ==================== updateTour Tests ====================
    @Test
    @DisplayName("Should successfully update an existing tour")
    void testUpdateTour_Success() {
        UUID tourId = UUID.fromString("7349352f-6048-41ab-b8dc-7e0ca53d6712");

        TourDto updateDto = TourDto.builder()
                .name("Updated Paris")
                .description("Updated description")
                .price(new BigDecimal("2000.00"))
                .departureDate("2024-07-01")
                .returnDate("2024-07-08")
                .departureCity("London")
                .arrivalCity("Paris")
                .tourType("CULTURAL")
                .transferType("PLANE")
                .hotelType("FOUR_STARS")
                .newTour(false)
                .hotTour(true)
                .imageUrl("http://example.com/new.jpg")
                .build();
        TourType mockedTourType = TourType.CULTURAL;
        TransferType mockedTransferType = TransferType.PLANE;
        HotelType mockedHotelType = HotelType.FOUR_STARS;

        Tour existingTour = Tour.builder().id(tourId) /* ... */ .build();

        Tour savedTourWithEnums = Tour.builder()
                .id(tourId)
                .name("Updated Paris")
                .description("Updated description")
                .price(new BigDecimal("2000.00"))
                .departureDate(String.valueOf(LocalDate.parse("2024-07-01")))
                .returnDate(String.valueOf(LocalDate.parse("2024-07-08")))
                .departureCity("London")
                .arrivalCity("Paris")
                .tourType(mockedTourType) // Установлено!
                .transferType(mockedTransferType) // Установлено!
                .hotelType(mockedHotelType) // Установлено!
                .imageUrl("http://example.com/new.jpg")
                .newTour(false)
                .hotTour(true)
                .build();

        when(tourRepository.findById(tourId)).thenReturn(Optional.of(existingTour));

        // Мокируем преобразование строк в Enum
        when(tourMapper.stringToTourType("CULTURAL")).thenReturn(mockedTourType);
        when(tourMapper.stringToTransferType("PLANE")).thenReturn(mockedTransferType);
        when(tourMapper.stringToHotelType("FOUR_STARS")).thenReturn(mockedHotelType);

        // Мокируем сохранение
        when(tourRepository.save(any(Tour.class))).thenReturn(savedTourWithEnums);

        // ИСПРАВЛЕНИЕ: Используем any(Tour.class), чтобы избежать ошибки UnnecessaryStubbingException
        lenient().when(tourMapper.toDto(any(Tour.class))).thenReturn(updateDto);

        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("testUser");
        SecurityContextHolder.getContext().setAuthentication(auth);

        TourDto result = tourService.updateTour(tourId, updateDto);
        assertNotNull(result);
        assertEquals("Updated Paris", result.getName());
        verify(tourRepository, times(1)).findById(tourId);
        verify(tourRepository, times(1)).save(any(Tour.class));
    }

    @Test
    @DisplayName("Should throw TourNotFoundException when updating non-existent tour")
    void testUpdateTour_NotFound() {
        when(tourRepository.findById(tourId)).thenReturn(Optional.empty());

        assertThrows(TourNotFoundException.class, () -> tourService.updateTour(tourId, tourDto));
    }

    @Test
    @DisplayName("Should throw UnknownUserException when authentication is null during update")
    void testUpdateTour_NullAuthentication() {
        when(tourRepository.findById(tourId)).thenReturn(Optional.of(tour));
        when(securityContext.getAuthentication()).thenReturn(null);

        assertThrows(UnknownUserException.class, () -> tourService.updateTour(tourId, tourDto));
    }

    // ==================== deleteTour Tests ====================
    @Test
    @DisplayName("Should successfully delete a tour")
    void testDeleteTour_Success() {
        when(tourRepository.findById(tourId)).thenReturn(Optional.of(tour));

        tourService.deleteTour(tourId);

        verify(tourRepository, times(1)).findById(tourId);
        verify(tourRepository, times(1)).deleteById(tourId);
        verify(logRabbitMsgService, times(1)).sendLogEvent(any(LogEvent.class));
        verify(rabbitTemplate, atLeastOnce()).convertAndSend(
                anyString(),
                anyString(),
                any(Object.class)
        );
    }

    @Test
    @DisplayName("Should throw TourNotFoundException when deleting non-existent tour")
    void testDeleteTour_NotFound() {
        when(tourRepository.findById(tourId)).thenReturn(Optional.empty());

        assertThrows(TourNotFoundException.class, () -> tourService.deleteTour(tourId));
        verify(tourRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Should send delete event with correct details")
    void testDeleteTour_EventDetails() {
        when(tourRepository.findById(tourId)).thenReturn(Optional.of(tour));

        tourService.deleteTour(tourId);

        ArgumentCaptor<LogEvent> logEventCaptor = ArgumentCaptor.forClass(LogEvent.class);
        verify(logRabbitMsgService).sendLogEvent(logEventCaptor.capture());

        LogEvent logEvent = logEventCaptor.getValue();
        assertEquals(EventType.DELETE_EVENT, logEvent.getEventType());
        assertTrue(logEvent.getDetails().contains("deleted"));
    }

    // ==================== searchTours Tests ====================
    @Test
    @DisplayName("Should successfully search tours with filters")
    void testSearchTours_WithFilters() {
        List<Tour> tours = Arrays.asList(tour);
        Page<Tour> page = new PageImpl<>(tours, PageRequest.of(0, 10), 1);

        when(tourRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(page);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        Page<TourDto> result = tourService.searchTours(
                "CULTURAL", "PLANE", "FOUR_STARS",
                new BigDecimal("1000"), new BigDecimal("2000"),
                "Paris", "price_asc", 0, 10
        );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        verify(tourRepository, times(1)).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    @DisplayName("Should return empty page when no tours match search")
    void testSearchTours_NoResults() {
        Page<Tour> emptyPage = new PageImpl<>(Collections.emptyList(), PageRequest.of(0, 10), 0);

        when(tourRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(emptyPage);

        Page<TourDto> result = tourService.searchTours(
                null, null, null, null, null, "NonExistent", null, 0, 10
        );

        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
    }

    // ==================== getHotTours Tests ====================
    @Test
    @DisplayName("Should retrieve hot tours successfully")
    void testGetHotTours_Success() {
        Tour hotTour = Tour.builder().hotTour(true).build();
        List<Tour> hotTours = Arrays.asList(hotTour);

        when(tourRepository.findByHotTourTrue()).thenReturn(hotTours);
        when(tourMapper.toDto(hotTour)).thenReturn(tourDto);

        List<TourDto> result = tourService.getHotTours();

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(tourRepository, times(1)).findByHotTourTrue();
    }

    @Test
    @DisplayName("Should return empty list when no hot tours exist")
    void testGetHotTours_Empty() {
        when(tourRepository.findByHotTourTrue()).thenReturn(Collections.emptyList());

        List<TourDto> result = tourService.getHotTours();

        assertNotNull(result);
        assertEquals(0, result.size());
    }

    // ==================== getFilteredTours Tests ====================
    @Test
    @DisplayName("Should filter tours by search term")
    void testGetFilteredTours_WithSearch() {
        List<Tour> tours = Arrays.asList(tour);
        Page<Tour> page = new PageImpl<>(tours, PageRequest.of(0, 10), 1);

        when(tourRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(page);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        FilterDto filterDto = FilterDto.builder().search("Paris").build();

        Page<TourDto> result = tourService.getFilteredTours(0, 10, "name_asc", filterDto);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    @DisplayName("Should filter tours by price range")
    void testGetFilteredTours_ByPriceRange() {
        List<Tour> tours = Arrays.asList(tour);
        Page<Tour> page = new PageImpl<>(tours, PageRequest.of(0, 10), 1);

        when(tourRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(page);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        FilterDto filterDto = FilterDto.builder()
                .minPrice(new BigDecimal("1000"))
                .maxPrice(new BigDecimal("2000"))
                .build();

        Page<TourDto> result = tourService.getFilteredTours(0, 10, null, filterDto);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    @DisplayName("Should filter tours by departure and arrival cities")
    void testGetFilteredTours_ByCities() {
        List<Tour> tours = Arrays.asList(tour);
        Page<Tour> page = new PageImpl<>(tours, PageRequest.of(0, 10), 1);

        when(tourRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(page);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        FilterDto filterDto = FilterDto.builder()
                .departureCity("New York")
                .arrivalCity("Paris")
                .build();

        Page<TourDto> result = tourService.getFilteredTours(0, 10, "price_desc", filterDto);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    // ==================== getSortObject Tests ====================
    @Test
    @DisplayName("Should return ascending price sort")
    void testGetSortObject_PriceAsc() {
        Sort sort = tourService.getSortObject("price_asc");

        assertTrue(sort.isSorted());
        assertEquals("price", sort.getOrderFor("price").getProperty());
        assertEquals(Sort.Direction.ASC, sort.getOrderFor("price").getDirection());
    }

    @Test
    @DisplayName("Should return descending price sort")
    void testGetSortObject_PriceDesc() {
        Sort sort = tourService.getSortObject("price_desc");

        assertTrue(sort.isSorted());
        assertEquals(Sort.Direction.DESC, sort.getOrderFor("price").getDirection());
    }

    @Test
    @DisplayName("Should return date ascending sort")
    void testGetSortObject_DateAsc() {
        Sort sort = tourService.getSortObject("date_asc");

        assertTrue(sort.isSorted());
        assertEquals("departureDate", sort.getOrderFor("departureDate").getProperty());
    }

    @Test
    @DisplayName("Should return hot tour sort by default")
    void testGetSortObject_Default() {
        Sort sort = tourService.getSortObject(null);

        assertTrue(sort.isSorted());
        assertEquals("hotTour", sort.getOrderFor("hotTour").getProperty());
        assertEquals(Sort.Direction.DESC, sort.getOrderFor("hotTour").getDirection());
    }

    @Test
    @DisplayName("Should return hot tour sort for invalid input")
    void testGetSortObject_InvalidInput() {
        Sort sort = tourService.getSortObject("invalid");

        assertTrue(sort.isSorted());
        assertEquals("hotTour", sort.getOrderFor("hotTour").getProperty());
    }

    // ==================== getAllDepartureCities Tests ====================
    @Test
    @DisplayName("Should retrieve all unique departure cities")
    void testGetAllDepartureCities_Success() {
        Tour tour2 = Tour.builder().id(UUID.randomUUID()).departureCity("London").build();
        List<Tour> tours = Arrays.asList(tour, tour2);

        when(tourRepository.findAll()).thenReturn(tours);

        List<String> result = tourService.getAllDepartureCities();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains("New York"));
        assertTrue(result.contains("London"));
    }

    @Test
    @DisplayName("Should filter out null and blank departure cities")
    void testGetAllDepartureCities_FilterNullAndBlank() {
        Tour tourWithNull = Tour.builder().id(UUID.randomUUID()).departureCity(null).build();
        Tour tourWithBlank = Tour.builder().id(UUID.randomUUID()).departureCity("  ").build();
        List<Tour> tours = Arrays.asList(tour, tourWithNull, tourWithBlank);

        when(tourRepository.findAll()).thenReturn(tours);

        List<String> result = tourService.getAllDepartureCities();

        assertEquals(1, result.size());
        assertEquals("New York", result.get(0));
    }

    // ==================== getAllArrivalCities Tests ====================
    @Test
    @DisplayName("Should retrieve all unique arrival cities")
    void testGetAllArrivalCities_Success() {
        Tour tour2 = Tour.builder().id(UUID.randomUUID()).arrivalCity("Rome").build();
        List<Tour> tours = Arrays.asList(tour, tour2);

        when(tourRepository.findAll()).thenReturn(tours);

        List<String> result = tourService.getAllArrivalCities();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.contains("Paris"));
        assertTrue(result.contains("Rome"));
    }

    @Test
    @DisplayName("Should return sorted arrival cities")
    void testGetAllArrivalCities_Sorted() {
        Tour tour1 = Tour.builder().id(UUID.randomUUID()).arrivalCity("Zebra").build();
        Tour tour2 = Tour.builder().id(UUID.randomUUID()).arrivalCity("Alpha").build();
        List<Tour> tours = Arrays.asList(tour1, tour2);

        when(tourRepository.findAll()).thenReturn(tours);

        List<String> result = tourService.getAllArrivalCities();

        assertEquals("Alpha", result.get(0));
        assertEquals("Zebra", result.get(1));
    }

    // ==================== updateTour (entity) Tests ====================
    @Test
    @DisplayName("Should save/update tour entity")
    void testUpdateTourEntity_Success() {
        tourService.updateTour(tour);

        verify(tourRepository, times(1)).save(tour);
    }

    // ==================== Integration Tests ====================
    @Test
    @DisplayName("Should handle complete tour lifecycle")
    void testTourLifecycle_CreateUpdateDelete() {
        // Create
        when(tourMapper.toEntity(tourDto)).thenReturn(tour);
        when(tourRepository.save(tour)).thenReturn(tour);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        TourDto created = tourService.createTour(tourDto);
        assertNotNull(created);

        // Update
        when(tourRepository.findById(tourId)).thenReturn(Optional.of(tour));
        when(tourMapper.stringToTourType(anyString())).thenReturn(TourType.CULTURAL);
        when(tourMapper.stringToTransferType(anyString())).thenReturn(TransferType.PLANE);
        when(tourMapper.stringToHotelType(anyString())).thenReturn(HotelType.FOUR_STARS);
        when(tourRepository.save(any(Tour.class))).thenReturn(tour);
        when(tourMapper.toDto(tour)).thenReturn(tourDto);

        TourDto updated = tourService.updateTour(tourId, tourDto);
        assertNotNull(updated);

        // Delete
        when(tourRepository.findById(tourId)).thenReturn(Optional.of(tour));
        tourService.deleteTour(tourId);

        verify(tourRepository, times(1)).deleteById(tourId);
    }
}