package com.magalift.operador.repository;

import com.magalift.operador.domain.OperadorStatusLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OperadorStatusLogRepository extends JpaRepository<OperadorStatusLog, Long> {

    List<OperadorStatusLog> findByMatriculaOrderByTimestampDesc(String matricula);
}
