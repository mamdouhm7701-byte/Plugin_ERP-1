/* Reads sortable sales rows and rendered chart series without changing application data. */
package Plugin_ERP.System_Modules.Login.Coverage;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class SalesDashboardDetails {
    private final WebDriver driver;
    private final ScreenPage screen;
    private final WebDriverWait wait;

    public SalesDashboardDetails(WebDriver driver) {
        this.driver = driver;
        screen = new ScreenPage(driver);
        wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        wait.ignoring(StaleElementReferenceException.class);
    }

    public record Row(List<String> values, BigDecimal net) {}

    public List<Row> rows() {
        return wait.until(
                d -> {
                    var header =
                            screen.visibleElement(
                                    By.xpath("//th[starts-with(normalize-space(.),'الصافي')]"));
                    int index = Integer.parseInt(header.getDomAttribute("aria-colindex")) - 1;
                    var table = header.findElement(By.xpath("ancestor::table[1]"));
                    List<Row> result = new ArrayList<>();
                    for (var tr : table.findElements(By.cssSelector("tbody tr"))) {
                        if (!tr.isDisplayed()) continue;
                        var values =
                                tr.findElements(By.tagName("td")).stream()
                                        .map(WebElement::getText)
                                        .toList();
                        if (values.size() <= index || values.get(index).isBlank()) return null;
                        result.add(
                                new Row(
                                        values,
                                        new BigDecimal(values.get(index).replace(",", "").trim())));
                    }
                    return result.stream().map(Row::net).distinct().count() >= 3 ? result : null;
                });
    }

    public List<Row> sorted(boolean ascending) {
        screen.sortColumn("الصافي", ascending);
        screen.settled();
        return rows();
    }

    public String chart() {
        return wait.until(
                d -> {
                    var charts =
                            d.findElements(By.cssSelector(".apexcharts-canvas")).stream()
                                    .filter(WebElement::isDisplayed)
                                    .toList();
                    if (charts.size() > 1) throw new AssertionError("Duplicate sales charts");
                    if (charts.isEmpty()) return null;
                    return (String)
                            ((JavascriptExecutor) d)
                                    .executeScript(
                                            """
                                            const chart=arguments[0];
                                            const groups=[...chart.querySelectorAll('.apexcharts-series')];
                                            const series=groups.map(g=>[g.getAttribute('seriesName'),Array.from(g.querySelectorAll('[val]'),p=>p.getAttribute('val'))]);
                                            const labels=Array.from(chart.querySelectorAll('.apexcharts-legend-text,.apexcharts-xaxis-label,.apexcharts-datalabel'),n=>n.textContent.trim());
                                            if(!groups.some(g=>g.getBoundingClientRect().width>0 && g.getBoundingClientRect().height>0))return null;
                                            const instance=window.Apex?._chartInstances?.find(x=>x.chart?.el?.contains(chart))?.chart;
                                            const values=instance?.w?.globals?.series;
                                            if(!values?.length && !series.some(s=>s[1].length))return null;
                                            return JSON.stringify([labels,series,values]);
                                            """,
                                            charts.getFirst());
                });
    }
}
