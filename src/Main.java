import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ==================== 1. Класс Meeting ====================
class Meeting {
    private String title;
    private String description;
    private int usersLimit;
    private LocalDate startDate;
    private LocalTime startTimeFrom;
    private LocalTime startTimeTo;
    private LocalDateTime registrationAvailableUntil;

    public Meeting() {
    }

    public Meeting(String title, String description, int usersLimit,
                   LocalDate startDate, LocalTime startTimeFrom,
                   LocalTime startTimeTo, LocalDateTime registrationAvailableUntil) {
        this.title = title;
        this.description = description;
        this.usersLimit = usersLimit;
        this.startDate = startDate;
        this.startTimeFrom = startTimeFrom;
        this.startTimeTo = startTimeTo;
        this.registrationAvailableUntil = registrationAvailableUntil;
    }

    // Геттеры и сеттеры
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getUsersLimit() { return usersLimit; }
    public void setUsersLimit(int usersLimit) { this.usersLimit = usersLimit; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalTime getStartTimeFrom() { return startTimeFrom; }
    public void setStartTimeFrom(LocalTime startTimeFrom) { this.startTimeFrom = startTimeFrom; }

    public LocalTime getStartTimeTo() { return startTimeTo; }
    public void setStartTimeTo(LocalTime startTimeTo) { this.startTimeTo = startTimeTo; }

    public LocalDateTime getRegistrationAvailableUntil() { return registrationAvailableUntil; }
    public void setRegistrationAvailableUntil(LocalDateTime registrationAvailableUntil) {
        this.registrationAvailableUntil = registrationAvailableUntil;
    }

    @Override
    public String toString() {
        return "Meeting{" +
                "title='" + title + '\'' +
                ", description='" + description + '\'' +
                ", usersLimit=" + usersLimit +
                ", startDate=" + startDate +
                ", startTimeFrom=" + startTimeFrom +
                ", startTimeTo=" + startTimeTo +
                ", registrationAvailableUntil=" + registrationAvailableUntil +
                '}';
    }
}

// ==================== 2. Класс ReflectionSerializer ====================
class ReflectionSerializer {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    public static String serialize(Object object) {
        if (object == null) {
            return "";
        }
        Class<?> clazz = object.getClass();
        Field[] fields = clazz.getDeclaredFields();
        StringBuilder sb = new StringBuilder();

        for (Field field : fields) {
            if (Modifier.isStatic(field.getModifiers()) || Modifier.isTransient(field.getModifiers())) {
                continue;
            }
            field.setAccessible(true);
            try {
                Object value = field.get(object);
                String formattedValue = formatValue(value);
                sb.append("'").append(field.getName()).append("'='")
                        .append(formattedValue).append("'").append("\n");
            } catch (IllegalAccessException e) {
                throw new RuntimeException("Cannot access field: " + field.getName(), e);
            }
        }
        return sb.toString();
    }

    private static String formatValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof LocalDate) {
            return ((LocalDate) value).format(DATE_FMT);
        }
        if (value instanceof LocalTime) {
            return ((LocalTime) value).format(TIME_FMT);
        }
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(DATETIME_FMT);
        }
        return value.toString();
    }
}

// ==================== 3. Класс ReflectionDeserializer ====================
class ReflectionDeserializer {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static final Pattern LINE_PATTERN = Pattern.compile("^'([^']*)'='(.*)'$");

    public static Object deserialize(String serializedData, String className) {
        try {
            Class<?> clazz = Class.forName(className);
            Constructor<?> constructor = clazz.getDeclaredConstructor();
            constructor.setAccessible(true);
            Object instance = constructor.newInstance();

            String[] lines = serializedData.split("\n");
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty()) continue;

                Matcher matcher = LINE_PATTERN.matcher(line);
                if (!matcher.matches()) continue;

                String fieldName = matcher.group(1);
                String rawValue = matcher.group(2);

                Field field = clazz.getDeclaredField(fieldName);
                field.setAccessible(true);
                Object converted = convertValue(rawValue, field.getType());
                field.set(instance, converted);
            }
            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Deserialization error: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object convertValue(String value, Class<?> type) {
        if (type == String.class) return value;
        if (type == int.class || type == Integer.class) return Integer.parseInt(value);
        if (type == long.class || type == Long.class) return Long.parseLong(value);
        if (type == double.class || type == Double.class) return Double.parseDouble(value);
        if (type == boolean.class || type == Boolean.class) return Boolean.parseBoolean(value);
        if (type == LocalDate.class) return LocalDate.parse(value, DATE_FMT);
        if (type == LocalTime.class) return LocalTime.parse(value, TIME_FMT);
        if (type == LocalDateTime.class) return LocalDateTime.parse(value, DATETIME_FMT);
        if (type.isEnum()) return Enum.valueOf((Class<? extends Enum>) type, value);
        throw new IllegalArgumentException("Unsupported field type: " + type.getName());
    }
}

// ==================== 4. Главный класс Main ====================
public class Main {
    public static void main(String[] args) throws IOException {
        // Создаём директорию data рядом с приложением
        Path dataDir = Paths.get("data");
        Files.createDirectories(dataDir);

        String fileName = (args.length > 0) ? args[0] : "test.meeting";
        String className = (args.length > 1) ? args[1] : "Meeting";
        Path filePath = dataDir.resolve(fileName);

        // Если файла ещё нет — создаём начальный объект и сохраняем его в файл
        if (!Files.exists(filePath)) {
            Meeting initial = new Meeting(
                    "Test meeting",
                    "Description of test meeting",
                    45,
                    LocalDate.of(2023, 8, 20),
                    LocalTime.of(10, 0, 0),
                    LocalTime.of(18, 0, 0),
                    LocalDateTime.of(2023, 8, 19, 10, 45, 30)
            );
            String serialized = ReflectionSerializer.serialize(initial);
            Files.writeString(filePath, serialized, StandardCharsets.UTF_8);
            System.out.println("Initial file created: " + filePath);
        }

        // 1) Загружаем объект из файла и десериализуем
        String contentFromFile = Files.readString(filePath, StandardCharsets.UTF_8);
        System.out.println("\n--- Serialized content read from file ---");
        System.out.println(contentFromFile);

        Meeting loaded = (Meeting) ReflectionDeserializer.deserialize(contentFromFile, className);
        System.out.println("--- Deserialized object ---");
        System.out.println(loaded);

        // 2) Изменяем объект через сеттеры
        loaded.setTitle("Updated meeting");
        loaded.setDescription("Updated description");
        loaded.setUsersLimit(100);
        loaded.setStartDate(LocalDate.of(2024, 9, 25));
        loaded.setStartTimeFrom(LocalTime.of(11, 30, 0));
        loaded.setStartTimeTo(LocalTime.of(19, 45, 0));
        loaded.setRegistrationAvailableUntil(LocalDateTime.of(2024, 9, 24, 9, 15, 0));
        System.out.println("\n--- Object after setters ---");
        System.out.println(loaded);

        // 3) Повторно сериализуем и сохраняем в файл
        String newSerialized = ReflectionSerializer.serialize(loaded);
        Files.writeString(filePath, newSerialized, StandardCharsets.UTF_8);
        System.out.println("\n--- Serialized content saved back to file ---");
        System.out.println(newSerialized);

        // Дополнительная проверка: читаем сохранённый файл и десериализуем снова
        String verifyContent = Files.readString(filePath, StandardCharsets.UTF_8);
        Meeting verified = (Meeting) ReflectionDeserializer.deserialize(verifyContent, className);
        System.out.println("--- Verify after reload ---");
        System.out.println(verified);
    }
}