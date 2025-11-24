package com.api.Slotik.dto;

import lombok.Data;

@Data
public class DayAvailabilityDTO {
    private String start;
    private String end;
    private boolean isChecked;

    public DayAvailabilityDTO(String start, String end, boolean isChecked) {
        this.start = start;
        this.end = end;
        this.isChecked = isChecked;
    }
}