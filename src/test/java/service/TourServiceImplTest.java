package service;


import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.entity.Tour;
import com.example.project.enums.UserActionType;
import com.example.project.event.AuthEvent;
import com.example.project.exceptions.TourNotFoundException;
import com.example.project.exceptions.UnknownUserException;
import com.example.project.mapper.TourMapper;
import com.example.project.repository.TourRepository;
import com.example.project.service.LogRabbitMsgServiceImpl;
import com.example.project.service.TourServiceImpl;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(org.mockito.junit.jupiter.MockitoExtension.class)
@DisplayName("TourServiceImpl - Юнит тесты")
class TourServiceImplTest {

    @Mock
    private TourRepository tourRepository;

    @Mock
    private TourMapper tourMapper;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private TourServiceImpl tourService;

    @Mock
    private LogRabbitMsgServiceImpl logRabbitMsgService;


    private Tour tour;
    private TourDto tourDto;

    @BeforeEach
    void setUp() {
        tour = Tour.builder()
                .id(UUID.randomUUID())
                .name("Test Tour")
                .description("Description")
                .price(BigDecimal.valueOf(1000))
                .build();

        tourDto = TourDto.builder()
                .name("Test Tour")
                .description("Description")
                .price(BigDecimal.valueOf(1000))
                .build();
    }

    @Nested
    @DisplayName("getAllTours")
    class GetAllToursTests {

        @Test
        @DisplayName("✓ Возвращает список всех туров")
        void getAllTours_ReturnsList() {
            when(tourRepository.findAll()).thenReturn(List.of(tour));
            when(tourMapper.toDto(tour)).thenReturn(tourDto);

            List<TourDto> result = tourService.getAllTours();

            assertEquals(1, result.size());
            verify(tourRepository).findAll();
        }
    }

    @Nested
    @DisplayName("getTourById")
    class GetTourByIdTests {

        @Test
        @DisplayName("✓ Успешное получение тура по ID")
        void getTourById_Success() {
            Authentication authMock = mock(Authentication.class);
            when(authMock.getName()).thenReturn("user1");
            SecurityContextHolder.getContext().setAuthentication(authMock);

            when(tourRepository.findById(tour.getId())).thenReturn(Optional.of(tour));
            when(tourMapper.toDto(tour)).thenReturn(tourDto);

            TourDto result = tourService.getTourById(tour.getId());

            assertEquals(tourDto, result);
            verify(rabbitTemplate, times(1)).convertAndSend(eq("auth.exchange"), anyString(), any(AuthEvent.class));
        }

        @Test
        @DisplayName("✗ Тур не найден по ID")
        void getTourById_NotFound() {
            when(tourRepository.findById(any())).thenReturn(Optional.empty());

            assertThrows(TourNotFoundException.class, () -> tourService.getTourById(UUID.randomUUID()));
        }

        @Test
        @DisplayName("✗ Authentication null")
        void getTourById_AuthNull() {
            SecurityContextHolder.getContext().setAuthentication(null);
            when(tourRepository.findById(tour.getId())).thenReturn(Optional.of(tour));

            assertThrows(UnknownUserException.class, () -> tourService.getTourById(tour.getId()));
        }
    }

    @Nested
    @DisplayName("createTour")
    class CreateTourTests {

        @Test
        @DisplayName("✓ Успешное создание тура и отправка события")
        void createTour_Success() {
            Authentication authMock = mock(Authentication.class);
            when(authMock.getName()).thenReturn("user1");
            SecurityContextHolder.getContext().setAuthentication(authMock);

            when(tourMapper.toEntity(tourDto)).thenReturn(tour);
            when(tourRepository.save(tour)).thenReturn(tour);
            when(tourMapper.toDto(tour)).thenReturn(tourDto);

            TourDto result = tourService.createTour(tourDto);

            assertEquals(tourDto, result);
            verify(rabbitTemplate, times(2)).convertAndSend(anyString(), anyString(), any(AuthEvent.class));
        }
    }

    @Nested
    @DisplayName("updateTour")
    class UpdateTourTests {

        @Test
        @DisplayName("✓ Успешное обновление тура")
        void updateTour_Success() {
            Authentication authMock = mock(Authentication.class);
            when(authMock.getName()).thenReturn("user1");
            SecurityContextHolder.getContext().setAuthentication(authMock);

            when(tourRepository.findById(tour.getId())).thenReturn(Optional.of(tour));
            when(tourRepository.save(tour)).thenReturn(tour);
            when(tourMapper.toDto(tour)).thenReturn(tourDto);

            TourDto result = tourService.updateTour(tour.getId(), tourDto);

            assertEquals(tourDto, result);
            verify(rabbitTemplate, times(2)).convertAndSend(anyString(), anyString(), any(AuthEvent.class));
        }

        @Test
        @DisplayName("✗ Тур для обновления не найден")
        void updateTour_NotFound() {
            when(tourRepository.findById(any())).thenReturn(Optional.empty());
            assertThrows(TourNotFoundException.class, () -> tourService.updateTour(UUID.randomUUID(), tourDto));
        }
    }

    @Nested
    @DisplayName("deleteTour")
    class DeleteTourTests {

        @Test
        @DisplayName("✓ Успешное удаление тура")
        void deleteTour_Success() {
            Authentication authMock = mock(Authentication.class);
            when(authMock.getName()).thenReturn("user1");
            SecurityContextHolder.getContext().setAuthentication(authMock);

            when(tourRepository.findById(tour.getId())).thenReturn(Optional.of(tour));

            tourService.deleteTour(tour.getId());

            verify(tourRepository).deleteById(tour.getId());
            verify(rabbitTemplate, times(2)).convertAndSend(anyString(), anyString(), any(AuthEvent.class));
        }

        @Test
        @DisplayName("✗ Тур для удаления не найден")
        void deleteTour_NotFound() {
            when(tourRepository.findById(any())).thenReturn(Optional.empty());
            assertThrows(TourNotFoundException.class, () -> tourService.deleteTour(UUID.randomUUID()));
        }
    }

    @Nested
    @DisplayName("getAllDepartureCities / getAllArrivalCities")
    class CitiesTests {

        @Test
        @DisplayName("✓ Возвращает уникальные города отправления, отсортированные по алфавиту")
        void getAllDepartureCities_UniqueSorted() {
            Tour tour1 = new Tour();
            tour1.setDepartureCity("Kyiv");

            Tour tour2 = new Tour();
            tour2.setDepartureCity("Lviv");

            Tour tour3 = new Tour();
            tour3.setDepartureCity("Kyiv"); // повтор

            when(tourRepository.findAll()).thenReturn(List.of(tour1, tour2, tour3));

            List<String> result = tourService.getAllDepartureCities();

            assertEquals(2, result.size());
            assertEquals(List.of("Kyiv", "Lviv").stream().sorted().collect(Collectors.toList()), result);
        }

        @Test
        @DisplayName("✓ Игнорирует null и пустые строки при получении городов отправления")
        void getAllDepartureCities_IgnoresNullEmpty() {
            Tour tour1 = new Tour();
            tour1.setDepartureCity(null);

            Tour tour2 = new Tour();
            tour2.setDepartureCity("  "); // пробелы

            Tour tour3 = new Tour();
            tour3.setDepartureCity("Odesa");

            when(tourRepository.findAll()).thenReturn(List.of(tour1, tour2, tour3));

            List<String> result = tourService.getAllDepartureCities();

            assertEquals(1, result.size());
            assertEquals("Odesa", result.get(0));
        }

        @Test
        @DisplayName("✓ Возвращает уникальные города прибытия, отсортированные по алфавиту")
        void getAllArrivalCities_UniqueSorted() {
            Tour tour1 = new Tour();
            tour1.setArrivalCity("Paris");

            Tour tour2 = new Tour();
            tour2.setArrivalCity("London");

            Tour tour3 = new Tour();
            tour3.setArrivalCity("Paris"); // повтор

            when(tourRepository.findAll()).thenReturn(List.of(tour1, tour2, tour3));

            List<String> result = tourService.getAllArrivalCities();

            assertEquals(2, result.size());
            assertEquals(List.of("London", "Paris"), result);
        }

        @Test
        @DisplayName("✓ Игнорирует null и пустые строки при получении городов прибытия")
        void getAllArrivalCities_IgnoresNullEmpty() {
            Tour tour1 = new Tour();
            tour1.setArrivalCity(null);

            Tour tour2 = new Tour();
            tour2.setArrivalCity("   "); // пробелы

            Tour tour3 = new Tour();
            tour3.setArrivalCity("Berlin");

            when(tourRepository.findAll()).thenReturn(List.of(tour1, tour2, tour3));

            List<String> result = tourService.getAllArrivalCities();

            assertEquals(1, result.size());
            assertEquals("Berlin", result.get(0));
        }

        @Test
        @DisplayName("✓ Возвращает пустой список, если туров нет")
        void getAllCities_EmptyList() {
            when(tourRepository.findAll()).thenReturn(Collections.emptyList());

            List<String> departures = tourService.getAllDepartureCities();
            List<String> arrivals = tourService.getAllArrivalCities();

            assertTrue(departures.isEmpty());
            assertTrue(arrivals.isEmpty());
        }
    }

    @DisplayName("TourServiceImpl - createSpecification Tests")
    class TourServiceImplSpecificationTest {

        private final TourServiceImpl tourService = new TourServiceImpl(tourRepository, tourMapper, null, null);


        @Nested
        @DisplayName("createSpecification - Общие сценарии")
        class SpecificationTests {

            @Test
            @DisplayName("✓ Создаёт Specification с пустым Predicate, если все параметры null")
            void createSpecification_AllNull() {
                Specification<Tour> spec = tourService.createSpecification(null, null, null, null, null, null);

                CriteriaBuilder cb = mock(CriteriaBuilder.class);
                CriteriaQuery<Tour> query = mock(CriteriaQuery.class);
                Root<Tour> root = mock(Root.class);

                Predicate combinedPredicate = spec.toPredicate(root, query, cb);

                assertNotNull(combinedPredicate);
            }

            @Test
            @DisplayName("✓ Добавляет фильтр по tourType")
            void createSpecification_TourType() {
                Specification<Tour> spec = tourService.createSpecification("ADVENTURE", null, null, null, null, null);

                CriteriaBuilder cb = mock(CriteriaBuilder.class);
                CriteriaQuery<Tour> query = mock(CriteriaQuery.class);
                Root<Tour> root = mock(Root.class);
                Predicate predicate = mock(Predicate.class);

                when(cb.equal(root.get("tourType"), "ADVENTURE")).thenReturn(predicate);
                when(cb.and(predicate)).thenReturn(predicate);

                Predicate result = spec.toPredicate(root, query, cb);
                assertNotNull(result);
                verify(cb).equal(root.get("tourType"), "ADVENTURE");
            }

            @Test
            @DisplayName("✓ Добавляет фильтры по цене")
            void createSpecification_MinMaxPrice() {
                Specification<Tour> spec = tourService.createSpecification(null, null, null,
                        BigDecimal.valueOf(100), BigDecimal.valueOf(500), null);

                CriteriaBuilder cb = mock(CriteriaBuilder.class);
                CriteriaQuery<Tour> query = mock(CriteriaQuery.class);
                Root<Tour> root = mock(Root.class);
                Predicate predicate = mock(Predicate.class);

                when(cb.greaterThanOrEqualTo(root.get("price"), BigDecimal.valueOf(100))).thenReturn(predicate);
                when(cb.lessThanOrEqualTo(root.get("price"), BigDecimal.valueOf(500))).thenReturn(predicate);
                when(cb.and(predicate, predicate)).thenReturn(predicate);

                Predicate result = spec.toPredicate(root, query, cb);
                assertNotNull(result);
                verify(cb).greaterThanOrEqualTo(root.get("price"), BigDecimal.valueOf(100));
                verify(cb).lessThanOrEqualTo(root.get("price"), BigDecimal.valueOf(500));
            }

            @Test
            @DisplayName("✓ Добавляет фильтр по поиску (name/description)")
            void createSpecification_Search() {
                Specification<Tour> spec = tourService.createSpecification(null, null, null, null, null, "beach");

                CriteriaBuilder cb = mock(CriteriaBuilder.class);
                CriteriaQuery<Tour> query = mock(CriteriaQuery.class);
                Root<Tour> root = mock(Root.class);
                Predicate namePredicate = mock(Predicate.class);
                Predicate descPredicate = mock(Predicate.class);
                Predicate orPredicate = mock(Predicate.class);
                Predicate andPredicate = mock(Predicate.class);

                when(cb.lower(root.get("name"))).thenReturn(root.get("name"));
                when(cb.lower(root.get("description"))).thenReturn(root.get("description"));
                when(cb.like(root.get("name"), "%beach%")).thenReturn(namePredicate);
                when(cb.like(root.get("description"), "%beach%")).thenReturn(descPredicate);
                when(cb.or(namePredicate, descPredicate)).thenReturn(orPredicate);
                when(cb.and(orPredicate)).thenReturn(andPredicate);

                Predicate result = spec.toPredicate(root, query, cb);
                assertNotNull(result);
            }
        }
    }

    @Nested
    @DisplayName("TourServiceImpl - getFilteredTours Tests")
    class TourServiceImplFilteredToursTest {

        private TourRepository tourRepository;
        private TourMapper tourMapper;
        private TourServiceImpl tourService;
        private RabbitTemplate rabbitTemplate;
        private LogRabbitMsgServiceImpl logRabbitMsgService;


        @BeforeEach
        void setup() {
            tourRepository = mock(TourRepository.class);
            tourMapper = mock(TourMapper.class);
            tourService = new TourServiceImpl(tourRepository, tourMapper, rabbitTemplate, logRabbitMsgService);
        }

        @Nested
        @DisplayName("Фильтрация туров")
        class FilterToursTests {

            private FilterDto filterDto;
            private Tour tour1, tour2;
            private TourDto tourDto1, tourDto2;

            @BeforeEach
            void setupTours() {
                filterDto = new FilterDto();
                filterDto.setSearch("beach");
                filterDto.setType("ADVENTURE");
                filterDto.setTransferType("BUS");
                filterDto.setHotelType("HOTEL");
                filterDto.setMinPrice(BigDecimal.valueOf(100));
                filterDto.setMaxPrice(BigDecimal.valueOf(500));
                filterDto.setDepartureCity("Kyiv");
                filterDto.setArrivalCity("Odessa");

                tour1 = new Tour();
                tour1.setId(UUID.randomUUID());
                tour1.setName("Beach Tour 1");

                tour2 = new Tour();
                tour2.setId(UUID.randomUUID());
                tour2.setName("Beach Tour 2");

                tourDto1 = new TourDto();
                tourDto1.setId(tour1.getId());
                tourDto1.setName(tour1.getName());

                tourDto2 = new TourDto();
                tourDto2.setId(tour2.getId());
                tourDto2.setName(tour2.getName());
            }

            @Test
            @DisplayName("✓ Успешная фильтрация и маппинг туров")
            void getFilteredTours_Success() {
                Pageable pageable = PageRequest.of(0, 10, Sort.by("hotTour").descending());
                Page<Tour> page = new PageImpl<>(List.of(tour1, tour2), pageable, 2);

                when(tourRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
                when(tourMapper.toDto(tour1)).thenReturn(tourDto1);
                when(tourMapper.toDto(tour2)).thenReturn(tourDto2);

                Page<TourDto> result = tourService.getFilteredTours(
                        0, 10, "hot", filterDto
                );

                assertNotNull(result);
                assertEquals(2, result.getContent().size());
                assertEquals(tourDto1.getId(), result.getContent().get(0).getId());
                assertEquals(tourDto2.getId(), result.getContent().get(1).getId());

                ArgumentCaptor<Specification> specCaptor = ArgumentCaptor.forClass(Specification.class);
                ArgumentCaptor<Pageable> pageCaptor = ArgumentCaptor.forClass(Pageable.class);
                verify(tourRepository).findAll(specCaptor.capture(), pageCaptor.capture());

                // Проверка Pageable
                Pageable capturedPageable = pageCaptor.getValue();
                assertEquals(0, capturedPageable.getPageNumber());
                assertEquals(10, capturedPageable.getPageSize());
                assertEquals("hotTour: DESC", capturedPageable.getSort().toString());
            }

            @Test
            @DisplayName("✓ Фильтр по цене и городу работает корректно")
            void getFilteredTours_PriceAndCityFilter() {
                filterDto.setSearch(null); // отключаем поиск
                Pageable pageable = PageRequest.of(0, 5, Sort.by("price").ascending());
                Page<Tour> page = new PageImpl<>(List.of(tour1), pageable, 1);

                when(tourRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
                when(tourMapper.toDto(tour1)).thenReturn(tourDto1);

                Page<TourDto> result = tourService.getFilteredTours(0, 5, "price_asc", filterDto);

                assertEquals(1, result.getContent().size());
                assertEquals(tourDto1.getName(), result.getContent().get(0).getName());
            }

            @Test
            @DisplayName("✓ Пустой результат фильтрации")
            void getFilteredTours_EmptyResult() {
                Pageable pageable = PageRequest.of(0, 10);
                Page<Tour> page = new PageImpl<>(List.of(), pageable, 0);

                when(tourRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);

                Page<TourDto> result = tourService.getFilteredTours(0, 10, null, new FilterDto());

                assertNotNull(result);
                assertTrue(result.getContent().isEmpty());
            }
        }
    }

    @Nested
    @DisplayName("TourServiceImpl - searchTours и getHotTours Tests")
    class TourServiceImplSearchAndHotTests {

        private TourRepository tourRepository;
        private TourMapper tourMapper;
        private TourServiceImpl tourService;

        @BeforeEach
        void setup() {
            tourRepository = mock(TourRepository.class);
            tourMapper = mock(TourMapper.class);
            tourService = new TourServiceImpl(tourRepository, tourMapper, null, null);
        }

        @Nested
        @DisplayName("searchTours Tests")
        class SearchToursTests {

            private Tour tour1, tour2;
            private TourDto tourDto1, tourDto2;

            @BeforeEach
            void setupTours() {
                tour1 = new Tour();
                tour1.setId(UUID.randomUUID());
                tour1.setName("Adventure Beach");

                tour2 = new Tour();
                tour2.setId(UUID.randomUUID());
                tour2.setName("Mountain Hiking");

                tourDto1 = new TourDto();
                tourDto1.setId(tour1.getId());
                tourDto1.setName(tour1.getName());

                tourDto2 = new TourDto();
                tourDto2.setId(tour2.getId());
                tourDto2.setName(tour2.getName());
            }

            @Test
            @DisplayName("✓ Успешный поиск туров с фильтрацией и сортировкой")
            void searchTours_Success() {
                Pageable pageable = PageRequest.of(0, 10, Sort.by("price").ascending());
                Page<Tour> page = new PageImpl<>(List.of(tour1, tour2), pageable, 2);

                when(tourRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
                when(tourMapper.toDto(tour1)).thenReturn(tourDto1);
                when(tourMapper.toDto(tour2)).thenReturn(tourDto2);

                Page<TourDto> result = tourService.searchTours(
                        "ADVENTURE",
                        "BUS",
                        "HOTEL",
                        BigDecimal.valueOf(100),
                        BigDecimal.valueOf(500),
                        "beach",
                        "price_asc",
                        0,
                        10
                );

                assertNotNull(result);
                assertEquals(2, result.getContent().size());
                assertEquals(tourDto1.getName(), result.getContent().get(0).getName());
                assertEquals(tourDto2.getName(), result.getContent().get(1).getName());

                ArgumentCaptor<Specification> specCaptor = ArgumentCaptor.forClass(Specification.class);
                ArgumentCaptor<Pageable> pageCaptor = ArgumentCaptor.forClass(Pageable.class);
                verify(tourRepository).findAll(specCaptor.capture(), pageCaptor.capture());

                Pageable capturedPageable = pageCaptor.getValue();
                assertEquals(0, capturedPageable.getPageNumber());
                assertEquals(10, capturedPageable.getPageSize());
                assertTrue(capturedPageable.getSort().toString().contains("price: ASC"));
            }

            @Test
            @DisplayName("✓ Пустой результат поиска")
            void searchTours_EmptyResult() {
                Pageable pageable = PageRequest.of(0, 10);
                Page<Tour> emptyPage = new PageImpl<>(List.of(), pageable, 0);

                when(tourRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(emptyPage);

                Page<TourDto> result = tourService.searchTours(null, null, null, null, null, null, null, 0, 10);
                assertNotNull(result);
                assertTrue(result.getContent().isEmpty());
            }
        }

        @Nested
        @DisplayName("getHotTours Tests")
        class GetHotToursTests {

            private Tour tour1, tour2;
            private TourDto tourDto1, tourDto2;

            @BeforeEach
            void setupTours() {
                tour1 = new Tour();
                tour1.setId(UUID.randomUUID());
                tour1.setName("Hot Beach");

                tour2 = new Tour();
                tour2.setId(UUID.randomUUID());
                tour2.setName("Hot Mountains");

                tourDto1 = new TourDto();
                tourDto1.setId(tour1.getId());
                tourDto1.setName(tour1.getName());

                tourDto2 = new TourDto();
                tourDto2.setId(tour2.getId());
                tourDto2.setName(tour2.getName());
            }

            @Test
            @DisplayName("✓ Получение горячих туров")
            void getHotTours_Success() {
                when(tourRepository.findByHotTourTrue()).thenReturn(List.of(tour1, tour2));
                when(tourMapper.toDto(tour1)).thenReturn(tourDto1);
                when(tourMapper.toDto(tour2)).thenReturn(tourDto2);

                List<TourDto> result = tourService.getHotTours();

                assertNotNull(result);
                assertEquals(2, result.size());
                assertEquals("Hot Beach", result.get(0).getName());
                assertEquals("Hot Mountains", result.get(1).getName());

                verify(tourRepository, times(1)).findByHotTourTrue();
            }

            @Test
            @DisplayName("✓ Пустой список горячих туров")
            void getHotTours_Empty() {
                when(tourRepository.findByHotTourTrue()).thenReturn(List.of());

                List<TourDto> result = tourService.getHotTours();
                assertNotNull(result);
                assertTrue(result.isEmpty());
            }
        }
    }

    @Nested
    @DisplayName("TourServiceImpl - getSortObject Tests")
    class TourServiceImplSortTests {

        private TourServiceImpl tourService;

        @BeforeEach
        void setup() {
            tourService = new TourServiceImpl(null, null, null, null);
        }

        @Nested
        @DisplayName("Проверка различных вариантов сортировки")
        class SortVariantsTests {

            @Test
            void priceAscVariants() {
                Sort sort1 = tourService.getSortObject("price_asc");
                Sort sort2 = tourService.getSortObject("priceasc");

                assertEquals("price: ASC", sort1.toString());
                assertEquals("price: ASC", sort2.toString());
            }

            @Test
            void priceDescVariants() {
                Sort sort1 = tourService.getSortObject("price_desc");
                Sort sort2 = tourService.getSortObject("pricedesc");

                assertEquals("price: DESC", sort1.toString());
                assertEquals("price: DESC", sort2.toString());
            }

            @Test
            void dateAscVariants() {
                Sort sort1 = tourService.getSortObject("date_asc");
                Sort sort2 = tourService.getSortObject("dateasc");

                assertEquals("departureDate: ASC", sort1.toString());
                assertEquals("departureDate: ASC", sort2.toString());
            }

            @Test
            void dateDescVariants() {
                Sort sort1 = tourService.getSortObject("date_desc");
                Sort sort2 = tourService.getSortObject("datedesc");

                assertEquals("departureDate: DESC", sort1.toString());
                assertEquals("departureDate: DESC", sort2.toString());
            }

            @Test
            void nameAscVariants() {
                Sort sort1 = tourService.getSortObject("name_asc");
                Sort sort2 = tourService.getSortObject("nameasc");

                assertEquals("name: ASC", sort1.toString());
                assertEquals("name: ASC", sort2.toString());
            }

            @Test
            void nameDescVariants() {
                Sort sort1 = tourService.getSortObject("name_desc");
                Sort sort2 = tourService.getSortObject("namedesc");

                assertEquals("name: DESC", sort1.toString());
                assertEquals("name: DESC", sort2.toString());
            }

            @Test
            void defaultSortWhenNullOrBlank() {
                Sort sort1 = tourService.getSortObject(null);
                Sort sort2 = tourService.getSortObject("");
                Sort sort3 = tourService.getSortObject("   ");

                assertEquals("hotTour: DESC", sort1.toString());
                assertEquals("hotTour: DESC", sort2.toString());
                assertEquals("hotTour: DESC", sort3.toString());
            }

            @Test
            void defaultSortForUnknownValue() {
                Sort sort = tourService.getSortObject("unknown_sort");
                assertEquals("hotTour: DESC", sort.toString());
            }
        }
    }




}
