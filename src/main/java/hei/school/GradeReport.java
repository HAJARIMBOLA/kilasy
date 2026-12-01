package hei.school;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Grade transcript of a student.
 */
@Component
public class GradeReport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public Map<String, Object> build(long studentId) {
        List<Map<String, Object>> students = jdbcTemplate.queryForList("SELECT * FROM student WHERE id = ?", studentId);
        if (students.isEmpty()) {
            return null;
        }
        Map<String, Object> student = students.get(0);

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT e.title, e.deadline, e.max_points, e.duration_minutes, xs.started_at, "
                        + "s.id AS submission_id, s.submitted_at, s.raw_points, s.feedback "
                        + "FROM exercise e "
                        + "LEFT JOIN exercise_start xs ON xs.exercise_id = e.id AND xs.student_id = ? "
                        + "LEFT JOIN submission s ON s.exercise_id = e.id AND s.student_id = ? "
                        + "ORDER BY e.deadline NULLS LAST, e.title",
                studentId, studentId);

        List<Map<String, Object>> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int graded = 0;
        for (Map<String, Object> row : rows) {
            Map<String, Object> line = new LinkedHashMap<>();
            LocalDate deadline = row.get("deadline") == null ? null
                    : ((Date) row.get("deadline")).toLocalDate();
            Integer duration = (Integer) row.get("duration_minutes");
            LocalDateTime startedAt = row.get("started_at") == null ? null
                    : ((Timestamp) row.get("started_at")).toLocalDateTime();
            LocalDateTime submittedAt = row.get("submitted_at") == null ? null
                    : ((Timestamp) row.get("submitted_at")).toLocalDateTime();
            line.put("exercise", row.get("title"));
            line.put("deadline", deadline);
            if (duration != null) {
                line.put("durationMinutes", duration);
                line.put("startedAt", startedAt);
                if (startedAt != null) {
                    LocalDateTime end = submittedAt == null ? LocalDateTime.now() : submittedAt;
                    line.put("timeUsedMinutes", Math.max(0, ChronoUnit.MINUTES.between(startedAt, end)));
                }
            }

            if (row.get("submission_id") == null) {
                if (deadline != null && deadline.isBefore(LocalDate.now())) {
                    line.put("status", "NON RENDU");
                } else {
                    line.put("status", "À RENDRE");
                }
                line.put("grade", null);
            } else {
                line.put("submittedAt", submittedAt);
                line.put("late", deadline != null && submittedAt.toLocalDate().isAfter(deadline));
                if (row.get("raw_points") == null) {
                    line.put("status", "EN ATTENTE DE CORRECTION");
                    line.put("grade", null);
                } else {
                    BigDecimal raw = (BigDecimal) row.get("raw_points");
                    BigDecimal max = (BigDecimal) row.get("max_points");
                    BigDecimal grade = gradeOutOf20(raw, max, deadline, submittedAt);
                    line.put("status", "CORRIGÉ");
                    line.put("grade", grade);
                    line.put("feedback", row.get("feedback"));
                    total = total.add(grade);
                    graded++;
                }
            }
            lines.add(line);
        }

        Map<String, Object> report = new LinkedHashMap<>();
        report.put("reference", student.get("reference"));
        report.put("student", student.get("full_name"));
        report.put("email", student.get("email"));
        report.put("cohort", student.get("cohort"));
        report.put("exercises", lines);
        report.put("average", graded == 0 ? null : total.divide(new BigDecimal(graded), 2, RoundingMode.HALF_UP));
        return report;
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
