/* شرح الملف: يراجع أن اختيار تاريخ نهاية التقرير يصل لحقل النهاية الصحيح في الشكلين الموجودين بالشاشات، ويفهم صيغ كتابة «إلى»، ولا يخلط حقل التاريخ وحده بحقل التاريخ والوقت. لا يفتح البرنامج. */
package Plugin_ERP.System_Modules.Login.Coverage;

import java.io.StringReader;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.*;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

public final class ReportCatalogueDateLocatorTest {
    private NodeList select(String xml, String label) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        var document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        String xpath =
                ReportCataloguePage.dateLocator(label).toString().substring("By.xpath: ".length());
        return (NodeList)
                XPathFactory.newInstance()
                        .newXPath()
                        .evaluate(xpath, document, XPathConstants.NODESET);
    }

    @Test
    public void selectsLegacyNamedDateFieldAndDeduplicatesItsMatchingLabel() throws Exception {
        var nodes =
                select(
                        """
                        <form><fieldset label-text="fromDate"><label>من تاريخ</label>
                        <input id="start" placeholder="YYYY-MM-DD"/></fieldset>
                        <fieldset label-text="toDate"><label>الى تاريخ</label>
                        <input id="end" placeholder="YYYY-MM-DD"/></fieldset></form>
                        """,
                        "الي تاريخ");
        Assert.assertEquals(nodes.getLength(), 1);
        Assert.assertEquals(nodes.item(0).getAttributes().getNamedItem("id").getNodeValue(), "end");
    }

    @Test
    public void selectsObservedUnannotatedDatePickerByEachEndLabelSpelling() throws Exception {
        for (String spelling : new String[] {"الي تاريخ", "الى تاريخ", "إلى تاريخ"}) {
            String xml =
                    "<form><label>من تاريخ</label><span><input id='start'"
                            + " placeholder='YYYY-MM-DD'/></span><label>"
                            + spelling
                            + "</label><span><input id='end'"
                            + " placeholder='YYYY-MM-DD'/></span></form>";
            for (String requested : new String[] {"الي تاريخ", "الى تاريخ", "إلى تاريخ"}) {
                var nodes = select(xml, requested);
                Assert.assertEquals(nodes.getLength(), 1);
                Assert.assertEquals(
                        nodes.item(0).getAttributes().getNamedItem("id").getNodeValue(), "end");
            }
            var start = select(xml, "من تاريخ");
            Assert.assertEquals(start.getLength(), 1);
            Assert.assertEquals(
                    start.item(0).getAttributes().getNamedItem("id").getNodeValue(), "start");
        }
    }

    @Test
    public void neverSkipsDateTimeFieldToUseAnUnrelatedLaterDateInput() throws Exception {
        Assert.assertEquals(
                select(
                                """
                                <form><label>الى تاريخ</label><input placeholder="YYYY-MM-DD HH:mm"/>
                                <label>تاريخ مختلف</label><input placeholder="YYYY-MM-DD"/></form>
                                """,
                                "الى تاريخ")
                        .getLength(),
                0);
        Assert.expectThrows(
                IllegalArgumentException.class, () -> ReportCataloguePage.dateLocator("unknown"));
    }
}
