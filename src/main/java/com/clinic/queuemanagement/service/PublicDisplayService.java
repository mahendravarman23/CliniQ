package com.clinic.queuemanagement.service;

import com.clinic.queuemanagement.dto.PublicDisplayResponse;
import com.clinic.queuemanagement.dto.PublicDoctorQueueDto;
import com.clinic.queuemanagement.repository.PublicDisplayRepository;
import com.clinic.queuemanagement.repository.PublicDisplayRepository.PublicQueueRow;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the privacy-safe public display snapshot showing each doctor's active
 * queue number and next three waiting numbers for the current clinic day.
 */
@Service
public class PublicDisplayService {

    private static final int MAX_NEXT_WAITING = 3;

    private final PublicDisplayRepository publicDisplayRepository;
    private final ZoneId clinicZone;

    public PublicDisplayService(PublicDisplayRepository publicDisplayRepository,
                                @Value("${clinic.timezone:Asia/Kolkata}") String timezone) {
        this.publicDisplayRepository = publicDisplayRepository;
        this.clinicZone = ZoneId.of(timezone);
    }

    public PublicDisplayResponse getCurrentDisplay() {
        LocalDate today = LocalDate.now(clinicZone);
        List<PublicQueueRow> rows = publicDisplayRepository.fetchActiveAndWaitingRows();

        Map<Long, DoctorAccumulator> grouped = new LinkedHashMap<>();
        for (PublicQueueRow row : rows) {
            DoctorAccumulator acc = grouped.computeIfAbsent(
                    row.doctorId(),
                    id -> new DoctorAccumulator(id, row.doctorLabel())
            );
            if (row.queueNumber() == null || !today.equals(row.queueDate())) {
                continue;
            }
            if ("IN_PROGRESS".equals(row.status()) && acc.currentNumber == null) {
                acc.currentNumber = row.queueNumber();
            } else if ("WAITING".equals(row.status())) {
                acc.waitingNumbers.add(row.queueNumber());
            }
        }

        List<PublicDoctorQueueDto> doctors = grouped.values().stream()
                .map(acc -> {
                    List<Integer> nextThree = acc.waitingNumbers.stream()
                            .sorted(Comparator.naturalOrder())
                            .limit(MAX_NEXT_WAITING)
                            .toList();
                    return new PublicDoctorQueueDto(
                            acc.doctorId,
                            acc.doctorLabel,
                            acc.currentNumber,
                            nextThree
                    );
                })
                .toList();

        return new PublicDisplayResponse(today, Instant.now(), doctors);
    }

    private static final class DoctorAccumulator {
        private final Long doctorId;
        private final String doctorLabel;
        private Integer currentNumber;
        private final List<Integer> waitingNumbers = new ArrayList<>();

        private DoctorAccumulator(Long doctorId, String doctorLabel) {
            this.doctorId = doctorId;
            this.doctorLabel = doctorLabel;
        }
    }
}
