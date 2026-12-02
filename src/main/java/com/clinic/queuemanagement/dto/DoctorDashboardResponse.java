package com.clinic.queuemanagement.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Full dashboard snapshot for an authenticated doctor's own queue.
 */
public class DoctorDashboardResponse {

    private final Long doctorId;
    private final String doctorLabel;
    private final LocalDate queueDate;
    private final StaffQueueItemResponse currentPatient;
    private final List<StaffQueueItemResponse> waitingQueue;
    private final List<StaffQueueItemResponse> completedToday;
    private final List<StaffQueueItemResponse> allToday;

    public DoctorDashboardResponse(Long doctorId,
                                   String doctorLabel,
                                   LocalDate queueDate,
                                   StaffQueueItemResponse currentPatient,
                                   List<StaffQueueItemResponse> waitingQueue,
                                   List<StaffQueueItemResponse> completedToday,
                                   List<StaffQueueItemResponse> allToday) {
        this.doctorId = doctorId;
        this.doctorLabel = doctorLabel;
        this.queueDate = queueDate;
        this.currentPatient = currentPatient;
        this.waitingQueue = waitingQueue;
        this.completedToday = completedToday;
        this.allToday = allToday;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public String getDoctorLabel() {
        return doctorLabel;
    }

    public LocalDate getQueueDate() {
        return queueDate;
    }

    public StaffQueueItemResponse getCurrentPatient() {
        return currentPatient;
    }

    public List<StaffQueueItemResponse> getWaitingQueue() {
        return waitingQueue;
    }

    public List<StaffQueueItemResponse> getCompletedToday() {
        return completedToday;
    }

    public List<StaffQueueItemResponse> getAllToday() {
        return allToday;
    }
}
