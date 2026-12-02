package com.clinic.queuemanagement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Maps {@code queue_counters}, holding the last issued clinic-wide queue number per clinic date.
 */
@Entity
@Table(name = "queue_counters")
public class QueueCounter {

    @Id
    @Column(name = "queue_date", nullable = false)
    private LocalDate queueDate;

    @Column(name = "last_issued_number", nullable = false)
    private Integer lastIssuedNumber;

    public QueueCounter() {
    }

    public QueueCounter(LocalDate queueDate, Integer lastIssuedNumber) {
        this.queueDate = queueDate;
        this.lastIssuedNumber = lastIssuedNumber;
    }

    public LocalDate getQueueDate() {
        return queueDate;
    }

    public void setQueueDate(LocalDate queueDate) {
        this.queueDate = queueDate;
    }

    public Integer getLastIssuedNumber() {
        return lastIssuedNumber;
    }

    public void setLastIssuedNumber(Integer lastIssuedNumber) {
        this.lastIssuedNumber = lastIssuedNumber;
    }
}
