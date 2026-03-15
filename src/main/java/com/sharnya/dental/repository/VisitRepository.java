package com.sharnya.dental.repository;

import com.sharnya.dental.model.Visit;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface VisitRepository extends MongoRepository<Visit, String> {
    List<Visit> findByPatientIdOrderByVisitDateDesc(String patientId);
    List<Visit> findByNextVisitDateIsNotNull();
}
