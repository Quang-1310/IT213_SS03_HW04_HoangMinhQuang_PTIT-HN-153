package ra.edu.it213_ss03_hw04_hoangminhquang_ptithn153.model.dto;

import java.util.List;

public record CandidateExtraction(
        String fullName,
        String phone,
        String email,
        List<String> skills,
        int yearsExperience
) {}
