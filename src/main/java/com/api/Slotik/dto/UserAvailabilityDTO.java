package com.api.Slotik.dto;

import lombok.Data;

@Data
public class UserAvailabilityDTO {
    private DayAvailabilityDTO monday;
    private DayAvailabilityDTO tuesday;
    private DayAvailabilityDTO wednesday;
    private DayAvailabilityDTO thursday;
    private DayAvailabilityDTO friday;
    private DayAvailabilityDTO saturday;
    private DayAvailabilityDTO sunday;

    public UserAvailabilityDTO(DayAvailabilityDTO monday, DayAvailabilityDTO tuesday,
                               DayAvailabilityDTO wednesday, DayAvailabilityDTO thursday,
                               DayAvailabilityDTO friday, DayAvailabilityDTO saturday,
                               DayAvailabilityDTO sunday) {
        this.monday = monday;
        this.tuesday = tuesday;
        this.wednesday = wednesday;
        this.thursday = thursday;
        this.friday = friday;
        this.saturday = saturday;
        this.sunday = sunday;
    }
}
