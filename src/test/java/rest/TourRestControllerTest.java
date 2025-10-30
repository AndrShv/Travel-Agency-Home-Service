package rest;


import com.example.project.dto.FilterDto;
import com.example.project.dto.TourDto;
import com.example.project.interfaces.TourService;
import com.example.project.rest.TourRestController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TourRestControllerTest {

    @Mock
    private TourService tourService;

    @InjectMocks
    private TourRestController controller;

    private TourDto sampleTour;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        sampleTour = new TourDto();
        sampleTour.setId(UUID.randomUUID());
        sampleTour.setName("Sample Tour");
        sampleTour.setPrice(BigDecimal.valueOf(100));
    }

    @Test
    void testGetAllTours() {
        when(tourService.getAllTours()).thenReturn(List.of(sampleTour));

        List<TourDto> result = controller.getAllTours();
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Sample Tour", result.get(0).getName());

        verify(tourService, times(1)).getAllTours();
    }

    @Test
    void testGetTourById() {
        UUID id = sampleTour.getId();
        when(tourService.getTourById(id)).thenReturn(sampleTour);

        TourDto result = controller.getTourById(id);
        assertNotNull(result);
        assertEquals(id, result.getId());

        verify(tourService, times(1)).getTourById(id);
    }

    @Test
    void testCreateTour() {
        when(tourService.createTour(sampleTour)).thenReturn(sampleTour);

        ResponseEntity<TourDto> response = controller.createTour(sampleTour);
        assertNotNull(response);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("Sample Tour", response.getBody().getName());

        verify(tourService, times(1)).createTour(sampleTour);
    }

    @Test
    void testUpdateTour() {
        UUID id = sampleTour.getId();
        when(tourService.updateTour(id, sampleTour)).thenReturn(sampleTour);

        ResponseEntity<TourDto> response = controller.updateTour(id, sampleTour);
        assertNotNull(response);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("Sample Tour", response.getBody().getName());

        verify(tourService, times(1)).updateTour(id, sampleTour);
    }

    @Test
    void testDeleteTour() {
        UUID id = sampleTour.getId();
        doNothing().when(tourService).deleteTour(id);

        ResponseEntity<Void> response = controller.deleteTour(id);
        assertEquals(204, response.getStatusCodeValue());

        verify(tourService, times(1)).deleteTour(id);
    }

    @Test
    void testGetHotTours() {
        when(tourService.getHotTours()).thenReturn(List.of(sampleTour));

        List<TourDto> result = controller.getHotTours();
        assertNotNull(result);
        assertEquals(1, result.size());

        verify(tourService, times(1)).getHotTours();
    }

    @Test
    void testSearchTours() {
        Page<TourDto> page = new PageImpl<>(List.of(sampleTour));
        when(tourService.searchTours(any(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(page);

        Page<TourDto> result = controller.searchTours(
                null, null, null, null, null, null, "hot", 0, 10
        );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        verify(tourService, times(1))
                .searchTours(null, null, null, null, null, null, "hot", 0, 10);
    }

    @Test
    void testGetFilteredTours() {
        FilterDto filter = new FilterDto();
        Page<TourDto> page = new PageImpl<>(List.of(sampleTour));
        when(tourService.getFilteredTours(anyInt(), anyInt(), anyString(), any(FilterDto.class)))
                .thenReturn(page);

        Page<TourDto> result = controller.getFilteredTours(0, 10, "hot", filter);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());

        verify(tourService, times(1)).getFilteredTours(0, 10, "hot", filter);
    }

    @Test
    void testGetAllDepartureCities() {
        when(tourService.getAllDepartureCities()).thenReturn(List.of("Kyiv", "Lviv"));

        List<String> result = controller.getAllDepartureCities();
        assertNotNull(result);
        assertEquals(2, result.size());

        verify(tourService, times(1)).getAllDepartureCities();
    }

    @Test
    void testGetAllArrivalCities() {
        when(tourService.getAllArrivalCities()).thenReturn(List.of("Paris", "Rome"));

        List<String> result = controller.getAllArrivalCities();
        assertNotNull(result);
        assertEquals(2, result.size());

        verify(tourService, times(1)).getAllArrivalCities();
    }
}

