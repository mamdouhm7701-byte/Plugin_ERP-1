/* شرح الملف: يختصر المقارنات الناجحة المتتالية في كل مرحلة، ويحتفظ بالخطوات الفعلية والفشل وأدلته. */
package Plugin_ERP.Util.Allur;

import io.qameta.allure.model.Parameter;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StepResult;
import java.util.ArrayList;
import java.util.List;

final class ComparisonReportSteps {
    private static final String CHECK = "report.internal.check";
    private static final String NUMBER = "report.internal.number";

    private ComparisonReportSteps() {}

    static StepResult mark(StepResult step, String label, boolean numeric) {
        step.getParameters()
                .add(
                        new Parameter()
                                .setName(numeric ? NUMBER : CHECK)
                                .setValue(label == null ? "" : label));
        return step;
    }

    static List<StepResult> compact(List<StepResult> steps) {
        var result = new ArrayList<StepResult>();
        var passed = new ArrayList<StepResult>();
        var labels = new ArrayList<Parameter>();
        for (StepResult step : steps) {
            step.setSteps(compactChildren(step.getSteps()));
            var marker =
                    step.getParameters().stream()
                            .filter(p -> CHECK.equals(p.getName()) || NUMBER.equals(p.getName()))
                            .findFirst();
            if (marker.isPresent())
                step.setParameters(
                        step.getParameters().stream()
                                .filter(
                                        p ->
                                                !CHECK.equals(p.getName())
                                                        && !NUMBER.equals(p.getName()))
                                .toList());
            if (marker.isPresent()
                    && step.getStatus() == Status.PASSED
                    && step.getSteps().isEmpty()
                    && step.getAttachments().isEmpty()
                    && step.getParameters().isEmpty()) {
                passed.add(step);
                labels.add(marker.orElseThrow());
            } else {
                flush(result, passed, labels);
                result.add(step);
            }
        }
        flush(result, passed, labels);
        return result;
    }

    private static List<StepResult> compactChildren(List<StepResult> steps) {
        return steps.isEmpty() ? steps : compact(steps);
    }

    private static void flush(
            List<StepResult> output, List<StepResult> passed, List<Parameter> labels) {
        if (passed.isEmpty()) return;
        boolean numeric = labels.stream().allMatch(p -> NUMBER.equals(p.getName()));
        String name = numeric ? "تمت مطابقة الأرقام اللي اتراجعت" : "نجحت عمليات التحقق";
        if (passed.size() == 1 && !labels.getFirst().getValue().isBlank())
            name = "تم التحقق — " + labels.getFirst().getValue();
        else if (passed.size() > 1) name += " (" + passed.size() + ")";
        output.add(
                new StepResult()
                        .setName(name)
                        .setStatus(Status.PASSED)
                        .setStart(passed.getFirst().getStart())
                        .setStop(passed.getLast().getStop()));
        passed.clear();
        labels.clear();
    }
}
