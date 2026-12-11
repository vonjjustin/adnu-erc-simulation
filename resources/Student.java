package resources;

public class Student {
    private final String studentId;

    public Student(String studentId) {
        normalizeId(studentId);
        this.studentId = studentId.trim();
    }

    public static String normalizeId(String id) {
        if (id == null || id.isBlank() || id.chars().anyMatch(Character::isISOControl) || !id.trim().matches("[A-Za-z0-9][A-Za-z0-9_-]{0,31}")) {
            throw new IllegalArgumentException("Student ID must contain 1-32 letters, digits, hyphens or underscores.");
        }
        return id.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public String getStudentId() {
        return studentId;
    }
}