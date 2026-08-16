package ra.edu.it213_ss03_hw04_hoangminhquang_ptithn153.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ra.edu.it213_ss03_hw04_hoangminhquang_ptithn153.model.entity.Candidate;

@Repository
public interface CandidateRepository extends JpaRepository<Candidate, Long> {
}
