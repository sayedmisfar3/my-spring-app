package com.clinic.service;

import com.clinic.model.Vitals;
import java.util.List;

public interface VitalsService {
    Vitals recordVitals(Vitals vitals);
    List<Vitals> getVitalsHistoryByPatientId(Long patientId);
}