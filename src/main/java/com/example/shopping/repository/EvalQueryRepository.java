package com.example.shopping.repository;

import com.example.shopping.entity.EvalQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EvalQueryRepository extends JpaRepository<EvalQuery, Long> {
}
