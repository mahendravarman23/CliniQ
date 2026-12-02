package com.clinic.queuemanagement.repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Reads non-personal queue display rows exclusively from the public MySQL view.
 */
public interface PublicDisplayRepository {

    List<PublicQueueRow> fetchActiveAndWaitingRows();

    record PublicQueueRow(
            Long doctorId,
            String doctorLabel,
            LocalDate queueDate,
            Integer queueNumber,
            String status) {
    }
}
