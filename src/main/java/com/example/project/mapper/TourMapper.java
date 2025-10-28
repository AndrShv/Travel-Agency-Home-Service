package com.example.project.mapper;

import com.example.project.dto.TourDto;
import com.example.project.entity.Tour;
import com.example.project.enums.HotelType;
import com.example.project.enums.TourType;
import com.example.project.enums.TransferType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface TourMapper {

    // Entity → DTO
    @Mapping(target = "tourType", source = "tourType", qualifiedByName = "enumToString")
    @Mapping(target = "transferType", source = "transferType", qualifiedByName = "enumToString")
    @Mapping(target = "hotelType", source = "hotelType", qualifiedByName = "enumToString")
    TourDto toDto(Tour tour);

    // DTO → Entity
    @Mapping(target = "tourType", source = "tourType", qualifiedByName = "stringToTourType")
    @Mapping(target = "transferType", source = "transferType", qualifiedByName = "stringToTransferType")
    @Mapping(target = "hotelType", source = "hotelType", qualifiedByName = "stringToHotelType")
    Tour toEntity(TourDto dto);

    // ===== Converters =====
    @Named("enumToString")
    default String enumToString(Enum<?> e) {
        return e == null ? null : e.name();
    }

    @Named("stringToTourType")
    default TourType stringToTourType(String value) {
        return value == null ? null : TourType.valueOf(value);
    }

    @Named("stringToTransferType")
    default TransferType stringToTransferType(String value) {
        return value == null ? null : TransferType.valueOf(value);
    }

    @Named("stringToHotelType")
    default HotelType stringToHotelType(String value) {
        return value == null ? null : HotelType.valueOf(value);
    }
}
