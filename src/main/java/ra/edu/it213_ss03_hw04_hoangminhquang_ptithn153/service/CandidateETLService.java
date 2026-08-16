package ra.edu.it213_ss03_hw04_hoangminhquang_ptithn153.service;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ra.edu.it213_ss03_hw04_hoangminhquang_ptithn153.model.dto.CandidateExtraction;
import ra.edu.it213_ss03_hw04_hoangminhquang_ptithn153.model.entity.Candidate;
import ra.edu.it213_ss03_hw04_hoangminhquang_ptithn153.repository.CandidateRepository;

import java.util.regex.Pattern;

@Service
public class CandidateETLService {

    private static final Pattern EMAIL_REGEX = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");

    private final ChatModel chatModel;
    private final CandidateRepository candidateRepository;

    public CandidateETLService(ChatModel chatModel, CandidateRepository candidateRepository) {
        this.chatModel = chatModel;
        this.candidateRepository = candidateRepository;
    }

    public Candidate processResume(String resumeText) {
        BeanOutputConverter<CandidateExtraction> converter = new BeanOutputConverter<>(CandidateExtraction.class);

        String promptString = """
            Bạn là chuyên gia nhân sự bóc tách CV. Hãy trích xuất thông tin từ CV dưới đây:
            --- CV ---
            %s
            --- YÊU CẦU ---
            Chỉ trả về JSON thuần, không bọc trong ```json, không thêm giải thích.
            %s
            """.formatted(resumeText, converter.getFormat());

        String responseText = chatModel.call(new Prompt(promptString)).getResult().getOutput().getText();
        CandidateExtraction extracted = converter.convert(responseText);

        validateCandidateData(extracted);

        return saveCandidate(extracted);
    }

    private void validateCandidateData(CandidateExtraction data) {
        if (data == null) {
            throw new IllegalArgumentException("Dữ liệu trích xuất từ CV rỗng.");
        }
        if (data.fullName() == null || data.fullName().trim().isEmpty()) {
            throw new IllegalArgumentException("Họ tên ứng viên không được để trống.");
        }
        if (data.email() == null || !EMAIL_REGEX.matcher(data.email()).matches()) {
            throw new IllegalArgumentException("Email không đúng định dạng: " + data.email());
        }
        if (data.yearsExperience() < 0) {
            throw new IllegalArgumentException("Số năm kinh nghiệm không thể nhỏ hơn 0.");
        }
    }

    @Transactional
    public Candidate saveCandidate(CandidateExtraction data) {
        Candidate candidate = new Candidate(
                data.fullName(),
                data.phone(),
                data.email(),
                data.skills(),
                data.yearsExperience()
        );
        return candidateRepository.save(candidate);
    }
}
