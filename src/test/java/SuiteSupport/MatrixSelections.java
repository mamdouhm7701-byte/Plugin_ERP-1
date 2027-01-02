/* شرح الملف: يحدد هل الاختيار تشغيل متعدد الجولات، ويجهز مشغله بنفس الاختيار ومجلد الأدلة. */
package SuiteSupport;

import java.nio.file.Path;

final class MatrixSelections {
    private MatrixSelections() {}

    /** Returns null when the selection is an ordinary single-branch run. */
    static BusinessMatrixSuiteListener listener(BusinessRunDialog.Selection choice, Path output) {
        if (choice.level().equals("XML:" + SalesListActivityMatrixListener.FILE))
            return new SalesListActivityMatrixListener() {
                @Override
                BusinessRunDialog.Selection choose() {
                    return choice;
                }

                @Override
                Path outputDirectory() {
                    return output;
                }
            };
        String sprint = choice.level().replaceFirst("^XML:", "");
        if (!SprintMatrixListener.isSprint(sprint)) return null;
        return new SprintMatrixListener(sprint) {
            @Override
            BusinessRunDialog.Selection choose() {
                return choice;
            }

            @Override
            Path outputDirectory() {
                return output;
            }
        };
    }
}
