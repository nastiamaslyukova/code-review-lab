import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ShiftPlanFixed {

    private static final double MAX_SHIFT_HOURS = 10.0;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final List<String> LOG = Collections.synchronizedList(new ArrayList<>());

    private ShiftPlanFixed() {
    }

    public static void main(String[] args) {
        // Характеризующий тест на исходном наборе при need = 2:
        // в ShiftPlanLegacy оставались Иванов (11.0 отсеян), Петров (0.0 подходит),
        // Сидоров (admitted=false отсеян), Козлов (8.0 подходит) -> первые 2: "Петров; Козлов; "
        List<Brigade> sampleBrigades = List.of(
                new Brigade("Иванов", 11.0, true),
                new Brigade("Петров", 0.0, true),
                new Brigade("Сидоров", 4.5, false),
                new Brigade("Козлов", 8.0, true)
        );
        String actualSample = buildShiftPlan(sampleBrigades, 2, "наряд_тест.txt");
        check("Характеризующий кейс (need=2)", "Петров; Козлов; ".equals(actualSample));

        // Самопроверка 2: фильтрация по часам смены и допуску
        List<Brigade> eligible = filterEligibleBrigades(sampleBrigades);
        check("Отбор только допущенных бригад с часами <= 10.0",
                eligible.size() == 2
                        && "Петров".equals(eligible.get(0).lastName)
                        && "Козлов".equals(eligible.get(1).lastName));

        // Самопроверка 3: исключение при недостатке доступных бригад
        boolean caughtNotEnough = false;
        try {
            buildShiftPlan(sampleBrigades, 3, "наряд_тест.txt");
        } catch (IllegalArgumentException ex) {
            caughtNotEnough = true;
        }
        check("Ошибка при need больше числа доступных бригад", caughtNotEnough);

        // Самопроверка 4: исключение при некорректном need (<= 0)
        boolean caughtInvalidNeed = false;
        try {
            buildShiftPlan(sampleBrigades, 0, "наряд_тест.txt");
        } catch (IllegalArgumentException ex) {
            caughtInvalidNeed = true;
        }
        check("Ошибка при неположительном need", caughtInvalidNeed);

        // Самопроверка 5: запись файла наряда и ведение журнала без падения
        int logSizeBefore = LOG.size();
        String planOne = buildShiftPlan(sampleBrigades, 1, "наряд_тест.txt");
        check("Формирование наряда и запись в журнал",
                "Петров; ".equals(planOne) && LOG.size() == logSizeBefore + 1);
    }

    public static String buildShiftPlan(List<Brigade> brigades, int need, String fileName) {
        if (brigades == null) {
            throw new IllegalArgumentException("Список бригад не должен быть null");
        }
        if (need <= 0) {
            throw new IllegalArgumentException("Требуемое число бригад должно быть больше нуля");
        }

        List<Brigade> eligible = filterEligibleBrigades(brigades);
        if (eligible.size() < need) {
            throw new IllegalArgumentException(
                    "Недостаточно подходящих бригад: нужно " + need + ", доступно " + eligible.size()
            );
        }

        String plan = formatShiftPlan(eligible, need);
        writePlanToFile(plan, fileName);
        recordLog(LocalDate.now().format(DATE_FORMATTER) + " наряд сформирован");
        return plan;
    }

    public static List<Brigade> filterEligibleBrigades(List<Brigade> brigades) {
        List<Brigade> result = new ArrayList<>();
        for (Brigade brigade : brigades) {
            if (brigade == null) {
                continue;
            }
            if (brigade.hoursPerShift <= MAX_SHIFT_HOURS && brigade.admitted) {
                result.add(brigade);
            }
        }
        return result;
    }

    private static String formatShiftPlan(List<Brigade> eligible, int need) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < need; i++) {
            sb.append(eligible.get(i).lastName).append("; ");
        }
        return sb.toString();
    }

    private static void writePlanToFile(String content, String fileName) {
        try (FileWriter writer = new FileWriter(fileName, StandardCharsets.UTF_8)) {
            writer.write(content);
        } catch (IOException e) {
            throw new IllegalStateException("Ошибка записи наряда в файл: " + fileName, e);
        }
    }

    private static void recordLog(String logEntry) {
        LOG.add(logEntry);
    }

    private static void check(String checkName, boolean isPassed) {
        if (isPassed) {
            System.out.println("[OK] " + checkName);
        } else {
            System.out.println("[FAIL] " + checkName);
            throw new AssertionError("Проверка не пройдена: " + checkName);
        }
    }
}

class Brigade {
    final String lastName;
    final double hoursPerShift;
    final boolean admitted;

    Brigade(String lastName, double hoursPerShift, boolean admitted) {
        this.lastName = lastName;
        this.hoursPerShift = hoursPerShift;
        this.admitted = admitted;
    }
}
