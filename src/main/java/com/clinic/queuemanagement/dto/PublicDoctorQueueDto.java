package com.clinic.queuemanagement.dto;

import java.util.List;

/**
 * Privacy-safe public representation of a single doctor's queue.
 * Contains only the doctor's public label and queue numbers—never patient details.
 */
public class PublicDoctorQueueDto {

    private final Long doctorId;
    private final String doctorLabel;
    private final Integer currentNumber;
    private final List<Integer> nextThreeNumbers;

    public PublicDoctorQueueDto(Long doctorId,
                                String doctorLabel,
                                Integer currentNumber,
                                List<Integer> nextThreeNumbers) {
        this.doctorId = doctorId;
        this.doctorLabel = doctorLabel;
        this.currentNumber = currentNumber;
        this.nextThreeNumbers = nextThreeNumbers;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getDoctorLabel() {
        return doctorLabel;
    }

    public Integer getCurrentNumber() {
        return currentNumber;
    }

    public List<Integer> getNextThreeNumbers() {
        return nextThreeNumbers;
    }
}
