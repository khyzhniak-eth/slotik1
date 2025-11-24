package com.api.Slotik.model;
import jakarta.persistence.*;
import lombok.Data;

import java.util.UUID;


@Entity
@Data
public class UserAvailability {

    @Id
    @Column(unique = true, nullable = false)
    private String id = UUID.randomUUID().toString();

    private String calendarId;

    private boolean mondayAvailable;
    @Column(columnDefinition = "LONGTEXT")
    private String mondayStart;
    @Column(columnDefinition = "LONGTEXT")
    private String mondayEnd;

    private boolean tuesdayAvailable;
    @Column(columnDefinition = "LONGTEXT")
    private String tuesdayStart;
    @Column(columnDefinition = "LONGTEXT")
    private String tuesdayEnd;

    private boolean wednesdayAvailable;
    @Column(columnDefinition = "LONGTEXT")
    private String wednesdayStart;
    @Column(columnDefinition = "LONGTEXT")
    private String wednesdayEnd;

    private boolean thursdayAvailable;
    @Column(columnDefinition = "LONGTEXT")
    private String thursdayStart;
    @Column(columnDefinition = "LONGTEXT")
    private String thursdayEnd;

    private boolean fridayAvailable;
    @Column(columnDefinition = "LONGTEXT")
    private String fridayStart;
    @Column(columnDefinition = "LONGTEXT")
    private String fridayEnd;

    private boolean saturdayAvailable;
    @Column(columnDefinition = "LONGTEXT")
    private String saturdayStart;
    @Column(columnDefinition = "LONGTEXT")
    private String saturdayEnd;

    private boolean sundayAvailable;
    @Column(columnDefinition = "LONGTEXT")
    private String sundayStart;
    @Column(columnDefinition = "LONGTEXT")
    private String sundayEnd;
}