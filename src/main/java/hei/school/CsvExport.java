package hei.school;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Grades export for the registrar's office (opened in Excel, semicolon separator).
 */
@RestController
public class CsvExport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @GetMapping("/exports/grades.csv")
    public ResponseEntity<String> export() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT st.reference, st.full_name, st.email, st.cohort, e.title, e.deadline, s.submitted_at, s.raw_points, e.max_points, "
                        + "(s.submitted_at::date > e.deadline) AS late "
                        + "FROM submission s JOIN student st ON st.id = s.student_id JOIN exercise e ON e.id = s.exercise_id "
                        + "ORDER BY st.full_name, e.deadline");

        StringBuilder csv = new StringBuilder();
        csv.append("reference;etudiant;email;promotion;exercice;echeance;soumis_le;en_retard;note_sur_20\n");
        for (Map<String, Object> row : rows) {
            String note = "";
            if (row.get("raw_points") != null) {
                BigDecimal grade = gradeOutOf20((BigDecimal) row.get("raw_points"),
                        (BigDecimal) row.get("max_points"),
                        row.get("deadline") == null ? null : ((Date) row.get("deadline")).toLocalDate(),
                        ((Timestamp) row.get("submitted_at")).toLocalDateTime());
                note = grade.toPlainString().replace('.', ',');
            }
            csv.append(row.get("reference")).append(';')
                    .append(row.get("full_name")).append(';')
                    .append(row.get("email")).append(';')
                    .append(row.get("cohort")).append(';')
                    .append(row.get("title")).append(';')
                    .append(row.get("deadline") == null ? "" : row.get("deadline")).append(';')
                    .append(row.get("submitted_at")).append(';')
                    .append(Boolean.TRUE.equals(row.get("late")) ? "oui" : "non").append(';')
                    .append(note).append('\n');
        }

        return ResponseEntity.ok()
                .header("Content-Type", "text/csv; charset=UTF-8")
                .header("Content-Disposition", "attachment; filename=\"notes-kilasy.csv\"")
                .body(csv.toString());
    }

    private static final BigDecimal GRADE_SCALE = new BigDecimal("20");

    private static final BigDecimal PENALTY_PER_DAY = new BigDecimal("0.10");

    private static final int MAX_PENALTY_DAYS = 5;

    // Jours de retard entamés : 0 si la soumission est rendue le jour de
    // l'échéance ou avant, sinon le nombre de jours écoulés depuis l'échéance.
    private static int daysLate(LocalDate deadline, LocalDateTime submittedAt) {
        if (deadline == null || !submittedAt.toLocalDate().isAfter(deadline)) {
            return 0;
        }
        return (int) ChronoUnit.DAYS.between(deadline, submittedAt.toLocalDate());
    }

    // Note sur 20, moins 10 % par jour de retard entamé, plafonnée à -50 %,
    // et jamais négative.
    private static BigDecimal gradeOutOf20(BigDecimal rawPoints, BigDecimal maxPoints,
            LocalDate deadline, LocalDateTime submittedAt) {
        int days = Math.min(daysLate(deadline, submittedAt), MAX_PENALTY_DAYS);
        BigDecimal factor = BigDecimal.ONE
                .subtract(PENALTY_PER_DAY.multiply(BigDecimal.valueOf(days)));
        BigDecimal grade = rawPoints.multiply(GRADE_SCALE)
                .divide(maxPoints, 10, RoundingMode.HALF_UP)
                .multiply(factor)
                .setScale(1, RoundingMode.HALF_UP);
        return grade.signum() < 0 ? BigDecimal.ZERO.setScale(1) : grade;
    }
}
